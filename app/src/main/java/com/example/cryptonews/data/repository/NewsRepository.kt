package com.example.cryptonews.data.repository

import com.example.cryptonews.data.api.NewsApiService
import com.example.cryptonews.data.api.models.NewsArticle
import com.example.cryptonews.data.api.models.ApiResponse
import com.example.cryptonews.data.database.dao.FavoriteNewsDao
import com.example.cryptonews.data.database.entities.FavoriteNewsEntity
import com.example.cryptonews.utils.Constants
import kotlinx.coroutines.flow.Flow

class NewsRepository(
    private val apiService: NewsApiService,
    private val favoriteNewsDao: FavoriteNewsDao
) {

    private fun processApiResponse(response: ApiResponse): List<NewsArticle> {
        val statusOk = response.status?.equals("success", true) == true || response.status?.equals("ok", true) == true

        if (!statusOk) {
            val message = response.message?.takeIf { it.isNotBlank() }
                ?: "API error: ${response.status ?: "unknown"}"
            throw IllegalStateException(message)
        }

        return response.results?.filter {
            !it.title.isNullOrBlank() && !it.url.isNullOrBlank()
        } ?: emptyList()
    }

    suspend fun getCryptoNews(page: Int = 0, language: String? = null): List<NewsArticle> {
        val pageToken = if (page > 0) page.toString() else null
        val query = Constants.CRYPTO_QUERY.trim().takeIf { it.isNotBlank() }
        val languageFilter = language?.trim()?.takeIf { it.isNotBlank() }
        val response = apiService.getCryptoNews(
            apiKey = Constants.API_KEY,
            query = query,
            language = languageFilter,
            page = pageToken
        )
        return processApiResponse(response)
    }

    suspend fun addToFavorites(article: NewsArticle) {
        val url = article.url ?: return

        val entity = FavoriteNewsEntity(
            url = url,
            articleId = article.articleId ?: url,
            title = article.title ?: "No title",
            description = article.description ?: "",
            imageUrl = article.imageUrl,
            publishedAt = article.publishedAt ?: "",
            sourceName = article.sourceName ?: "Unknown",
            author = article.creator?.firstOrNull(),
            content = article.content
        )

        favoriteNewsDao.insert(entity)
    }

    suspend fun removeFromFavorites(url: String?) {
        if (url.isNullOrBlank()) return
        favoriteNewsDao.deleteByUrl(url)
    }

    fun isFavorite(url: String): Flow<Boolean> {
        return favoriteNewsDao.isFavorite(url)
    }

    fun getAllFavorites(): Flow<List<FavoriteNewsEntity>> {
        return favoriteNewsDao.getAll()
    }
}
