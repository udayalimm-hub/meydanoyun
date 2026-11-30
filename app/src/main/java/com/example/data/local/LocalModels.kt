package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "meydan_session_prefs")

data class SessionConfig(
    val serverUrl: String = "http://10.0.2.2:8080",
    val authToken: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USERNAME = stringPreferencesKey("username")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
    }

    val sessionFlow: Flow<SessionConfig> = context.dataStore.data.map { prefs ->
        SessionConfig(
            serverUrl = prefs[Keys.SERVER_URL] ?: "http://10.0.2.2:8080",
            authToken = prefs[Keys.AUTH_TOKEN] ?: "",
            userId = prefs[Keys.USER_ID] ?: "",
            username = prefs[Keys.USERNAME] ?: "",
            displayName = prefs[Keys.DISPLAY_NAME] ?: "",
        )
    }

    suspend fun saveServerUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = normalized.ifBlank { "http://10.0.2.2:8080" }
        }
    }

    suspend fun saveAuthSession(
        token: String,
        userId: String,
        username: String,
        displayName: String,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTH_TOKEN] = token
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USERNAME] = username
            prefs[Keys.DISPLAY_NAME] = displayName
        }
    }

    suspend fun clearAuthSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.AUTH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.DISPLAY_NAME)
        }
    }
}

@Entity(tableName = "local_matches")
data class LocalMatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val score: Int,
    val won: Boolean,
    val draw: Boolean,
    val durationSec: Int,
    val accuracy: Int,
    val syncedToServer: Boolean,
    val playedAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface LocalMatchDao {
    @Insert
    suspend fun insertMatch(match: LocalMatchEntity)

    @Query("SELECT * FROM local_matches ORDER BY playedAtMillis DESC LIMIT 30")
    fun observeRecentMatches(): Flow<List<LocalMatchEntity>>

    @Query("SELECT * FROM local_matches ORDER BY score DESC LIMIT 20")
    fun observeTopScores(): Flow<List<LocalMatchEntity>>
}

@Database(entities = [LocalMatchEntity::class], version = 1, exportSchema = false)
abstract class MeydanDatabase : RoomDatabase() {
    abstract fun localMatchDao(): LocalMatchDao

    companion object {
        @Volatile
        private var INSTANCE: MeydanDatabase? = null

        fun getInstance(context: Context): MeydanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeydanDatabase::class.java,
                    "meydanoyun_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
