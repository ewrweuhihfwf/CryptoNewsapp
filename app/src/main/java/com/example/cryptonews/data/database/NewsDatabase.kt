package com.example.cryptonews.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.cryptonews.data.database.dao.FavoriteNewsDao
import com.example.cryptonews.data.database.entities.FavoriteNewsEntity

@Database(entities = [FavoriteNewsEntity::class], version = 1)
abstract class NewsDatabase : RoomDatabase() {

    abstract fun favoriteNewsDao(): FavoriteNewsDao

    companion object {
        @Volatile
        private var INSTANCE: NewsDatabase? = null

        fun getDatabase(context: Context): NewsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NewsDatabase::class.java,
                    "news_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
