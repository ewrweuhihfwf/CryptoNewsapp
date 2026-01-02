package com.example.cryptonews.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cryptonews.data.database.entities.FavoriteNewsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteNewsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favoriteNewsEntity: FavoriteNewsEntity)

    @Query("SELECT * FROM favorite_news ORDER BY savedAt DESC")
    fun getAll(): Flow<List<FavoriteNewsEntity>>

    @Query("DELETE FROM favorite_news WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_news WHERE url = :url)")
    fun isFavorite(url: String): Flow<Boolean>
}
