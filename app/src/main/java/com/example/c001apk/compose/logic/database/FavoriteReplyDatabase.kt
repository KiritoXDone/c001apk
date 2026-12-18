package com.example.c001apk.compose.logic.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.c001apk.compose.logic.dao.FavoriteReplyDao
import com.example.c001apk.compose.logic.model.FavoriteReplyEntity

@Database(version = 1, entities = [FavoriteReplyEntity::class])
abstract class FavoriteReplyDatabase : RoomDatabase() {
    abstract fun favoriteReplyDao(): FavoriteReplyDao
}
