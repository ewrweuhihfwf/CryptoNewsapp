package com.example.cryptonews.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_news")
data class FavoriteNewsEntity(
    @PrimaryKey val url: String,
    val articleId: String?,
    val title: String,
    val description: String?,
    val imageUrl: String?,
    val publishedAt: String,
    val sourceName: String,
    val author: String?,
    val content: String?,
    val savedAt: Long = System.currentTimeMillis()
)