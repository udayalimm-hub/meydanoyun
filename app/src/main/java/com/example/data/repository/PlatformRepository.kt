package com.example.data.repository

import android.content.Context
import com.example.data.local.LocalMatchEntity
import com.example.data.local.MeydanDatabase
import com.example.data.local.SessionConfig
import com.example.data.local.SessionPreferences
import com.example.data.remote.ApiClientFactory
import com.example.data.remote.AuthResponse
import com.example.data.remote.ChatMessageDto
import com.example.data.remote.FriendItemDto
import com.example.data.remote.FriendRequestBody
import com.example.data.remote.LeaderboardEntryDto
import com.example.data.remote.LoginRequest
import com.example.data.remote.MatchSubmitRequest
import com.example.data.remote.MeydanApiService
import com.example.data.remote.RegisterRequest
import com.example.data.remote.SystemMetricsDto
import com.example.data.remote.UserStatsDto
import com.example.data.remote.WebSocketManager
import com.example.data.remote.WsConnectionState
import com.example.data.remote.WsIncomingEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import retrofit2.HttpException

class PlatformRepository(context: Context) {
    private val sessionPrefs = SessionPreferences(context)
    private val localDb = MeydanDatabase.getInstance(context)
    private val matchDao = localDb.localMatchDao()
    private val wsManager = WebSocketManager()

    private var cachedUrl: String = ""
    private var apiService: MeydanApiService? = null

    val sessionFlow: Flow<SessionConfig> = sessionPrefs.sessionFlow
    val recentMatchesFlow: Flow<List<LocalMatchEntity>> = matchDao.observeRecentMatches()
    val localTopScoresFlow: Flow<List<LocalMatchEntity>> = matchDao.observeTopScores()
    val wsConnectionState: StateFlow<WsConnectionState> = wsManager.connectionState
    val wsEvents: SharedFlow<WsIncomingEvent> = wsManager.events

    private suspend fun api(): MeydanApiService {
        val url = sessionPrefs.sessionFlow.first().serverUrl
        val current = apiService
        if (current != null && cachedUrl == url) return current
        cachedUrl = url
        return ApiClientFactory.create(url).also { apiService = it }
    }

    suspend fun updateServerUrl(url: String) {
        sessionPrefs.saveServerUrl(url)
        apiService = null
    }

    suspend fun fetchSystemMetrics(): Result<SystemMetricsDto> = runCatchingApi {
        api().getSystemMetrics()
    }

    suspend fun register(
        username: String,
        displayName: String,
        password: String,
    ): Result<AuthResponse> = runCatchingApi {
        val res = api().register(RegisterRequest(username, displayName, password))
        sessionPrefs.saveAuthSession(res.token, res.user.id, res.user.username, res.user.displayName)
        val url = sessionPrefs.sessionFlow.first().serverUrl
        wsManager.connect(url, res.token)
        res
    }

    suspend fun login(username: String, password: String): Result<AuthResponse> = runCatchingApi {
        val res = api().login(LoginRequest(username, password))
        sessionPrefs.saveAuthSession(res.token, res.user.id, res.user.username, res.user.displayName)
        val url = sessionPrefs.sessionFlow.first().serverUrl
        wsManager.connect(url, res.token)
        res
    }

    suspend fun logout() {
        wsManager.disconnect()
        sessionPrefs.clearAuthSession()
    }

    suspend fun connectWebSocketIfAuthenticated() {
        val session = sessionPrefs.sessionFlow.first()
        if (session.authToken.isNotBlank()) {
            wsManager.connect(session.serverUrl, session.authToken)
        }
    }

    suspend fun fetchLeaderboard(type: String): Result<List<LeaderboardEntryDto>> = runCatchingApi {
        api().getLeaderboard(type = type, limit = 50).entries
    }

    suspend fun fetchMyStats(): Result<Pair<String?, UserStatsDto>> = runCatchingApi {
        val token = sessionPrefs.sessionFlow.first().authToken
        require(token.isNotBlank()) { "Önce giriş yapmalısınız" }
        val res = api().getMyStats("Bearer $token")
        res.source to res.stats
    }

    suspend fun fetchFriends(): Result<List<FriendItemDto>> = runCatchingApi {
        val token = sessionPrefs.sessionFlow.first().authToken
        require(token.isNotBlank()) { "Önce giriş yapmalısınız" }
        api().getFriends("Bearer $token").friends
    }

    suspend fun sendFriendRequest(targetUsername: String): Result<Unit> = runCatchingApi {
        val token = sessionPrefs.sessionFlow.first().authToken
        require(token.isNotBlank()) { "Önce giriş yapmalısınız" }
        api().sendFriendRequest("Bearer $token", FriendRequestBody(targetUsername))
    }

    suspend fun acceptFriend(friendshipId: String): Result<Unit> = runCatchingApi {
        val token = sessionPrefs.sessionFlow.first().authToken
        require(token.isNotBlank()) { "Önce giriş yapmalısınız" }
        api().acceptFriend("Bearer $token", friendshipId)
    }

    suspend fun removeFriend(friendshipId: String): Result<Unit> = runCatchingApi {
        val token = sessionPrefs.sessionFlow.first().authToken
        require(token.isNotBlank()) { "Önce giriş yapmalısınız" }
        api().removeFriend("Bearer $token", friendshipId)
    }

    suspend fun fetchChatHistory(channel: String): Result<List<ChatMessageDto>> = runCatchingApi {
        api().getChatHistory(channel = channel, limit = 50).messages
    }

    fun subscribeChannel(channel: String) = wsManager.subscribeChannel(channel)

    fun sendChatMessage(channel: String, content: String): Boolean =
        wsManager.sendChatMessage(channel, content)

    fun joinMatchmaking(gameType: String): Boolean = wsManager.joinMatchmaking(gameType)

    suspend fun saveAndSyncMatch(
        gameType: String,
        score: Int,
        won: Boolean,
        draw: Boolean,
        durationSec: Int,
        accuracy: Int,
    ): Boolean {
        val token = sessionPrefs.sessionFlow.first().authToken
        var synced = false
        if (token.isNotBlank()) {
            val remoteResult = runCatchingApi {
                api().submitMatch(
                    bearerToken = "Bearer $token",
                    body = MatchSubmitRequest(
                        gameType = gameType,
                        mode = "arena",
                        score = score,
                        won = won,
                        draw = draw,
                        durationSec = durationSec,
                        accuracy = accuracy,
                    ),
                )
            }
            synced = remoteResult.isSuccess
        }
        matchDao.insertMatch(
            LocalMatchEntity(
                gameType = gameType,
                score = score,
                won = won,
                draw = draw,
                durationSec = durationSec,
                accuracy = accuracy,
                syncedToServer = synced,
            )
        )
        return synced
    }

    private suspend inline fun <T> runCatchingApi(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val raw = e.response()?.errorBody()?.string()
            val msg = try {
                if (!raw.isNullOrBlank()) JSONObject(raw).optString("error", "Sunucu hatası (${e.code()})")
                else "Sunucu hatası (${e.code()})"
            } catch (_: Exception) {
                "Sunucu hatası (${e.code()})"
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.message ?: "Sunucu bağlantısı kurulamadı"
                )
            )
        }
    }
}
