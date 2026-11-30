package com.example.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

enum class WsConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

sealed interface WsIncomingEvent {
    data class ChatMessage(val message: ChatMessageDto) : WsIncomingEvent
    data class QueueWaiting(val gameType: String) : WsIncomingEvent
    data class MatchFound(val roomId: String, val gameType: String, val opponentName: String) : WsIncomingEvent
    data class RoomMove(val senderName: String, val moveSummary: String) : WsIncomingEvent
    data class Error(val message: String) : WsIncomingEvent
}

class WebSocketManager(
    private val client: OkHttpClient = ApiClientFactory.sharedOkHttpClient,
) {
    private var webSocket: WebSocket? = null

    private val _connectionState = MutableStateFlow(WsConnectionState.DISCONNECTED)
    val connectionState: StateFlow<WsConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<WsIncomingEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<WsIncomingEvent> = _events.asSharedFlow()

    fun connect(baseUrl: String, jwtToken: String) {
        if (jwtToken.isBlank()) {
            disconnect()
            return
        }
        disconnect()
        _connectionState.value = WsConnectionState.CONNECTING

        val wsUrl = baseUrl.trim()
            .trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://") + "/ws?token=$jwtToken"

        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connectionState.value = WsConnectionState.CONNECTED
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseAndEmit(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _connectionState.value = WsConnectionState.DISCONNECTED
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connectionState.value = WsConnectionState.DISCONNECTED
            }
        })
    }

    fun disconnect() {
        webSocket?.close(1000, "Oturum kapatıldı")
        webSocket = null
        _connectionState.value = WsConnectionState.DISCONNECTED
    }

    fun subscribeChannel(channel: String) {
        val json = JSONObject().apply {
            put("type", "chat:subscribe")
            put("channel", channel)
        }
        webSocket?.send(json.toString())
    }

    fun sendChatMessage(channel: String, content: String): Boolean {
        val socket = webSocket ?: return false
        val json = JSONObject().apply {
            put("type", "chat:send")
            put("channel", channel)
            put("content", content)
        }
        return socket.send(json.toString())
    }

    fun joinMatchmaking(gameType: String): Boolean {
        val socket = webSocket ?: return false
        val json = JSONObject().apply {
            put("type", "queue:join")
            put("gameType", gameType)
        }
        return socket.send(json.toString())
    }

    fun joinRoom(roomId: String): Boolean {
        val socket = webSocket ?: return false
        val json = JSONObject().apply {
            put("type", "room:join")
            put("roomId", roomId)
        }
        return socket.send(json.toString())
    }

    private fun parseAndEmit(raw: String) {
        try {
            val root = JSONObject(raw)
            when (root.optString("type")) {
                "chat:message" -> {
                    val data = root.getJSONObject("data")
                    _events.tryEmit(
                        WsIncomingEvent.ChatMessage(
                            ChatMessageDto(
                                id = data.optString("id"),
                                channel = data.optString("channel", "global"),
                                sender_id = data.optString("sender_id"),
                                sender_name = data.optString("sender_name"),
                                content = data.optString("content"),
                                created_at = data.optString("created_at"),
                            )
                        )
                    )
                }
                "queue:waiting" -> {
                    val data = root.getJSONObject("data")
                    _events.tryEmit(WsIncomingEvent.QueueWaiting(data.optString("gameType")))
                }
                "match:matched" -> {
                    val data = root.getJSONObject("data")
                    val players = data.optJSONArray("players")
                    val oppName = if (players != null && players.length() > 0) {
                        players.getJSONObject(0).optString("displayName", "Rakip")
                    } else "Rakip"
                    _events.tryEmit(
                        WsIncomingEvent.MatchFound(
                            roomId = data.optString("roomId"),
                            gameType = data.optString("gameType"),
                            opponentName = oppName,
                        )
                    )
                }
                "room:event" -> {
                    val data = root.getJSONObject("data")
                    _events.tryEmit(
                        WsIncomingEvent.RoomMove(
                            senderName = data.optString("displayName", "Oyuncu"),
                            moveSummary = data.optString("event", "hamle"),
                        )
                    )
                }
                "error" -> {
                    _events.tryEmit(WsIncomingEvent.Error(root.optString("message", "Hata")))
                }
            }
        } catch (_: Exception) {
        }
    }
}
