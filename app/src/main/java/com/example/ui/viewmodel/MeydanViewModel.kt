package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalMatchEntity
import com.example.data.local.SessionConfig
import com.example.data.remote.ChatMessageDto
import com.example.data.remote.FirestoreChatMessage
import com.example.data.remote.FirestoreDirectoryEntry
import com.example.data.remote.FirestoreFriendEntry
import com.example.data.remote.FirestoreFriendship
import com.example.data.remote.FirestoreGameRoom
import com.example.data.remote.FirestoreLeaderboardEntry
import com.example.data.remote.FirestoreNotification
import com.example.data.remote.FirestorePlayerMatch
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.FirestoreUserProfile
import com.example.data.remote.FriendItemDto
import com.example.data.remote.LeaderboardEntryDto
import com.example.data.remote.SystemMetricsDto
import com.example.data.remote.UserStatsDto
import com.example.data.remote.WsConnectionState
import com.example.data.repository.PlatformRepository
import com.example.domain.ArenaColorOption
import com.example.domain.ArenaGameType
import com.example.domain.BadgesSystem
import com.example.domain.ColorPrompt
import com.example.domain.ColorReflexEngine
import com.example.domain.GameCategory
import com.example.domain.MathOp
import com.example.domain.MemoryCard
import com.example.domain.MemoryMatchEngine
import com.example.domain.NumberDuelEngine
import com.example.domain.PlayerBadge
import com.example.domain.SpeedMathEngine
import com.example.domain.SpeedMathQuestion
import com.example.domain.TriviaEngine
import com.example.domain.TriviaQuestion
import com.example.domain.TurkishWordEngine
import com.example.domain.WordGuessEngine
import com.example.domain.XoxEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class MainTab(val route: String) {
    LOBBY("lobby"),
    CHAT("chat"),
    LEADERBOARD("leaderboard"),
    FRIENDS("friends"),
    PROFILE("profile"),
}

data class FriendUiItem(
    val friendshipId: String,
    val friendUserId: String,
    val friendName: String,
    val friendEmail: String,
    val friendElo: Int,
    val status: String,
    val incoming: Boolean,
    val online: Boolean,
)

enum class LeaderboardTab {
    ELO,
    WEEKLY,
    LOCAL,
}

sealed interface FirestoreUiState<out T> {
    data object Loading : FirestoreUiState<Nothing>
    data class Success<T>(val data: T) : FirestoreUiState<T>
    data class Error(val message: String) : FirestoreUiState<Nothing>
}

data class ActiveWordGameState(
    val rack: List<Char> = emptyList(),
    val selectedIndices: List<Int> = emptyList(),
    val foundWords: List<Pair<String, Int>> = emptyList(),
    val score: Int = 0,
    val timeLeftSec: Int = 60,
    val feedbackMessage: String = "",
    val hints: List<String> = emptyList(),
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveNumberGameState(
    val numbers: List<Int> = emptyList(),
    val usedIndices: Set<Int> = emptySet(),
    val target: Int = 0,
    val firstPickIndex: Int? = null,
    val selectedOp: MathOp? = null,
    val historyLog: List<String> = emptyList(),
    val bestValue: Int? = null,
    val score: Int = 0,
    val timeLeftSec: Int = 60,
    val feedbackMessage: String = "",
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveSpeedMathState(
    val question: SpeedMathQuestion = SpeedMathEngine.generateQuestion(),
    val score: Int = 0,
    val streak: Int = 0,
    val correctCount: Int = 0,
    val totalAttempts: Int = 0,
    val timeLeftSec: Int = 45,
    val feedbackMessage: String = "",
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveMemoryState(
    val cards: List<MemoryCard> = emptyList(),
    val revealedIndices: List<Int> = emptyList(),
    val moves: Int = 0,
    val matchedPairs: Int = 0,
    val score: Int = 0,
    val timeLeftSec: Int = 60,
    val feedbackMessage: String = "",
    val locked: Boolean = false,
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveColorReflexState(
    val prompt: ColorPrompt = ColorReflexEngine.nextPrompt(),
    val score: Int = 0,
    val streak: Int = 0,
    val correctCount: Int = 0,
    val totalAttempts: Int = 0,
    val timeLeftSec: Int = 45,
    val feedbackMessage: String = "",
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveTriviaState(
    val questions: List<TriviaQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val correctCount: Int = 0,
    val score: Int = 0,
    val elapsedSec: Int = 0,
    val feedbackMessage: String = "",
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveWordGuessState(
    val targetWord: String = "",
    val categoryHint: String = "",
    val guessedLetters: Set<Char> = emptySet(),
    val wrongCount: Int = 0,
    val maxWrong: Int = 6,
    val score: Int = 0,
    val elapsedSec: Int = 0,
    val feedbackMessage: String = "",
    val won: Boolean = false,
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class ActiveXoxState(
    val board: List<String> = List(9) { "" },
    val round: Int = 1,
    val maxRounds: Int = 3,
    val playerWins: Int = 0,
    val botWins: Int = 0,
    val draws: Int = 0,
    val roundOutcome: String? = null,
    val score: Int = 0,
    val elapsedSec: Int = 0,
    val feedbackMessage: String = "Hamle sırası sende (X)",
    val finished: Boolean = false,
    val syncedToServer: Boolean = false,
)

data class MeydanUiState(
    val currentUserId: String = "",
    val firebaseEmail: String = "",
    val googleDisplayName: String = "",
    val googleUsername: String = "",
    val session: SessionConfig = SessionConfig(),
    val wsState: WsConnectionState = WsConnectionState.DISCONNECTED,
    val systemMetrics: SystemMetricsDto? = null,
    val serverOnline: Boolean = false,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val showServerAuthSheet: Boolean = false,
    val bannerMessage: String? = null,
    val matchmakingStatus: String? = null,
    val selectedGameCategory: GameCategory = GameCategory.ALL,
    val activeGameRooms: List<FirestoreGameRoom> = emptyList(),
    val roomsLoading: Boolean = true,
    val roomsError: String? = null,

    // Chat
    val activeChannel: String = "global",
    val chatMessages: List<ChatMessageDto> = emptyList(),
    val chatLoading: Boolean = false,

    // Leaderboard
    val leaderboardTab: LeaderboardTab = LeaderboardTab.ELO,
    val remoteLeaderboard: List<LeaderboardEntryDto> = emptyList(),
    val leaderboardLoading: Boolean = false,
    val localTopScores: List<LocalMatchEntity> = emptyList(),

    // Profile, Stats & Friends
    val myStats: UserStatsDto? = null,
    val statsSource: String? = "Cloud Firestore",
    val friends: List<FriendItemDto> = emptyList(),
    val friendships: List<FriendUiItem> = emptyList(),
    val friendsLoading: Boolean = true,
    val friendsError: String? = null,
    val friendSearchQuery: String = "",
    val friendSearchLoading: Boolean = false,
    val friendSearchAttempted: Boolean = false,
    val friendSearchResult: FirestoreDirectoryEntry? = null,
    val friendSearchError: String? = null,
    val recentLocalMatches: List<LocalMatchEntity> = emptyList(),
    val friendActionFeedback: String? = null,

    // Match History (Last 10 Firestore Matches) & Landing Recent 3 Matches + Badges & Founder Role
    val playerRole: String = "player",
    val lastTenMatches: List<FirestorePlayerMatch> = emptyList(),
    val matchHistoryLoading: Boolean = true,
    val matchHistoryError: String? = null,
    val recentThreeMatches: List<FirestorePlayerMatch> = emptyList(),
    val recentThreeMatchesLoading: Boolean = true,
    val recentThreeMatchesError: String? = null,
    val playerBadges: List<PlayerBadge> = BadgesSystem.evaluateBadges(null, emptyList()),
    val redeemLoading: Boolean = false,
    val redeemFeedback: String? = null,
    val redeemError: String? = null,

    // Real-Time Notifications
    val notifications: List<FirestoreNotification> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val notificationsLoading: Boolean = true,
    val notificationsError: String? = null,
    val liveAlertNotification: FirestoreNotification? = null,

    // Playable Arena Games
    val activeGameType: ArenaGameType? = null,
    val wordGame: ActiveWordGameState = ActiveWordGameState(),
    val numberGame: ActiveNumberGameState = ActiveNumberGameState(),
    val speedMathGame: ActiveSpeedMathState = ActiveSpeedMathState(),
    val memoryGame: ActiveMemoryState = ActiveMemoryState(),
    val colorReflexGame: ActiveColorReflexState = ActiveColorReflexState(),
    val triviaGame: ActiveTriviaState = ActiveTriviaState(),
    val wordGuessGame: ActiveWordGuessState = ActiveWordGuessState(),
    val xoxGame: ActiveXoxState = ActiveXoxState(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MeydanViewModel(
    private val firestoreRepo: FirestoreRepository,
    private val platformRepo: PlatformRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialUsername: String,
    private val initialEmail: String = "",
    private val overwriteProfile: Boolean = false,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MeydanUiState(
            currentUserId = currentUserId,
            firebaseEmail = initialEmail,
            googleDisplayName = initialDisplayName,
            googleUsername = initialUsername,
        )
    )
    val uiState: StateFlow<MeydanUiState> = _uiState.asStateFlow()

    private val _activeChannel = MutableStateFlow("global")

    val profileState: StateFlow<FirestoreUiState<FirestoreUserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId)
            .map<FirestoreUserProfile?, FirestoreUiState<FirestoreUserProfile?>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Profil yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudMatchesState: StateFlow<FirestoreUiState<List<FirestorePlayerMatch>>> =
        firestoreRepo.observeMatches(currentUserId)
            .map<List<FirestorePlayerMatch>, FirestoreUiState<List<FirestorePlayerMatch>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Maç geçmişi yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val recentThreeMatchesState: StateFlow<FirestoreUiState<List<FirestorePlayerMatch>>> =
        firestoreRepo.observeRecentThreeMatches(currentUserId)
            .map<List<FirestorePlayerMatch>, FirestoreUiState<List<FirestorePlayerMatch>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Son 3 maç yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudFriendsState: StateFlow<FirestoreUiState<List<FirestoreFriendEntry>>> =
        firestoreRepo.observeFriends(currentUserId)
            .map<List<FirestoreFriendEntry>, FirestoreUiState<List<FirestoreFriendEntry>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Arkadaş listesi yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudLeaderboardState: StateFlow<FirestoreUiState<List<FirestoreLeaderboardEntry>>> =
        firestoreRepo.observeLeaderboard()
            .map<List<FirestoreLeaderboardEntry>, FirestoreUiState<List<FirestoreLeaderboardEntry>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Skor tablosu yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudChatState: StateFlow<FirestoreUiState<List<FirestoreChatMessage>>> =
        _activeChannel.flatMapLatest { channel ->
            firestoreRepo.observeChatMessages(channel)
        }
            .map<List<FirestoreChatMessage>, FirestoreUiState<List<FirestoreChatMessage>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Sohbet akışı yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudRoomsState: StateFlow<FirestoreUiState<List<FirestoreGameRoom>>> =
        firestoreRepo.observeActiveGameRooms()
            .map<List<FirestoreGameRoom>, FirestoreUiState<List<FirestoreGameRoom>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Aktif oyun odaları yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudFriendshipsState: StateFlow<FirestoreUiState<List<FriendUiItem>>> =
        firestoreRepo.observeFriendships(currentUserId)
            .flatMapLatest { list ->
                val otherIds = list.map { f ->
                    if (f.requesterId == currentUserId) f.recipientId else f.requesterId
                }
                firestoreRepo.observeDirectoryPresence(otherIds).map { presenceMap ->
                    list.map { f ->
                        val isIncoming = f.recipientId == currentUserId
                        val otherId = if (isIncoming) f.requesterId else f.recipientId
                        val dir = presenceMap[otherId]
                        FriendUiItem(
                            friendshipId = f.id,
                            friendUserId = otherId,
                            friendName = dir?.displayName?.ifBlank { null }
                                ?: if (isIncoming) f.requesterName else f.recipientName,
                            friendEmail = dir?.email?.ifBlank { null }
                                ?: if (isIncoming) f.requesterEmail else f.recipientEmail,
                            friendElo = (dir?.eloRating ?: if (isIncoming) f.requesterElo else f.recipientElo).toInt(),
                            status = f.status,
                            incoming = isIncoming && f.status == "pending",
                            online = dir?.online ?: false,
                        )
                    }
                }
            }
            .map<List<FriendUiItem>, FirestoreUiState<List<FriendUiItem>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Arkadaş listesi yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    val cloudNotificationsState: StateFlow<FirestoreUiState<List<FirestoreNotification>>> =
        firestoreRepo.observeNotifications(currentUserId)
            .map<List<FirestoreNotification>, FirestoreUiState<List<FirestoreNotification>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error -> emit(unwrapFirestoreError(error, "Bildirimler yüklenemedi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreUiState.Loading)

    private var timerJob: Job? = null
    private var liveAlertJob: Job? = null
    private val seenNotificationIds = mutableSetOf<String>()
    private var notificationsInitialized = false
    private var currentOpponentName: String = "Arena Botu"

    init {
        viewModelScope.launch {
            firestoreRepo.ensureProfileInitialized(
                username = initialUsername,
                displayName = initialDisplayName,
                overwriteIfPresent = overwriteProfile,
            ).onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Profil oluşturulamadı") }
            }
        }
        viewModelScope.launch {
            platformRepo.sessionFlow.collect { session ->
                _uiState.update { it.copy(session = session) }
            }
        }
        viewModelScope.launch {
            platformRepo.recentMatchesFlow.collect { matches ->
                _uiState.update { it.copy(recentLocalMatches = matches) }
            }
        }
        viewModelScope.launch {
            platformRepo.localTopScoresFlow.collect { top ->
                _uiState.update { it.copy(localTopScores = top) }
            }
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is FirestoreUiState.Success && state.data != null) {
                    val p = state.data
                    _uiState.update {
                        it.copy(
                            playerRole = p.role.ifBlank { "player" },
                            myStats = UserStatsDto(
                                userId = p.userId,
                                username = p.username,
                                displayName = p.displayName,
                                eloRating = p.eloRating.toInt(),
                                level = p.level.toInt(),
                                xp = p.xp.toInt(),
                                totalMatches = p.totalMatches.toInt(),
                                wins = p.wins.toInt(),
                                losses = p.losses.toInt(),
                                draws = p.draws.toInt(),
                                winStreak = p.winStreak.toInt(),
                                bestWinStreak = p.bestWinStreak.toInt(),
                                totalScore = p.totalScore,
                                fastestWinSec = p.fastestWinSec?.toInt(),
                                avgAccuracy = p.avgAccuracy,
                            ),
                            statsSource = "Cloud Firestore",
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            cloudMatchesState.collect { state ->
                when (state) {
                    FirestoreUiState.Loading -> _uiState.update {
                        it.copy(matchHistoryLoading = true, matchHistoryError = null)
                    }
                    is FirestoreUiState.Success -> {
                        val mapped = state.data.mapIndexed { idx, m ->
                            LocalMatchEntity(
                                id = idx.toLong() + 1L,
                                gameType = m.gameType,
                                score = m.score.toInt(),
                                won = m.won,
                                draw = m.draw,
                                durationSec = m.durationSec.toInt(),
                                accuracy = m.accuracy.toInt(),
                                syncedToServer = true,
                                playedAtMillis = m.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            )
                        }
                        _uiState.update {
                            it.copy(
                                lastTenMatches = state.data.take(10),
                                matchHistoryLoading = false,
                                matchHistoryError = null,
                                recentLocalMatches = if (mapped.isNotEmpty()) mapped else it.recentLocalMatches,
                            )
                        }
                    }
                    is FirestoreUiState.Error -> _uiState.update {
                        it.copy(
                            matchHistoryLoading = false,
                            matchHistoryError = state.message,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            cloudLeaderboardState.collect { state ->
                if (state is FirestoreUiState.Success) {
                    syncLeaderboardToUi(state.data, _uiState.value.leaderboardTab)
                }
            }
        }
        viewModelScope.launch {
            cloudChatState.collect { state ->
                if (state is FirestoreUiState.Success) {
                    val mapped = state.data.map { m ->
                        ChatMessageDto(
                            id = m.id,
                            channel = m.channel,
                            sender_id = m.senderId,
                            sender_name = m.senderName,
                            content = m.content,
                            created_at = m.createdAt?.toDate()?.toString() ?: "",
                        )
                    }
                    _uiState.update { it.copy(chatMessages = mapped, chatLoading = false) }
                }
            }
        }
        viewModelScope.launch {
            cloudFriendsState.collect { state ->
                if (state is FirestoreUiState.Success) {
                    val mapped = state.data.map { f ->
                        FriendItemDto(
                            friendshipId = f.id,
                            status = f.status,
                            incoming = false,
                            friendId = f.id,
                            username = f.friendUsername,
                            displayName = f.friendDisplayName,
                            eloRating = f.eloRating.toInt(),
                            level = 1,
                            online = true,
                        )
                    }
                    _uiState.update { it.copy(friends = mapped) }
                }
            }
        }
        viewModelScope.launch {
            cloudRoomsState.collect { state ->
                when (state) {
                    FirestoreUiState.Loading -> _uiState.update { it.copy(roomsLoading = true, roomsError = null) }
                    is FirestoreUiState.Success -> _uiState.update {
                        it.copy(activeGameRooms = state.data, roomsLoading = false, roomsError = null)
                    }
                    is FirestoreUiState.Error -> _uiState.update {
                        it.copy(roomsLoading = false, roomsError = state.message)
                    }
                }
            }
        }
        viewModelScope.launch {
            cloudFriendshipsState.collect { state ->
                when (state) {
                    FirestoreUiState.Loading -> _uiState.update { it.copy(friendsLoading = true, friendsError = null) }
                    is FirestoreUiState.Success -> {
                        val legacyMapped = state.data.map { item ->
                            FriendItemDto(
                                friendshipId = item.friendshipId,
                                status = item.status,
                                incoming = item.incoming,
                                friendId = item.friendUserId,
                                username = item.friendEmail.substringBefore("@"),
                                displayName = item.friendName,
                                eloRating = item.friendElo,
                                level = 1,
                                online = item.online,
                            )
                        }
                        _uiState.update {
                            it.copy(
                                friendships = state.data,
                                friends = if (legacyMapped.isNotEmpty()) legacyMapped else it.friends,
                                friendsLoading = false,
                                friendsError = null,
                            )
                        }
                    }
                    is FirestoreUiState.Error -> _uiState.update {
                        it.copy(friendsLoading = false, friendsError = state.message)
                    }
                }
            }
        }
        viewModelScope.launch {
            cloudNotificationsState.collect { state ->
                when (state) {
                    FirestoreUiState.Loading -> _uiState.update {
                        it.copy(notificationsLoading = true, notificationsError = null)
                    }
                    is FirestoreUiState.Success -> {
                        val list = state.data
                        val unreadCount = list.count { !it.read }
                        val now = System.currentTimeMillis()
                        val newAlert = if (!notificationsInitialized) {
                            notificationsInitialized = true
                            seenNotificationIds.addAll(list.map { it.id })
                            list.firstOrNull { n ->
                                !n.read && (now - (n.createdAt?.toDate()?.time ?: 0L)) <= 15_000L
                            }
                        } else {
                            val fresh = list.firstOrNull { !it.read && it.id !in seenNotificationIds }
                            seenNotificationIds.addAll(list.map { it.id })
                            fresh
                        }

                        _uiState.update {
                            it.copy(
                                notifications = list,
                                unreadNotificationCount = unreadCount,
                                notificationsLoading = false,
                                notificationsError = null,
                                liveAlertNotification = newAlert ?: it.liveAlertNotification,
                            )
                        }
                        if (newAlert != null) {
                            scheduleLiveAlertAutoDismiss(newAlert.id)
                        }
                    }
                    is FirestoreUiState.Error -> _uiState.update {
                        it.copy(
                            notificationsLoading = false,
                            notificationsError = state.message,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            recentThreeMatchesState.collect { state ->
                when (state) {
                    FirestoreUiState.Loading -> _uiState.update {
                        it.copy(recentThreeMatchesLoading = true, recentThreeMatchesError = null)
                    }
                    is FirestoreUiState.Success -> _uiState.update {
                        it.copy(
                            recentThreeMatches = state.data.take(3),
                            recentThreeMatchesLoading = false,
                            recentThreeMatchesError = null,
                        )
                    }
                    is FirestoreUiState.Error -> _uiState.update {
                        it.copy(
                            recentThreeMatchesLoading = false,
                            recentThreeMatchesError = state.message,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(profileState, cloudMatchesState, cloudLeaderboardState) { pState, mState, lState ->
                val profile = (pState as? FirestoreUiState.Success)?.data
                val matches = (mState as? FirestoreUiState.Success)?.data ?: emptyList()
                val leaderboard = (lState as? FirestoreUiState.Success)?.data ?: emptyList()
                val rank = leaderboard
                    .sortedByDescending { it.eloRating }
                    .indexOfFirst { it.userId == currentUserId }
                    .let { idx -> if (idx >= 0) idx + 1 else null }
                BadgesSystem.evaluateBadges(
                    profile = profile,
                    matches = matches,
                    leaderboardRank = rank,
                )
            }.collect { badges ->
                _uiState.update { it.copy(playerBadges = badges) }
            }
        }
        checkSystemHealth()
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): FirestoreUiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("MeydanVM", fallback, root)
        return FirestoreUiState.Error(root.localizedMessage ?: fallback)
    }

    private fun syncLeaderboardToUi(entries: List<FirestoreLeaderboardEntry>, tab: LeaderboardTab) {
        if (tab == LeaderboardTab.LOCAL) return
        val sorted = if (tab == LeaderboardTab.WEEKLY) {
            entries.sortedByDescending { it.weeklyScore }
        } else {
            entries.sortedByDescending { it.eloRating }
        }
        val mapped = sorted.mapIndexed { idx, e ->
            LeaderboardEntryDto(
                rank = idx + 1,
                userId = e.userId,
                username = e.username,
                displayName = e.displayName,
                score = if (tab == LeaderboardTab.WEEKLY) e.weeklyScore.toInt() else e.eloRating.toInt(),
            )
        }
        _uiState.update { it.copy(remoteLeaderboard = mapped, leaderboardLoading = false) }
    }

    fun checkSystemHealth() {
        viewModelScope.launch {
            platformRepo.fetchSystemMetrics()
                .onSuccess { metrics ->
                    _uiState.update { it.copy(systemMetrics = metrics, serverOnline = true) }
                }
                .onFailure {
                    _uiState.update { it.copy(systemMetrics = null, serverOnline = false) }
                }
        }
    }

    fun setShowServerAuthSheet(show: Boolean) {
        _uiState.update { it.copy(showServerAuthSheet = show, authError = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun saveServerUrl(url: String) {
        viewModelScope.launch {
            platformRepo.updateServerUrl(url)
            checkSystemHealth()
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            platformRepo.login(username, password)
                .onSuccess {
                    _uiState.update { it.copy(authLoading = false, showServerAuthSheet = false) }
                    checkSystemHealth()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false, authError = err.message) }
                }
        }
    }

    fun register(username: String, displayName: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            platformRepo.register(username, displayName, password)
                .onSuccess {
                    _uiState.update { it.copy(authLoading = false, showServerAuthSheet = false) }
                    checkSystemHealth()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false, authError = err.message) }
                }
        }
    }

    fun logoutServerSession() {
        viewModelScope.launch {
            platformRepo.logout()
            _uiState.update { it.copy(bannerMessage = "Özel sunucu oturumu kapatıldı") }
        }
    }

    fun selectChatChannel(channel: String) {
        _uiState.update { it.copy(activeChannel = channel) }
        _activeChannel.value = channel
    }

    fun refreshChat() {
        _activeChannel.value = _uiState.value.activeChannel
    }

    fun sendChat(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val sender = _uiState.value.myStats?.displayName
            ?: _uiState.value.googleDisplayName.ifBlank { "Oyuncu" }
        viewModelScope.launch {
            firestoreRepo.sendChatMessage(_uiState.value.activeChannel, sender, clean)
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Mesaj gönderilemedi") }
                }
        }
    }

    fun selectLeaderboardTab(tab: LeaderboardTab) {
        _uiState.update { it.copy(leaderboardTab = tab) }
        val state = cloudLeaderboardState.value
        if (state is FirestoreUiState.Success) {
            syncLeaderboardToUi(state.data, tab)
        }
    }

    fun sendFriendRequest(username: String) {
        viewModelScope.launch {
            firestoreRepo.addFriend(username)
                .onSuccess {
                    _uiState.update { it.copy(friendActionFeedback = "$username arkadaş listene eklendi") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(friendActionFeedback = err.localizedMessage ?: "Arkadaş eklenemedi") }
                }
        }
    }

    fun acceptFriend(friendshipId: String) {
        acceptIncomingFriendRequest(friendshipId)
    }

    fun removeFriend(friendshipId: String) {
        removeOrDeclineFriendship(friendshipId)
    }

    fun searchPlayerByEmail(emailQuery: String) {
        val clean = emailQuery.trim().lowercase()
        _uiState.update {
            it.copy(
                friendSearchQuery = emailQuery,
                friendSearchLoading = true,
                friendSearchAttempted = true,
                friendSearchError = null,
                friendSearchResult = null,
            )
        }
        viewModelScope.launch {
            firestoreRepo.searchPlayerByEmail(clean)
                .onSuccess { entry ->
                    _uiState.update {
                        it.copy(
                            friendSearchLoading = false,
                            friendSearchResult = entry,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            friendSearchLoading = false,
                            friendSearchError = err.localizedMessage ?: "Oyuncu araması başarısız oldu.",
                        )
                    }
                }
        }
    }

    fun clearFriendSearch() {
        _uiState.update {
            it.copy(
                friendSearchQuery = "",
                friendSearchLoading = false,
                friendSearchAttempted = false,
                friendSearchResult = null,
                friendSearchError = null,
            )
        }
    }

    fun sendFriendRequestToDirectoryUser(recipient: FirestoreDirectoryEntry) {
        val senderName = _uiState.value.myStats?.displayName
            ?: _uiState.value.googleDisplayName.ifBlank { "Oyuncu" }
        val senderEmail = _uiState.value.firebaseEmail
        val senderElo = (_uiState.value.myStats?.eloRating ?: 1000).toLong()
        viewModelScope.launch {
            firestoreRepo.sendFriendRequestByEmail(
                recipient = recipient,
                senderName = senderName,
                senderEmail = senderEmail,
                senderElo = senderElo,
            ).onSuccess {
                _uiState.update {
                    it.copy(friendActionFeedback = "${recipient.displayName} oyuncusuna arkadaşlık isteği gönderildi")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(friendActionFeedback = err.localizedMessage ?: "İstek gönderilemedi")
                }
            }
        }
    }

    fun acceptIncomingFriendRequest(friendshipId: String) {
        viewModelScope.launch {
            firestoreRepo.acceptFriendRequest(friendshipId)
                .onSuccess {
                    _uiState.update { it.copy(friendActionFeedback = "Arkadaşlık isteği kabul edildi") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(friendActionFeedback = err.localizedMessage ?: "İstek kabul edilemedi") }
                }
        }
    }

    fun removeOrDeclineFriendship(friendshipId: String) {
        viewModelScope.launch {
            firestoreRepo.removeOrDeclineFriendship(friendshipId)
                .onSuccess {
                    _uiState.update { it.copy(friendActionFeedback = "Arkadaşlık kaydı kaldırıldı") }
                }
                .onFailure { err ->
                    // Fallback to legacy owner subcollection removal if it came from legacy list
                    firestoreRepo.removeFriend(friendshipId)
                    _uiState.update {
                        it.copy(friendActionFeedback = err.localizedMessage ?: "Arkadaş kaldırılamadı")
                    }
                }
        }
    }

    fun markOfflineBeforeSignOut() {
        viewModelScope.launch {
            firestoreRepo.setOnlinePresence(false)
        }
    }

    fun redeemCode(code: String) {
        _uiState.update {
            it.copy(
                redeemLoading = true,
                redeemFeedback = null,
                redeemError = null,
            )
        }
        viewModelScope.launch {
            firestoreRepo.redeemFounderCode(code)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            playerRole = "kurucu",
                            redeemLoading = false,
                            redeemFeedback = "Kurucu yetkisi aktif edildi!",
                            redeemError = null,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            redeemLoading = false,
                            redeemFeedback = null,
                            redeemError = err.localizedMessage ?: "Geçersiz redeem kodu.",
                        )
                    }
                }
        }
    }

    fun selectGameCategory(category: GameCategory) {
        _uiState.update { it.copy(selectedGameCategory = category) }
    }

    fun requestOnlineMatchmaking(gameType: ArenaGameType) {
        startGameInternal(
            gameType = gameType,
            notifyFriends = true,
            opponentName = "Meydan Rakibi",
        )
    }

    fun createGameRoom(gameType: ArenaGameType, roomTitle: String, maxPlayers: Int = 2) {
        val hostName = _uiState.value.myStats?.displayName
            ?: _uiState.value.googleDisplayName.ifBlank { "Oyuncu" }
        viewModelScope.launch {
            firestoreRepo.createGameRoom(
                gameType = gameType.id,
                roomTitle = roomTitle,
                hostName = hostName,
                maxPlayers = maxPlayers,
            ).onSuccess {
                _uiState.update { it.copy(bannerMessage = "Oyun odası lobide açıldı!") }
            }.onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Oda açılamadı") }
            }
        }
    }

    fun dismissLiveAlert() {
        liveAlertJob?.cancel()
        _uiState.update { it.copy(liveAlertNotification = null) }
    }

    private fun scheduleLiveAlertAutoDismiss(alertId: String) {
        liveAlertJob?.cancel()
        liveAlertJob = viewModelScope.launch {
            delay(8000L)
            _uiState.update { current ->
                if (current.liveAlertNotification?.id == alertId) {
                    current.copy(liveAlertNotification = null)
                } else {
                    current
                }
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        if (notificationId.isBlank()) return
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = _uiState.value.notifications.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            firestoreRepo.markAllNotificationsRead(unreadIds)
                .onSuccess {
                    _uiState.update { it.copy(liveAlertNotification = null) }
                }
        }
    }

    fun deleteNotification(notificationId: String) {
        if (notificationId.isBlank()) return
        viewModelScope.launch {
            firestoreRepo.deleteNotification(notificationId)
                .onSuccess {
                    _uiState.update { current ->
                        if (current.liveAlertNotification?.id == notificationId) {
                            current.copy(liveAlertNotification = null)
                        } else {
                            current
                        }
                    }
                }
        }
    }

    fun joinRoomFromNotification(notification: FirestoreNotification) {
        dismissLiveAlert()
        if (!notification.read && notification.id.isNotBlank()) {
            markNotificationRead(notification.id)
        }
        val arenaType = ArenaGameType.fromId(notification.gameType.orEmpty())
        val roomId = notification.referenceId.trim()
        if (roomId.isBlank()) {
            startGameInternal(arenaType, notifyFriends = false)
            return
        }
        viewModelScope.launch {
            firestoreRepo.getGameRoomById(roomId)
                .onSuccess { room ->
                    joinGameRoom(room)
                }
                .onFailure {
                    _uiState.update {
                        it.copy(bannerMessage = "Oda kapanmış görünüyor, ${arenaType.title} başlatılıyor")
                    }
                    startGameInternal(arenaType, notifyFriends = false)
                }
        }
    }

    fun joinGameRoom(room: FirestoreGameRoom) {
        val playerName = _uiState.value.myStats?.displayName
            ?: _uiState.value.googleDisplayName.ifBlank { "Oyuncu" }
        val arenaType = ArenaGameType.fromId(room.gameType)
        val opponent = room.playerNames.firstOrNull {
            it.isNotBlank() && !it.equals(playerName, ignoreCase = true)
        } ?: if (room.hostId != currentUserId && room.hostName.isNotBlank()) {
            room.hostName
        } else {
            "Meydan Rakibi"
        }
        viewModelScope.launch {
            firestoreRepo.joinGameRoom(room.id, playerName)
                .onSuccess {
                    _uiState.update { it.copy(bannerMessage = "${room.roomTitle} odasına katıldınız") }
                    startGameInternal(arenaType, notifyFriends = false, opponentName = opponent)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Odaya katılınamadı") }
                }
        }
    }

    fun leaveGameRoom(roomId: String) {
        viewModelScope.launch {
            firestoreRepo.leaveOrCloseGameRoom(roomId)
                .onSuccess {
                    _uiState.update { it.copy(bannerMessage = "Oda güncellendi") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "İşlem tamamlanamadı") }
                }
        }
    }

    // ---- Playable Arena Games ----

    fun startGame(gameType: ArenaGameType) {
        startGameInternal(gameType, notifyFriends = true, opponentName = "Arena Botu")
    }

    fun restartGame(gameType: ArenaGameType) {
        startGameInternal(gameType, notifyFriends = false, opponentName = currentOpponentName)
    }

    private fun startGameInternal(
        gameType: ArenaGameType,
        notifyFriends: Boolean,
        opponentName: String = "Arena Botu",
    ) {
        timerJob?.cancel()
        currentOpponentName = opponentName.trim().take(48).ifBlank { "Arena Botu" }
        if (notifyFriends) {
            val senderName = _uiState.value.myStats?.displayName
                ?: _uiState.value.googleDisplayName.ifBlank { "Oyuncu" }
            viewModelScope.launch {
                firestoreRepo.notifyFriendsGameStarted(
                    gameType = gameType.id,
                    senderName = senderName,
                    roomId = "",
                )
            }
        }
        when (gameType) {
            ArenaGameType.KELIME_MEYDANI -> {
                val rack = TurkishWordEngine.generateRack()
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        wordGame = ActiveWordGameState(
                            rack = rack,
                            hints = TurkishWordEngine.findHintWords(rack, limit = 2),
                        ),
                    )
                }
            }
            ArenaGameType.SAYI_AVCISI -> {
                val puzzle = NumberDuelEngine.generatePuzzle()
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        numberGame = ActiveNumberGameState(
                            numbers = puzzle.numbers,
                            target = puzzle.target,
                        ),
                    )
                }
            }
            ArenaGameType.HIZLI_MATEMATIK -> {
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        speedMathGame = ActiveSpeedMathState(
                            question = SpeedMathEngine.generateQuestion(level = 1),
                        ),
                    )
                }
            }
            ArenaGameType.HAFIZA_KARTLARI -> {
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        memoryGame = ActiveMemoryState(
                            cards = MemoryMatchEngine.generateDeck(),
                        ),
                    )
                }
            }
            ArenaGameType.RENK_REFLEKSI -> {
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        colorReflexGame = ActiveColorReflexState(
                            prompt = ColorReflexEngine.nextPrompt(),
                        ),
                    )
                }
            }
            ArenaGameType.BILGI_YARISI -> {
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        triviaGame = ActiveTriviaState(
                            questions = TriviaEngine.generateQuiz(8),
                        ),
                    )
                }
            }
            ArenaGameType.ADAM_ASMACA -> {
                val puzzle = WordGuessEngine.nextPuzzle()
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        wordGuessGame = ActiveWordGuessState(
                            targetWord = puzzle.word,
                            categoryHint = puzzle.categoryHint,
                        ),
                    )
                }
            }
            ArenaGameType.XOX_ARENA -> {
                _uiState.update {
                    it.copy(
                        activeGameType = gameType,
                        matchmakingStatus = null,
                        xoxGame = ActiveXoxState(),
                    )
                }
            }
        }
        startTimer(gameType)
    }

    private fun startTimer(gameType: ArenaGameType) {
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentType = _uiState.value.activeGameType ?: break
                if (currentType != gameType) break
                when (gameType) {
                    ArenaGameType.KELIME_MEYDANI -> {
                        val left = _uiState.value.wordGame.timeLeftSec - 1
                        if (left <= 0) {
                            finishWordGame()
                            break
                        } else {
                            _uiState.update { it.copy(wordGame = it.wordGame.copy(timeLeftSec = left)) }
                        }
                    }
                    ArenaGameType.SAYI_AVCISI -> {
                        val left = _uiState.value.numberGame.timeLeftSec - 1
                        if (left <= 0) {
                            finishNumberGame()
                            break
                        } else {
                            _uiState.update { it.copy(numberGame = it.numberGame.copy(timeLeftSec = left)) }
                        }
                    }
                    ArenaGameType.HIZLI_MATEMATIK -> {
                        val left = _uiState.value.speedMathGame.timeLeftSec - 1
                        if (left <= 0) {
                            finishSpeedMath()
                            break
                        } else {
                            _uiState.update { it.copy(speedMathGame = it.speedMathGame.copy(timeLeftSec = left)) }
                        }
                    }
                    ArenaGameType.HAFIZA_KARTLARI -> {
                        val left = _uiState.value.memoryGame.timeLeftSec - 1
                        if (left <= 0) {
                            finishMemoryGame()
                            break
                        } else {
                            _uiState.update { it.copy(memoryGame = it.memoryGame.copy(timeLeftSec = left)) }
                        }
                    }
                    ArenaGameType.RENK_REFLEKSI -> {
                        val left = _uiState.value.colorReflexGame.timeLeftSec - 1
                        if (left <= 0) {
                            finishColorReflex()
                            break
                        } else {
                            _uiState.update { it.copy(colorReflexGame = it.colorReflexGame.copy(timeLeftSec = left)) }
                        }
                    }
                    ArenaGameType.BILGI_YARISI -> {
                        if (_uiState.value.triviaGame.finished) break
                        _uiState.update { it.copy(triviaGame = it.triviaGame.copy(elapsedSec = it.triviaGame.elapsedSec + 1)) }
                    }
                    ArenaGameType.ADAM_ASMACA -> {
                        if (_uiState.value.wordGuessGame.finished) break
                        _uiState.update { it.copy(wordGuessGame = it.wordGuessGame.copy(elapsedSec = it.wordGuessGame.elapsedSec + 1)) }
                    }
                    ArenaGameType.XOX_ARENA -> {
                        if (_uiState.value.xoxGame.finished) break
                        _uiState.update { it.copy(xoxGame = it.xoxGame.copy(elapsedSec = it.xoxGame.elapsedSec + 1)) }
                    }
                }
            }
        }
    }

    fun exitGame() {
        timerJob?.cancel()
        _uiState.update { it.copy(activeGameType = null) }
    }

    fun toggleLetterIndex(index: Int) {
        val wg = _uiState.value.wordGame
        if (wg.finished) return
        val updated = if (index in wg.selectedIndices) wg.selectedIndices - index else wg.selectedIndices + index
        _uiState.update { it.copy(wordGame = wg.copy(selectedIndices = updated, feedbackMessage = "")) }
    }

    fun clearWordSelection() {
        _uiState.update {
            it.copy(wordGame = it.wordGame.copy(selectedIndices = emptyList(), feedbackMessage = ""))
        }
    }

    fun shuffleRack() {
        val wg = _uiState.value.wordGame
        if (wg.finished) return
        _uiState.update {
            it.copy(wordGame = wg.copy(rack = wg.rack.shuffled(), selectedIndices = emptyList()))
        }
    }

    fun submitCurrentWord() {
        val wg = _uiState.value.wordGame
        if (wg.finished || wg.selectedIndices.isEmpty()) return
        val word = wg.selectedIndices.map { wg.rack[it] }.joinToString("")
        if (wg.foundWords.any { it.first == word }) {
            _uiState.update {
                it.copy(wordGame = wg.copy(selectedIndices = emptyList(), feedbackMessage = "'$word' zaten eklendi"))
            }
            return
        }

        TurkishWordEngine.validateAndScore(word, wg.rack)
            .onSuccess { pts ->
                _uiState.update {
                    it.copy(
                        wordGame = wg.copy(
                            selectedIndices = emptyList(),
                            foundWords = listOf(word to pts) + wg.foundWords,
                            score = wg.score + pts,
                            feedbackMessage = "+$pts puan! ($word)",
                        )
                    )
                }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(
                        wordGame = wg.copy(
                            selectedIndices = emptyList(),
                            feedbackMessage = err.message ?: "Geçersiz kelime",
                        )
                    )
                }
            }
    }

    fun finishWordGame() {
        timerJob?.cancel()
        val wg = _uiState.value.wordGame
        if (wg.finished) return
        val duration = (60 - wg.timeLeftSec).coerceAtLeast(1)
        val won = wg.score >= 80
        val accuracy = if (wg.foundWords.isEmpty()) 0 else 92
        viewModelScope.launch {
            val firestoreRes = firestoreRepo.recordMatchResult(
                gameType = ArenaGameType.KELIME_MEYDANI.id,
                score = wg.score,
                won = won,
                draw = false,
                durationSec = duration,
                accuracy = accuracy,
            )
            platformRepo.saveAndSyncMatch(
                gameType = ArenaGameType.KELIME_MEYDANI.id,
                score = wg.score,
                won = won,
                draw = false,
                durationSec = duration,
                accuracy = accuracy,
            )
            _uiState.update {
                it.copy(
                    wordGame = it.wordGame.copy(
                        finished = true,
                        syncedToServer = firestoreRes.isSuccess,
                    )
                )
            }
        }
    }

    fun pickNumberTile(index: Int) {
        val ng = _uiState.value.numberGame
        if (ng.finished || index in ng.usedIndices) return
        val first = ng.firstPickIndex
        val op = ng.selectedOp
        if (first == null) {
            _uiState.update { it.copy(numberGame = ng.copy(firstPickIndex = index, feedbackMessage = "")) }
            return
        }
        if (first == index) {
            _uiState.update { it.copy(numberGame = ng.copy(firstPickIndex = null, selectedOp = null)) }
            return
        }
        if (op == null) {
            _uiState.update { it.copy(numberGame = ng.copy(firstPickIndex = index)) }
            return
        }

        val a = ng.numbers[first]
        val b = ng.numbers[index]
        val result = NumberDuelEngine.applyOp(a, b, op)
        if (result == null) {
            _uiState.update {
                it.copy(
                    numberGame = ng.copy(
                        firstPickIndex = null,
                        selectedOp = null,
                        feedbackMessage = "Bu işlem tam sayı üretmedi",
                    )
                )
            }
            return
        }

        val newNumbers = ng.numbers + result
        val newUsed = ng.usedIndices + first + index
        val newBest = listOfNotNull(ng.bestValue, result).minByOrNull { abs(it - ng.target) }
        val stepText = "${maxOf(a, b)} ${op.symbol} ${minOf(a, b)} = $result"
        val exactHit = result == ng.target

        _uiState.update {
            it.copy(
                numberGame = ng.copy(
                    numbers = newNumbers,
                    usedIndices = newUsed,
                    firstPickIndex = null,
                    selectedOp = null,
                    historyLog = listOf(stepText) + ng.historyLog,
                    bestValue = newBest,
                    feedbackMessage = if (exactHit) "Tam isabet! $result" else stepText,
                )
            )
        }
        if (exactHit) {
            finishNumberGame()
        }
    }

    fun selectMathOp(op: MathOp) {
        val ng = _uiState.value.numberGame
        if (ng.finished || ng.firstPickIndex == null) return
        _uiState.update { it.copy(numberGame = ng.copy(selectedOp = op, feedbackMessage = "")) }
    }

    fun resetNumberPuzzle() {
        val ng = _uiState.value.numberGame
        if (ng.finished) return
        _uiState.update {
            it.copy(
                numberGame = ng.copy(
                    numbers = ng.numbers.take(6),
                    usedIndices = emptySet(),
                    firstPickIndex = null,
                    selectedOp = null,
                    historyLog = emptyList(),
                    bestValue = null,
                    feedbackMessage = "İşlemler sıfırlandı",
                )
            )
        }
    }

    fun finishNumberGame() {
        timerJob?.cancel()
        val ng = _uiState.value.numberGame
        if (ng.finished) return
        val diff = ng.bestValue?.let { abs(it - ng.target) } ?: 999
        val score = if (ng.bestValue == null) 0 else NumberDuelEngine.scoreFromDifference(diff, ng.timeLeftSec)
        val duration = (60 - ng.timeLeftSec).coerceAtLeast(1)
        val won = diff <= 15
        val accuracy = when {
            diff == 0 -> 100
            diff <= 5 -> 95
            diff <= 15 -> 85
            else -> 60
        }
        viewModelScope.launch {
            val firestoreRes = firestoreRepo.recordMatchResult(
                gameType = ArenaGameType.SAYI_AVCISI.id,
                score = score,
                won = won,
                draw = false,
                durationSec = duration,
                accuracy = accuracy,
            )
            platformRepo.saveAndSyncMatch(
                gameType = ArenaGameType.SAYI_AVCISI.id,
                score = score,
                won = won,
                draw = false,
                durationSec = duration,
                accuracy = accuracy,
            )
            _uiState.update {
                it.copy(
                    numberGame = it.numberGame.copy(
                        score = score,
                        finished = true,
                        syncedToServer = firestoreRes.isSuccess,
                    )
                )
            }
        }
    }

    // ---- 3. Speed Math ----

    fun answerSpeedMath(option: Int) {
        val sm = _uiState.value.speedMathGame
        if (sm.finished) return
        val correct = option == sm.question.correctAnswer
        val nextStreak = if (correct) sm.streak + 1 else 0
        val points = if (correct) 25 + (nextStreak * 5).coerceAtMost(35) else 0
        val nextCorrect = if (correct) sm.correctCount + 1 else sm.correctCount
        val nextTotal = sm.totalAttempts + 1
        val level = 1 + (nextCorrect / 4)
        _uiState.update {
            it.copy(
                speedMathGame = sm.copy(
                    question = SpeedMathEngine.generateQuestion(level = level),
                    score = sm.score + points,
                    streak = nextStreak,
                    correctCount = nextCorrect,
                    totalAttempts = nextTotal,
                    feedbackMessage = if (correct) "+$points puan! (${nextStreak} seri)" else "Yanlış! Doğru cevap ${sm.question.correctAnswer}",
                )
            )
        }
    }

    fun finishSpeedMath() {
        timerJob?.cancel()
        val sm = _uiState.value.speedMathGame
        if (sm.finished) return
        val duration = (45 - sm.timeLeftSec).coerceAtLeast(1)
        val accuracy = if (sm.totalAttempts == 0) 0 else ((sm.correctCount * 100) / sm.totalAttempts).coerceIn(0, 100)
        val won = sm.correctCount >= 5 && accuracy >= 60
        viewModelScope.launch {
            val synced = persistCompletedMatch(ArenaGameType.HIZLI_MATEMATIK, sm.score, won, false, duration, accuracy)
            _uiState.update {
                it.copy(speedMathGame = it.speedMathGame.copy(finished = true, syncedToServer = synced))
            }
        }
    }

    // ---- 4. Memory Match ----

    fun flipMemoryCard(index: Int) {
        val mm = _uiState.value.memoryGame
        if (mm.finished || mm.locked) return
        val card = mm.cards.getOrNull(index) ?: return
        if (card.matched || index in mm.revealedIndices) return

        val updatedRevealed = mm.revealedIndices + index
        if (updatedRevealed.size == 1) {
            _uiState.update { it.copy(memoryGame = mm.copy(revealedIndices = updatedRevealed, feedbackMessage = "")) }
            return
        }

        val firstIdx = updatedRevealed[0]
        val secondIdx = updatedRevealed[1]
        val firstCard = mm.cards[firstIdx]
        val secondCard = mm.cards[secondIdx]
        val nextMoves = mm.moves + 1

        if (firstCard.pairId == secondCard.pairId) {
            val updatedCards = mm.cards.map { c ->
                if (c.index == firstIdx || c.index == secondIdx) c.copy(matched = true) else c
            }
            val nextPairs = mm.matchedPairs + 1
            val nextScore = mm.score + 40
            val allMatched = nextPairs >= 8
            _uiState.update {
                it.copy(
                    memoryGame = mm.copy(
                        cards = updatedCards,
                        revealedIndices = emptyList(),
                        moves = nextMoves,
                        matchedPairs = nextPairs,
                        score = nextScore,
                        feedbackMessage = "Eşleşti! (${firstCard.label})",
                    )
                )
            }
            if (allMatched) {
                finishMemoryGame()
            }
        } else {
            _uiState.update {
                it.copy(
                    memoryGame = mm.copy(
                        revealedIndices = updatedRevealed,
                        moves = nextMoves,
                        locked = true,
                        feedbackMessage = "Eşleşmedi",
                    )
                )
            }
            viewModelScope.launch {
                delay(650L)
                _uiState.update { state ->
                    if (!state.memoryGame.finished) {
                        state.copy(
                            memoryGame = state.memoryGame.copy(
                                revealedIndices = emptyList(),
                                locked = false,
                            )
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun finishMemoryGame() {
        timerJob?.cancel()
        val mm = _uiState.value.memoryGame
        if (mm.finished) return
        val duration = (60 - mm.timeLeftSec).coerceAtLeast(1)
        val completedAll = mm.matchedPairs >= 8
        val timeBonus = if (completedAll) mm.timeLeftSec * 3 else 0
        val finalScore = mm.score + timeBonus
        val accuracy = if (mm.moves == 0) 0 else ((mm.matchedPairs * 100) / mm.moves).coerceIn(0, 100)
        viewModelScope.launch {
            val synced = persistCompletedMatch(ArenaGameType.HAFIZA_KARTLARI, finalScore, completedAll, false, duration, accuracy)
            _uiState.update {
                it.copy(memoryGame = it.memoryGame.copy(score = finalScore, finished = true, syncedToServer = synced))
            }
        }
    }

    // ---- 5. Color Reflex (Stroop) ----

    fun pickReflexColor(color: ArenaColorOption) {
        val cr = _uiState.value.colorReflexGame
        if (cr.finished) return
        val correct = color == cr.prompt.inkColor
        val nextStreak = if (correct) cr.streak + 1 else 0
        val points = if (correct) 20 + (nextStreak * 4).coerceAtMost(30) else 0
        val nextCorrect = if (correct) cr.correctCount + 1 else cr.correctCount
        val nextTotal = cr.totalAttempts + 1
        _uiState.update {
            it.copy(
                colorReflexGame = cr.copy(
                    prompt = ColorReflexEngine.nextPrompt(),
                    score = cr.score + points,
                    streak = nextStreak,
                    correctCount = nextCorrect,
                    totalAttempts = nextTotal,
                    feedbackMessage = if (correct) "+$points P! Harika refleks" else "Dikkat! Mürekkep rengini seç",
                )
            )
        }
    }

    fun finishColorReflex() {
        timerJob?.cancel()
        val cr = _uiState.value.colorReflexGame
        if (cr.finished) return
        val duration = (45 - cr.timeLeftSec).coerceAtLeast(1)
        val accuracy = if (cr.totalAttempts == 0) 0 else ((cr.correctCount * 100) / cr.totalAttempts).coerceIn(0, 100)
        val won = cr.correctCount >= 8 && accuracy >= 70
        viewModelScope.launch {
            val synced = persistCompletedMatch(ArenaGameType.RENK_REFLEKSI, cr.score, won, false, duration, accuracy)
            _uiState.update {
                it.copy(colorReflexGame = it.colorReflexGame.copy(finished = true, syncedToServer = synced))
            }
        }
    }

    // ---- 6. Trivia Quiz ----

    fun answerTrivia(optionIndex: Int) {
        val tr = _uiState.value.triviaGame
        if (tr.finished || tr.selectedOption != null) return
        val currentQ = tr.questions.getOrNull(tr.currentIndex) ?: return
        val correct = optionIndex == currentQ.correctIndex
        val nextCorrect = if (correct) tr.correctCount + 1 else tr.correctCount
        val nextScore = tr.score + if (correct) 40 else 0
        _uiState.update {
            it.copy(
                triviaGame = tr.copy(
                    selectedOption = optionIndex,
                    correctCount = nextCorrect,
                    score = nextScore,
                    feedbackMessage = if (correct) "Doğru yanıt! +40 P" else "Yanlış! Doğrusu: ${currentQ.options[currentQ.correctIndex]}",
                )
            )
        }
        viewModelScope.launch {
            delay(850L)
            val latest = _uiState.value.triviaGame
            if (latest.finished) return@launch
            val nextIdx = latest.currentIndex + 1
            if (nextIdx >= latest.questions.size) {
                finishTriviaGame()
            } else {
                _uiState.update {
                    it.copy(
                        triviaGame = it.triviaGame.copy(
                            currentIndex = nextIdx,
                            selectedOption = null,
                            feedbackMessage = "",
                        )
                    )
                }
            }
        }
    }

    fun finishTriviaGame() {
        timerJob?.cancel()
        val tr = _uiState.value.triviaGame
        if (tr.finished) return
        val total = tr.questions.size.coerceAtLeast(1)
        val accuracy = ((tr.correctCount * 100) / total).coerceIn(0, 100)
        val won = tr.correctCount >= (total / 2 + 1)
        val duration = tr.elapsedSec.coerceAtLeast(1)
        viewModelScope.launch {
            val synced = persistCompletedMatch(ArenaGameType.BILGI_YARISI, tr.score, won, false, duration, accuracy)
            _uiState.update {
                it.copy(triviaGame = it.triviaGame.copy(finished = true, syncedToServer = synced))
            }
        }
    }

    // ---- 7. Word Guess (Adam Asmaca) ----

    fun guessWordLetter(letter: Char) {
        val wg = _uiState.value.wordGuessGame
        if (wg.finished || letter in wg.guessedLetters) return
        val updatedGuesses = wg.guessedLetters + letter
        val isHit = letter in wg.targetWord
        val nextWrong = if (isHit) wg.wrongCount else wg.wrongCount + 1
        val solved = wg.targetWord.all { it in updatedGuesses }
        val failed = nextWrong >= wg.maxWrong

        if (solved || failed) {
            val remainingLives = (wg.maxWrong - nextWrong).coerceAtLeast(0)
            val finalScore = if (solved) 120 + remainingLives * 25 else wg.targetWord.count { it in updatedGuesses } * 10
            _uiState.update {
                it.copy(
                    wordGuessGame = wg.copy(
                        guessedLetters = updatedGuesses,
                        wrongCount = nextWrong,
                        score = finalScore,
                        won = solved,
                        feedbackMessage = if (solved) "Tebrikler! Kelimeyi buldun." else "Kelime: ${wg.targetWord}",
                    )
                )
            }
            finishWordGuess()
        } else {
            _uiState.update {
                it.copy(
                    wordGuessGame = wg.copy(
                        guessedLetters = updatedGuesses,
                        wrongCount = nextWrong,
                        feedbackMessage = if (isHit) "'$letter' harfi kelimede var!" else "'$letter' harfi yok ($nextWrong/${wg.maxWrong})",
                    )
                )
            }
        }
    }

    fun finishWordGuess() {
        timerJob?.cancel()
        val wg = _uiState.value.wordGuessGame
        if (wg.finished) return
        val totalAttempts = wg.guessedLetters.size.coerceAtLeast(1)
        val hits = wg.guessedLetters.count { it in wg.targetWord }
        val accuracy = ((hits * 100) / totalAttempts).coerceIn(0, 100)
        val duration = wg.elapsedSec.coerceAtLeast(1)
        viewModelScope.launch {
            val synced = persistCompletedMatch(ArenaGameType.ADAM_ASMACA, wg.score, wg.won, false, duration, accuracy)
            _uiState.update {
                it.copy(wordGuessGame = it.wordGuessGame.copy(finished = true, syncedToServer = synced))
            }
        }
    }

    // ---- 8. XOX Arena ----

    fun playXoxCell(index: Int) {
        val xox = _uiState.value.xoxGame
        if (xox.finished || xox.roundOutcome != null) return
        if (index !in xox.board.indices || xox.board[index].isNotEmpty()) return

        val afterPlayer = xox.board.toMutableList().apply { this[index] = "X" }
        val playerCheck = XoxEngine.checkOutcome(afterPlayer)
        if (playerCheck != null) {
            applyXoxRoundResult(afterPlayer, playerCheck)
            return
        }

        val botIdx = XoxEngine.pickBotMove(afterPlayer)
        val afterBot = if (botIdx != null) {
            afterPlayer.toMutableList().apply { this[botIdx] = "O" }
        } else {
            afterPlayer
        }
        val botCheck = XoxEngine.checkOutcome(afterBot)
        if (botCheck != null) {
            applyXoxRoundResult(afterBot, botCheck)
        } else {
            _uiState.update {
                it.copy(
                    xoxGame = xox.copy(
                        board = afterBot,
                        feedbackMessage = "Sıra sende (X)",
                    )
                )
            }
        }
    }

    private fun applyXoxRoundResult(board: List<String>, outcome: String) {
        val xox = _uiState.value.xoxGame
        val nextPlayerWins = xox.playerWins + if (outcome == "X") 1 else 0
        val nextBotWins = xox.botWins + if (outcome == "O") 1 else 0
        val nextDraws = xox.draws + if (outcome == "DRAW") 1 else 0
        val roundPoints = when (outcome) {
            "X" -> 100
            "DRAW" -> 40
            else -> 10
        }
        val msg = when (outcome) {
            "X" -> "${xox.round}. Raunt senin! +100 P"
            "DRAW" -> "${xox.round}. Raunt berabere! +40 P"
            else -> "${xox.round}. Rauntu Arena Botu aldı."
        }
        _uiState.update {
            it.copy(
                xoxGame = xox.copy(
                    board = board,
                    playerWins = nextPlayerWins,
                    botWins = nextBotWins,
                    draws = nextDraws,
                    roundOutcome = outcome,
                    score = xox.score + roundPoints,
                    feedbackMessage = msg,
                )
            )
        }
    }

    fun nextXoxRound() {
        val xox = _uiState.value.xoxGame
        if (xox.finished) return
        if (xox.round >= xox.maxRounds) {
            finishXoxGame()
        } else {
            _uiState.update {
                it.copy(
                    xoxGame = xox.copy(
                        board = List(9) { "" },
                        round = xox.round + 1,
                        roundOutcome = null,
                        feedbackMessage = "${xox.round + 1}. Raunt başladı! Hamle sırası sende (X)",
                    )
                )
            }
        }
    }

    fun finishXoxGame() {
        timerJob?.cancel()
        val xox = _uiState.value.xoxGame
        if (xox.finished) return
        val won = xox.playerWins > xox.botWins
        val draw = xox.playerWins == xox.botWins
        val duration = xox.elapsedSec.coerceAtLeast(1)
        val totalRounds = (xox.playerWins + xox.botWins + xox.draws).coerceAtLeast(1)
        val accuracy = (((xox.playerWins * 100) + (xox.draws * 50)) / totalRounds).coerceIn(0, 100)
        viewModelScope.launch {
            val synced = persistCompletedMatch(ArenaGameType.XOX_ARENA, xox.score, won, draw, duration, accuracy)
            _uiState.update {
                it.copy(xoxGame = it.xoxGame.copy(finished = true, syncedToServer = synced))
            }
        }
    }

    private suspend fun persistCompletedMatch(
        gameType: ArenaGameType,
        score: Int,
        won: Boolean,
        draw: Boolean,
        durationSec: Int,
        accuracy: Int,
    ): Boolean {
        val firestoreRes = firestoreRepo.recordMatchResult(
            gameType = gameType.id,
            score = score,
            won = won,
            draw = draw,
            durationSec = durationSec,
            accuracy = accuracy,
            opponentName = currentOpponentName,
        )
        platformRepo.saveAndSyncMatch(
            gameType = gameType.id,
            score = score,
            won = won,
            draw = draw,
            durationSec = durationSec,
            accuracy = accuracy,
        )
        return firestoreRes.isSuccess
    }
}
