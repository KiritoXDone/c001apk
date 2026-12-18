package com.example.c001apk.compose.logic.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.c001apk.compose.logic.model.FavoriteReplyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteReplyDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(data: FavoriteReplyEntity)

    @Query("SELECT * FROM FavoriteReplyEntity ORDER BY savedTime DESC")
    fun loadAllListFlow(): Flow<List<FavoriteReplyEntity>>

    @Query("SELECT id FROM FavoriteReplyEntity")
    fun loadAllIdsFlow(): Flow<List<String>>

    @Query("SELECT 1 FROM FavoriteReplyEntity WHERE id = :id LIMIT 1")
    suspend fun isExist(id: String): Boolean

    @Query("DELETE FROM FavoriteReplyEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM FavoriteReplyEntity")
    suspend fun deleteAll()

    @Query("DELETE FROM FavoriteReplyEntity WHERE uid = :uid")
    suspend fun deleteByUid(uid: String)
}
