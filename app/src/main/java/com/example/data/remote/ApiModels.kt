package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SystemMetricsDto(
    val instanceId: String,
    val postgresOk: Boolean,
    val postgresLatencyMs: Int,
    val redisOk: Boolean,
    val redisLatencyMs: Int,
    val onlinePlayers: Int,
    val uptimeSec: Int,
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val username: String,
    val displayName: String,
    val password: String,
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val username: String,
    val password: String,
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val username: String,
    val displayName: String,
    val eloRating: Int,
    val level: Int,
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token: String,
    val user: AuthUserDto,
)

@JsonClass(generateAdapter = true)
data class UserStatsDto(
    val userId: String,
    val username: String,
    val displayName: String,
    val eloRating: Int,
    val level: Int,
    val xp: Int,
    val totalMatches: Int,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val winStreak: Int,
    val bestWinStreak: Int,
    val totalScore: Long,
    val fastestWinSec: Int?,
    val avgAccuracy: Double,
)

@JsonClass(generateAdapter = true)
data class UserStatsResponse(
    val source: String? = null,
    val stats: UserStatsDto,
)

@JsonClass(generateAdapter = true)
data class LeaderboardEntryDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val displayName: String,
    val score: Int,
)

@JsonClass(generateAdapter = true)
data class LeaderboardResponse(
    val type: String,
    val entries: List<LeaderboardEntryDto>,
)

@JsonClass(generateAdapter = true)
data class MatchSubmitRequest(
    val gameType: String,
    val mode: String,
    val score: Int,
    val won: Boolean,
    val draw: Boolean,
    val durationSec: Int,
    val accuracy: Int,
    val opponentElo: Int = 1000,
)

@JsonClass(generateAdapter = true)
data class MatchSubmitResponse(
    val eloDelta: Int,
    val stats: UserStatsDto?,
)

@JsonClass(generateAdapter = true)
data class FriendItemDto(
    val friendshipId: String,
    val status: String,
    val incoming: Boolean,
    val friendId: String,
    val username: String,
    val displayName: String,
    val eloRating: Int,
    val level: Int,
    val online: Boolean,
)

@JsonClass(generateAdapter = true)
data class FriendsResponse(
    val friends: List<FriendItemDto>,
)

@JsonClass(generateAdapter = true)
data class FriendRequestBody(
    val username: String,
)

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
    val id: String,
    val channel: String,
    val sender_id: String,
    val sender_name: String,
    val content: String,
    val created_at: String,
)

@JsonClass(generateAdapter = true)
data class ChatHistoryResponse(
    val channel: String,
    val messages: List<ChatMessageDto>,
)
