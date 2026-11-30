package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface MeydanApiService {
    @GET("api/v1/system/metrics")
    suspend fun getSystemMetrics(): SystemMetricsDto

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/v1/leaderboard")
    suspend fun getLeaderboard(
        @Query("type") type: String,
        @Query("limit") limit: Int = 50,
    ): LeaderboardResponse

    @GET("api/v1/users/me/stats")
    suspend fun getMyStats(
        @Header("Authorization") bearerToken: String,
    ): UserStatsResponse

    @POST("api/v1/matches/submit")
    suspend fun submitMatch(
        @Header("Authorization") bearerToken: String,
        @Body body: MatchSubmitRequest,
    ): MatchSubmitResponse

    @GET("api/v1/friends")
    suspend fun getFriends(
        @Header("Authorization") bearerToken: String,
    ): FriendsResponse

    @POST("api/v1/friends/request")
    suspend fun sendFriendRequest(
        @Header("Authorization") bearerToken: String,
        @Body body: FriendRequestBody,
    )

    @POST("api/v1/friends/{id}/accept")
    suspend fun acceptFriend(
        @Header("Authorization") bearerToken: String,
        @Path("id") friendshipId: String,
    )

    @DELETE("api/v1/friends/{id}")
    suspend fun removeFriend(
        @Header("Authorization") bearerToken: String,
        @Path("id") friendshipId: String,
    )

    @GET("api/v1/chat/history")
    suspend fun getChatHistory(
        @Query("channel") channel: String,
        @Query("limit") limit: Int = 50,
    ): ChatHistoryResponse
}

object ApiClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val sharedOkHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    fun create(baseUrl: String): MeydanApiService {
        val normalized = baseUrl.trim().trimEnd('/') + "/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(sharedOkHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MeydanApiService::class.java)
    }
}
