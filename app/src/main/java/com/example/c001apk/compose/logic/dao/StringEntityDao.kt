package com.example.c001apk.compose.logic.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.c001apk.compose.logic.model.StringEntity
import kotlinx.coroutines.flow.Flow

private const val RECENT_EMOJI_LIMIT = 27

@Dao
interface StringEntityDao {

    @Insert
    suspend fun insert(data: StringEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertList(list: List<StringEntity>)

    @Query("SELECT * FROM StringEntity ORDER BY id DESC")
    fun loadAllListFlow(): Flow<List<StringEntity>>

    @Query("SELECT data FROM StringEntity")
    suspend fun loadAllData(): List<String>

    @Query("SELECT 1 FROM StringEntity WHERE data = :data LIMIT 1")
    suspend fun isExist(data: String): Boolean

    @Transaction
    @Query("SELECT 1 FROM StringEntity WHERE :data LIKE '%' || data || '%' LIMIT 1")
    suspend fun isContain(data: String): Boolean

    @Query("DELETE FROM StringEntity WHERE data = :data")
    suspend fun delete(data: String)

    @Query("DELETE FROM StringEntity")
    suspend fun deleteAll()

    @Query("UPDATE StringEntity SET id = :newId WHERE data = :data")
    suspend fun updateHistory(data: String, newId: Long)

    @Query("SELECT * FROM StringEntity ORDER BY id DESC LIMIT $RECENT_EMOJI_LIMIT")
    fun loadRecentEmojis(): Flow<List<StringEntity>>

    @Query("""
        INSERT OR REPLACE INTO StringEntity (data, id)
        SELECT :emoji, MAX(:timestamp, COALESCE(MAX(id), 0) + 1) FROM StringEntity
    """)
    suspend fun moveEmojiToFront(emoji: String, timestamp: Long)

    @Query("DELETE FROM StringEntity WHERE data NOT IN (SELECT data FROM StringEntity ORDER BY id DESC LIMIT $RECENT_EMOJI_LIMIT)")
    suspend fun trimRecentEmojis()

    @Transaction
    suspend fun rememberEmoji(emoji: String, timestamp: Long) {
        moveEmojiToFront(emoji, timestamp)
        trimRecentEmojis()
    }

}
