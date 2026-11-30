package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val eloRating: Long = 1000L,
    val level: Long = 1L,
    val xp: Long = 0L,
    val totalMatches: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val winStreak: Long = 0L,
    val bestWinStreak: Long = 0L,
    val totalScore: Long = 0L,
    val fastestWinSec: Long? = null,
    val avgAccuracy: Double = 0.0,
    val role: String = "player",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePlayerMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = "kelime_duellosu",
    val score: Long = 0L,
    val won: Boolean = false,
    val draw: Boolean = false,
    val durationSec: Long = 1L,
    val accuracy: Long = 0L,
    val opponentName: String = "Arena Botu",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreFriendEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendUsername: String = "",
    val friendDisplayName: String = "",
    val eloRating: Long = 1000L,
    val status: String = "accepted",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val eloRating: Long = 1000L,
    val weeklyScore: Long = 0L,
    val wins: Long = 0L,
    val totalMatches: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreChatMessage(
    @DocumentId val id: String = "",
    val channel: String = "global",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreGameRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val roomTitle: String = "",
    val gameType: String = "kelime_duellosu",
    val status: String = "waiting",
    val maxPlayers: Long = 2L,
    val playerIds: List<String> = emptyList(),
    val playerNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val username: String = "",
    val displayName: String = "",
    val eloRating: Long = 1000L,
    val online: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreFriendship(
    @DocumentId val id: String = "",
    val participants: List<String> = emptyList(),
    val requesterId: String = "",
    val requesterEmail: String = "",
    val requesterName: String = "",
    val recipientId: String = "",
    val recipientEmail: String = "",
    val recipientName: String = "",
    val status: String = "pending",
    val requesterElo: Long = 1000L,
    val recipientElo: Long = 1000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val type: String = "friend_request",
    val title: String = "",
    val body: String = "",
    val friendshipId: String = "",
    val gameType: String? = null,
    val referenceId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

