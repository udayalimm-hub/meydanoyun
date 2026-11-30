package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.ArenaGameType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Firestore erişimi için Google ile giriş yapılmalıdır.")
    }

    fun observeUserProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        FirestoreUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMatches(userId: String, limitCount: Long = 10L): Flow<List<FirestorePlayerMatch>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "users/$uid/matches"
        emitAll(
            db.collection("users").document(uid).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestorePlayerMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRecentThreeMatches(userId: String): Flow<List<FirestorePlayerMatch>> =
        observeMatches(userId = userId, limitCount = 3L)

    fun observeFriends(userId: String): Flow<List<FirestoreFriendEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "users/$uid/friends"
        emitAll(
            db.collection("users").document(uid).collection("friends")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreFriendEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<FirestoreLeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("eloRating", 0)
                .orderBy("eloRating", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeChatMessages(channelId: String): Flow<List<FirestoreChatMessage>> = flow {
        val uid = requireUserId()
        val safeChannel = if (channelId in listOf("global", "turnuva", "kelime")) channelId else "global"
        val path = "chat_channels/$safeChannel/messages"
        emitAll(
            db.collection("chat_channels").document(safeChannel).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        username: String,
        displayName: String,
        overwriteIfPresent: Boolean = false,
    ): Result<Unit> = runFirestoreMutation(OperationType.CREATE, "users") {
        val uid = requireUserId()
        val cleanUsername = username.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
            .take(32).ifBlank { "oyuncu_${uid.take(6)}" }
            .let { if (it.length < 3) "${it}_tr" else it }
        val cleanDisplay = displayName.trim().take(48).ifBlank { cleanUsername }
        val cleanEmail = (auth.currentUser?.email?.trim()?.lowercase() ?: "")
            .take(128)
            .ifBlank { "$cleanUsername@meydanoyun.app" }

        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        val dirRef = db.collection("player_directory").document(uid)

        val snap = userRef.get().await()
        val dirSnap = dirRef.get().await()
        val batch = db.batch()
        var hasWrites = false

        if (!snap.exists()) {
            val profilePayload = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "displayName" to cleanDisplay,
                "eloRating" to 1000L,
                "level" to 1L,
                "xp" to 0L,
                "totalMatches" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "draws" to 0L,
                "winStreak" to 0L,
                "bestWinStreak" to 0L,
                "totalScore" to 0L,
                "avgAccuracy" to 0.0,
                "role" to "player",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val lbPayload = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "displayName" to cleanDisplay,
                "eloRating" to 1000L,
                "weeklyScore" to 0L,
                "wins" to 0L,
                "totalMatches" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(userRef, profilePayload)
            batch.set(lbRef, lbPayload)
            hasWrites = true
        } else if (overwriteIfPresent) {
            batch.update(
                userRef,
                mapOf(
                    "username" to cleanUsername,
                    "displayName" to cleanDisplay,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val lbSnap = lbRef.get().await()
            if (lbSnap.exists()) {
                batch.update(
                    lbRef,
                    mapOf(
                        "username" to cleanUsername,
                        "displayName" to cleanDisplay,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            hasWrites = true
        }

        val currentElo = snap.getLong("eloRating") ?: 1000L
        val currentUsername = if (overwriteIfPresent || !snap.exists()) {
            cleanUsername
        } else {
            snap.getString("username") ?: cleanUsername
        }
        val currentDisplay = if (overwriteIfPresent || !snap.exists()) {
            cleanDisplay
        } else {
            snap.getString("displayName") ?: cleanDisplay
        }

        if (!dirSnap.exists()) {
            batch.set(
                dirRef,
                mapOf(
                    "userId" to uid,
                    "email" to cleanEmail,
                    "username" to currentUsername,
                    "displayName" to currentDisplay,
                    "eloRating" to currentElo,
                    "online" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            hasWrites = true
        } else {
            batch.update(
                dirRef,
                mapOf(
                    "email" to cleanEmail,
                    "username" to currentUsername,
                    "displayName" to currentDisplay,
                    "eloRating" to currentElo,
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            hasWrites = true
        }

        if (hasWrites) {
            batch.commit().await()
        }
    }

    suspend fun redeemFounderCode(rawCode: String): Result<Unit> =
        runFirestoreMutation(OperationType.UPDATE, "users") {
            val uid = requireUserId()
            val trimmed = rawCode.trim()
            require(trimmed.isNotEmpty()) { "Lütfen bir redeem kodu girin." }

            val candidates = listOf(
                trimmed,
                trimmed.uppercase(Locale("tr", "TR")),
                trimmed.uppercase(Locale.US),
            ).distinct().map { sha256Hex(it) }

            val validDigests = setOf(
                "7b371fb3ed9d0c4935da3ece9b24ed6fd362202f866b577b64acf56bd3106520",
                "835d6dc88b708bc646d6db82c853ef4182fabbd4a8de59c213f2b5ab3ae7d9be",
            )

            val matchedDigest = candidates.firstOrNull { it in validDigests }
                ?: throw IllegalArgumentException("Geçersiz redeem kodu.")

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "role" to "kurucu",
                        "redeemDigest" to matchedDigest,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
        }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun recordMatchResult(
        gameType: String,
        score: Int,
        won: Boolean,
        draw: Boolean,
        durationSec: Int,
        accuracy: Int,
        opponentName: String = "Arena Botu",
    ): Result<Unit> = runFirestoreMutation(OperationType.WRITE, "users") {
        val uid = requireUserId()
        val safeGameType = ArenaGameType.fromId(gameType).id
        val safeScore = score.coerceIn(0, 100000).toLong()
        val safeDuration = durationSec.coerceIn(1, 3600).toLong()
        val safeAccuracy = accuracy.coerceIn(0, 100).toLong()
        val cleanOpponent = opponentName.trim().take(48).ifBlank { "Arena Botu" }

        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        val matchRef = userRef.collection("matches").document()

        val currentSnap = userRef.get().await()
        val current = currentSnap.toObject(
            FirestoreUserProfile::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )

        val prevTotal = current?.totalMatches ?: 0L
        val prevWins = current?.wins ?: 0L
        val prevLosses = current?.losses ?: 0L
        val prevDraws = current?.draws ?: 0L
        val prevStreak = current?.winStreak ?: 0L
        val prevBestStreak = current?.bestWinStreak ?: 0L
        val prevTotalScore = current?.totalScore ?: 0L
        val prevElo = current?.eloRating ?: 1000L
        val prevXp = current?.xp ?: 0L
        val prevFastest = current?.fastestWinSec
        val prevAccuracy = current?.avgAccuracy ?: 0.0

        val newStreak = if (won) prevStreak + 1L else 0L
        val newBestStreak = maxOf(prevBestStreak, newStreak)
        val eloDelta = if (won) 16L else if (draw) 2L else -12L
        val newElo = (prevElo + eloDelta).coerceIn(100L, 10000L)
        val xpGain = if (won) 45L else if (draw) 25L else 15L
        val newXp = prevXp + xpGain
        val newLevel = (1L + (newXp / 200L)).coerceIn(1L, 1000L)
        val newTotalMatches = prevTotal + 1L
        val newWins = prevWins + if (won) 1L else 0L
        val newLosses = prevLosses + if (!won && !draw) 1L else 0L
        val newDraws = prevDraws + if (draw) 1L else 0L
        val newTotalScore = prevTotalScore + safeScore
        val newAvgAccuracy = (((prevAccuracy * prevTotal) + safeAccuracy) / newTotalMatches * 100.0).roundToInt() / 100.0
        val newFastest = if (won && (prevFastest == null || safeDuration < prevFastest)) safeDuration else prevFastest

        val batch = db.batch()
        batch.set(
            matchRef,
            mapOf(
                "userId" to uid,
                "gameType" to safeGameType,
                "score" to safeScore,
                "won" to won,
                "draw" to draw,
                "durationSec" to safeDuration,
                "accuracy" to safeAccuracy,
                "opponentName" to cleanOpponent,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )

        val userUpdate = mutableMapOf<String, Any?>(
            "eloRating" to newElo,
            "level" to newLevel,
            "xp" to newXp,
            "totalMatches" to newTotalMatches,
            "wins" to newWins,
            "losses" to newLosses,
            "draws" to newDraws,
            "winStreak" to newStreak,
            "bestWinStreak" to newBestStreak,
            "totalScore" to newTotalScore,
            "fastestWinSec" to newFastest,
            "avgAccuracy" to newAvgAccuracy,
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>

        if (currentSnap.exists()) {
            batch.update(userRef, userUpdate)
        }

        val lbSnap = lbRef.get().await()
        if (lbSnap.exists()) {
            val prevWeekly = (lbSnap.getLong("weeklyScore") ?: 0L)
            batch.update(
                lbRef,
                mapOf(
                    "eloRating" to newElo,
                    "weeklyScore" to (prevWeekly + safeScore),
                    "wins" to newWins,
                    "totalMatches" to newTotalMatches,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        val dirRef = db.collection("player_directory").document(uid)
        val dirSnap = dirRef.get().await()
        if (dirSnap.exists()) {
            batch.update(
                dirRef,
                mapOf(
                    "eloRating" to newElo,
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        batch.commit().await()
    }

    suspend fun sendChatMessage(channelId: String, senderName: String, content: String): Result<Unit> =
        runFirestoreMutation(OperationType.CREATE, "chat_channels/$channelId/messages") {
            val uid = requireUserId()
            val safeChannel = if (channelId in listOf("global", "turnuva", "kelime")) channelId else "global"
            val cleanContent = content.trim().take(500)
            require(cleanContent.isNotEmpty()) { "Mesaj boş olamaz" }
            val cleanSender = senderName.trim().take(48).ifBlank { "Oyuncu" }

            db.collection("chat_channels").document(safeChannel).collection("messages")
                .document()
                .set(
                    mapOf(
                        "channel" to safeChannel,
                        "senderId" to uid,
                        "senderName" to cleanSender,
                        "content" to cleanContent,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
        }

    suspend fun addFriend(friendUsername: String): Result<Unit> =
        runFirestoreMutation(OperationType.CREATE, "users") {
            val uid = requireUserId()
            val clean = friendUsername.trim().lowercase().take(32)
            require(clean.length >= 2) { "Kullanıcı adı en az 2 karakter olmalıdır" }

            db.collection("users").document(uid).collection("friends").document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "friendUsername" to clean,
                        "friendDisplayName" to friendUsername.trim().take(48),
                        "eloRating" to 1000L,
                        "status" to "accepted",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
        }

    suspend fun removeFriend(friendId: String): Result<Unit> =
        runFirestoreMutation(OperationType.DELETE, "users") {
            val uid = requireUserId()
            require(friendId.isNotBlank()) { "Geçersiz arkadaş kaydı" }
            db.collection("users").document(uid).collection("friends").document(friendId)
                .delete()
                .await()
        }

    suspend fun setOnlinePresence(online: Boolean): Result<Unit> =
        runFirestoreMutation(OperationType.UPDATE, "player_directory") {
            val uid = requireUserId()
            val dirRef = db.collection("player_directory").document(uid)
            val snap = dirRef.get().await()
            if (snap.exists()) {
                dirRef.update(
                    mapOf(
                        "online" to online,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }

    fun observeFriendships(userId: String): Flow<List<FirestoreFriendship>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "friends"
        emitAll(
            db.collection("friends")
                .whereArrayContains("participants", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreFriendship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDirectoryPresence(friendIds: List<String>): Flow<Map<String, FirestoreDirectoryEntry>> = flow {
        val uid = requireUserId()
        val distinctIds = friendIds.filter { it.isNotBlank() }.distinct().take(30)
        if (distinctIds.isEmpty()) {
            emit(emptyMap())
            return@flow
        }
        val path = "player_directory"
        emitAll(
            db.collection("player_directory")
                .whereIn("userId", distinctIds)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreDirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.userId }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun searchPlayerByEmail(emailQuery: String): Result<FirestoreDirectoryEntry?> {
        val normalized = emailQuery.trim().lowercase()
        return try {
            val uid = requireUserId()
            require(normalized.contains("@") && normalized.length >= 3) {
                "Lütfen geçerli bir e-posta adresi girin."
            }
            val snap = db.collection("player_directory")
                .whereEqualTo("email", normalized)
                .limit(5)
                .get()
                .await()
            val match = snap.toObjects(
                FirestoreDirectoryEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).firstOrNull()
            Result.success(match)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "player_directory?email=$normalized")
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequestByEmail(
        recipient: FirestoreDirectoryEntry,
        senderName: String,
        senderEmail: String,
        senderElo: Long,
    ): Result<Unit> = runFirestoreMutation(OperationType.CREATE, "friends") {
        val uid = requireUserId()
        require(recipient.userId.isNotBlank() && recipient.userId != uid) {
            "Kendinize arkadaşlık isteği gönderemezsiniz."
        }
        val friendshipId = listOf(uid, recipient.userId).sorted().joinToString("_")
        val docRef = db.collection("friends").document(friendshipId)
        val existing = docRef.get().await()
        if (existing.exists()) {
            val currentStatus = existing.getString("status") ?: "pending"
            throw IllegalStateException(
                if (currentStatus == "accepted") "Bu oyuncu zaten arkadaş listenizde."
                else "Bu oyuncuyla zaten bekleyen bir arkadaşlık isteği var."
            )
        }
        val cleanSenderEmail = senderEmail.trim().lowercase().take(128).ifBlank { "oyuncu@meydanoyun.app" }
        val cleanSenderName = senderName.trim().take(48).ifBlank { "Oyuncu" }
        val cleanRecipientEmail = recipient.email.trim().lowercase().take(128).ifBlank { "oyuncu@meydanoyun.app" }
        val cleanRecipientName = recipient.displayName.trim().take(48).ifBlank { recipient.username.ifBlank { "Oyuncu" } }

        val batch = db.batch()
        batch.set(
            docRef,
            mapOf(
                "participants" to listOf(uid, recipient.userId).sorted(),
                "requesterId" to uid,
                "requesterEmail" to cleanSenderEmail,
                "requesterName" to cleanSenderName,
                "recipientId" to recipient.userId,
                "recipientEmail" to cleanRecipientEmail,
                "recipientName" to cleanRecipientName,
                "status" to "pending",
                "requesterElo" to senderElo.coerceIn(100L, 10000L),
                "recipientElo" to recipient.eloRating.coerceIn(100L, 10000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        val notifRef = db.collection("notifications").document()
        batch.set(
            notifRef,
            mapOf(
                "recipientId" to recipient.userId,
                "senderId" to uid,
                "senderName" to cleanSenderName,
                "type" to "friend_request",
                "title" to "Yeni Arkadaşlık İsteği",
                "body" to "$cleanSenderName sana arkadaşlık isteği gönderdi.".take(200),
                "friendshipId" to friendshipId,
                "referenceId" to friendshipId,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
    }

    suspend fun acceptFriendRequest(friendshipId: String): Result<Unit> =
        runFirestoreMutation(OperationType.UPDATE, "friends/$friendshipId") {
            requireUserId()
            require(friendshipId.isNotBlank()) { "Geçersiz arkadaşlık isteği" }
            db.collection("friends").document(friendshipId)
                .update(
                    mapOf(
                        "status" to "accepted",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
        }

    suspend fun removeOrDeclineFriendship(friendshipId: String): Result<Unit> =
        runFirestoreMutation(OperationType.DELETE, "friends/$friendshipId") {
            requireUserId()
            require(friendshipId.isNotBlank()) { "Geçersiz arkadaşlık kaydı" }
            db.collection("friends").document(friendshipId)
                .delete()
                .await()
        }

    fun observeNotifications(userId: String): Flow<List<FirestoreNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", uid)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun notifyFriendsGameStarted(
        gameType: String,
        senderName: String,
        roomId: String = "",
    ): Result<Unit> = runFirestoreMutation(OperationType.CREATE, "notifications") {
        val uid = requireUserId()
        val arenaType = ArenaGameType.fromId(gameType)
        val cleanSender = senderName.trim().take(48).ifBlank { "Oyuncu" }
        val cleanRefId = roomId.trim().take(128)

        val friendshipsSnap = db.collection("friends")
            .whereArrayContains("participants", uid)
            .get()
            .await()

        val acceptedFriendships = friendshipsSnap.toObjects(
            FirestoreFriendship::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).filter { it.status == "accepted" && it.id.isNotBlank() }

        if (acceptedFriendships.isEmpty()) return@runFirestoreMutation

        val bodyText = if (cleanRefId.isNotEmpty()) {
            "$cleanSender ${arenaType.title} için yeni bir oyun odası açtı!".take(200)
        } else {
            "$cleanSender ${arenaType.title} oyununu başlattı!".take(200)
        }

        acceptedFriendships.chunked(400).forEach { chunk ->
            val batch = db.batch()
            var hasWrites = false
            chunk.forEach { friendship ->
                val recipientId = if (friendship.requesterId == uid) {
                    friendship.recipientId
                } else {
                    friendship.requesterId
                }
                if (recipientId.isNotBlank() && recipientId != uid) {
                    val notifRef = db.collection("notifications").document()
                    batch.set(
                        notifRef,
                        mapOf(
                            "recipientId" to recipientId,
                            "senderId" to uid,
                            "senderName" to cleanSender,
                            "type" to "game_started",
                            "title" to "Arkadaşın Oyuna Başladı",
                            "body" to bodyText,
                            "friendshipId" to friendship.id,
                            "gameType" to arenaType.id,
                            "referenceId" to cleanRefId,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    hasWrites = true
                }
            }
            if (hasWrites) {
                batch.commit().await()
            }
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        runFirestoreMutation(OperationType.UPDATE, "notifications/$notificationId") {
            requireUserId()
            require(notificationId.isNotBlank()) { "Geçersiz bildirim kimliği" }
            db.collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
        }

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> =
        runFirestoreMutation(OperationType.UPDATE, "notifications") {
            requireUserId()
            val cleanIds = notificationIds.filter { it.isNotBlank() }.distinct()
            if (cleanIds.isEmpty()) return@runFirestoreMutation
            cleanIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.update(
                        db.collection("notifications").document(id),
                        mapOf(
                            "read" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
        }

    suspend fun deleteNotification(notificationId: String): Result<Unit> =
        runFirestoreMutation(OperationType.DELETE, "notifications/$notificationId") {
            requireUserId()
            require(notificationId.isNotBlank()) { "Geçersiz bildirim kimliği" }
            db.collection("notifications").document(notificationId)
                .delete()
                .await()
        }

    fun observeActiveGameRooms(): Flow<List<FirestoreGameRoom>> = flow {
        val uid = requireUserId()
        val path = "game_rooms"
        emitAll(
            db.collection("game_rooms")
                .whereIn("status", listOf("waiting", "active"))
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreGameRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createGameRoom(
        gameType: String,
        roomTitle: String,
        hostName: String,
        maxPlayers: Int = 2,
    ): Result<Unit> = runFirestoreMutation(OperationType.CREATE, "game_rooms") {
        val uid = requireUserId()
        val arenaType = ArenaGameType.fromId(gameType)
        val safeGameType = arenaType.id
        val cleanTitle = roomTitle.trim().take(64).ifBlank { "${arenaType.title} Odası" }
        require(cleanTitle.length >= 2) { "Oda adı en az 2 karakter olmalıdır" }
        val cleanHost = hostName.trim().take(48).ifBlank { "Oyuncu" }
        val safeMax = maxPlayers.coerceIn(2, 8).toLong()

        val roomRef = db.collection("game_rooms").document()
        roomRef
            .set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to cleanHost,
                    "roomTitle" to cleanTitle,
                    "gameType" to safeGameType,
                    "status" to "waiting",
                    "maxPlayers" to safeMax,
                    "playerIds" to listOf(uid),
                    "playerNames" to listOf(cleanHost),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()

        runCatching {
            notifyFriendsGameStarted(
                gameType = safeGameType,
                senderName = cleanHost,
                roomId = roomRef.id,
            )
        }
    }

    suspend fun joinGameRoom(
        roomId: String,
        playerName: String,
    ): Result<Unit> = runFirestoreMutation(OperationType.UPDATE, "game_rooms/$roomId") {
        val uid = requireUserId()
        require(roomId.isNotBlank()) { "Geçersiz oda kimliği" }
        val cleanName = playerName.trim().take(48).ifBlank { "Oyuncu" }
        val roomRef = db.collection("game_rooms").document(roomId)
        val snap = roomRef.get().await()
        val room = snap.toObject(
            FirestoreGameRoom::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: throw IllegalStateException("Oda bulunamadı.")

        if (uid in room.playerIds) {
            return@runFirestoreMutation
        }
        check(room.status == "waiting" && room.playerIds.size < room.maxPlayers) {
            "Bu oda şu anda dolu veya aktif değil."
        }
        val newIds = room.playerIds + uid
        val newNames = room.playerNames + cleanName
        val newStatus = if (newIds.size >= room.maxPlayers) "active" else "waiting"
        roomRef.update(
            mapOf(
                "playerIds" to newIds,
                "playerNames" to newNames,
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun getGameRoomById(roomId: String): Result<FirestoreGameRoom> {
        return try {
            requireUserId()
            require(roomId.isNotBlank()) { "Geçersiz oda kimliği" }
            val snap = db.collection("game_rooms").document(roomId).get().await()
            val room = snap.toObject(
                FirestoreGameRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalStateException("Oyun odası artık mevcut değil.")
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "game_rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun leaveOrCloseGameRoom(roomId: String): Result<Unit> =
        runFirestoreMutation(OperationType.DELETE, "game_rooms/$roomId") {
            val uid = requireUserId()
            require(roomId.isNotBlank()) { "Geçersiz oda kimliği" }
            val roomRef = db.collection("game_rooms").document(roomId)
            val snap = roomRef.get().await()
            val room = snap.toObject(
                FirestoreGameRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return@runFirestoreMutation

            if (room.hostId == uid) {
                roomRef.delete().await()
            } else {
                val idx = room.playerIds.indexOf(uid)
                if (idx >= 0) {
                    val updatedIds = room.playerIds.toMutableList().apply { removeAt(idx) }
                    val updatedNames = room.playerNames.toMutableList().apply {
                        if (idx < size) removeAt(idx)
                    }
                    roomRef.update(
                        mapOf(
                            "playerIds" to updatedIds,
                            "playerNames" to updatedNames,
                            "status" to "waiting",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
        }

    private suspend inline fun runFirestoreMutation(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> Unit,
    ): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
