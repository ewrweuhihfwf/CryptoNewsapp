package com.example.cryptonews.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.cryptonews.data.api.models.NewsArticle
import com.example.cryptonews.data.database.entities.FavoriteNewsEntity
import com.example.cryptonews.data.repository.NewsRepository
import com.example.cryptonews.utils.Constants
import com.example.cryptonews.utils.NewsPreferences
import com.example.cryptonews.utils.TranslationManager
import com.example.cryptonews.ui.models.TranslatedArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Locale
import java.util.TimeZone
class NewsViewModel(application: Application) : AndroidViewModel(application) {

    // Repository
    private val repository by lazy {
        val api = com.example.cryptonews.data.api.RetrofitInstance.api
        val db = com.example.cryptonews.data.database.NewsDatabase.getDatabase(application)
        NewsRepository(api, db.favoriteNewsDao())
    }

    // LiveData
    private val _newsList = MutableLiveData<List<NewsArticle>>(emptyList())
    val newsList: LiveData<List<NewsArticle>> = _newsList

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>(null)
    val errorMessage: LiveData<String?> = _error

    private val _favorites = MutableLiveData<List<FavoriteNewsEntity>>(emptyList())
    val favorites: LiveData<List<FavoriteNewsEntity>> = _favorites

    private val _favoriteUrls = MutableLiveData<Set<String>>(emptySet())
    val favoriteUrls: LiveData<Set<String>> = _favoriteUrls

    private val _translations = MutableLiveData<Map<String, TranslatedArticle>>(emptyMap())
    val translations: LiveData<Map<String, TranslatedArticle>> = _translations

    private var currentPage = 0
    private var languageFilter = NewsPreferences.getLanguage(application)
    private var effectiveLanguageFilter = languageFilter
    private var dateFilter = NewsPreferences.getDateFilter(application)
    private var coinFilters = NewsPreferences.getCoinFilters(application)
    private var rawNewsList: List<NewsArticle> = emptyList()
    private val translationManager = TranslationManager()
    private var contentTranslationJob: Job? = null
    private var predownloadJob: Job? = null
    private val previewInFlight = Collections.synchronizedSet(mutableSetOf<String>())

    private val coinKeywordMap = mapOf(
        "btc" to listOf("bitcoin", "btc"),
        "eth" to listOf("ethereum", "eth"),
        "bnb" to listOf("binance", "bnb"),
        "sol" to listOf("solana", "sol"),
        "xrp" to listOf("xrp", "ripple"),
        "ada" to listOf("cardano", "ada"),
        "doge" to listOf("dogecoin", "doge"),
        "dot" to listOf("polkadot", "dot"),
        "ltc" to listOf("litecoin", "ltc"),
        "ton" to listOf("toncoin", "ton")
    )

    init {
        loadNews()
        observeFavorites()
    }

    fun loadNews() {
        if (_isLoading.value == true) return

        viewModelScope.launch {
            _isLoading.postValue(true)
            _error.postValue(null)

            try {
                val news = fetchNewsWithFallback()
                rawNewsList = news
                predownloadModels(news)
                applyFilters()
                currentPage = 0
            } catch (e: Exception) {
                _error.postValue(e.message ?: "Unknown error")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun refreshNews() {
        loadNews()
    }

    fun loadNextPage() {
        if (_isLoading.value == true) return

        viewModelScope.launch {
            _isLoading.postValue(true)

            try {
                val nextPage = currentPage + 1
                val news = repository.getCryptoNews(page = nextPage, language = effectiveLanguageFilter)

                if (news.isNotEmpty()) {
                    rawNewsList = rawNewsList + news
                    applyFilters()
                    currentPage = nextPage
                }
            } catch (e: Exception) {
                _error.postValue("Failed to load more news")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    suspend fun toggleFavorite(article: NewsArticle) {
        val url = article.url
        if (url.isNullOrBlank()) return
        if (isFavorite(url)) {
            repository.removeFromFavorites(url)
        } else {
            repository.addToFavorites(article)
        }
    }


    suspend fun isFavorite(url: String): Boolean {
        return repository.isFavorite(url).first()
    }


    private fun observeFavorites() {
        viewModelScope.launch {
            repository.getAllFavorites().collect { favoritesList ->
                _favorites.postValue(favoritesList)
                _favoriteUrls.postValue(favoritesList.map { it.url }.toSet())
            }
        }
    }

    fun clearError() {
        _error.postValue(null)
    }

    fun getCurrentPage(): Int = currentPage

    fun setLanguage(language: String) {
        if (languageFilter == language) return
        languageFilter = language
        effectiveLanguageFilter = languageFilter
        contentTranslationJob?.cancel()
        predownloadJob?.cancel()
        previewInFlight.clear()
        _translations.postValue(emptyMap())
        currentPage = 0
        loadNews()
    }

    fun setDateFilter(filter: String) {
        if (dateFilter == filter) return
        dateFilter = filter
        applyFilters()
    }

    fun setCoinFilters(filters: Set<String>) {
        if (coinFilters == filters) return
        coinFilters = filters
        applyFilters()
    }

    fun resetFilters() {
        languageFilter = Constants.LANGUAGES
        effectiveLanguageFilter = languageFilter
        dateFilter = NewsPreferences.DATE_ALL
        coinFilters = emptySet()
        contentTranslationJob?.cancel()
        predownloadJob?.cancel()
        previewInFlight.clear()
        _translations.postValue(emptyMap())
        currentPage = 0
        loadNews()
    }

    private fun applyFilters() {
        val keywordSet = coinFilters
            .flatMap { coinKeywordMap[it].orEmpty() }
            .map { it.lowercase(Locale.getDefault()) }
            .toSet()

        val filtered = rawNewsList.filter { article ->
            matchesDate(article) && matchesCoin(article, keywordSet)
        }
        _newsList.postValue(filtered)
    }

    private suspend fun fetchNewsWithFallback(): List<NewsArticle> {
        val primary = repository.getCryptoNews(language = languageFilter)
        if (primary.isNotEmpty() || languageFilter.isBlank() || languageFilter == Constants.LANGUAGES) {
            effectiveLanguageFilter = languageFilter
            return primary
        }
        val fallback = repository.getCryptoNews(language = Constants.LANGUAGES)
        effectiveLanguageFilter = Constants.LANGUAGES
        return fallback
    }

    fun ensureContentTranslation(article: NewsArticle) {
        if (!shouldTranslate()) return
        val key = article.url ?: return
        val existing = _translations.value?.get(key)
        val needsTitle = existing?.title == null && !article.title.isNullOrBlank()
        val needsDescription = existing?.description == null && !article.description.isNullOrBlank()
        val needsContent = existing?.content == null && !article.content.isNullOrBlank()
        if (!needsTitle && !needsDescription && !needsContent) return

        contentTranslationJob?.cancel()
        contentTranslationJob = viewModelScope.launch(Dispatchers.IO) {
            val sourceHint = resolveSourceLanguage(article)
            val translatedTitle = if (needsTitle) {
                translationManager.translate(article.title.orEmpty(), languageFilter, sourceHint)
            } else {
                existing?.title
            }
            val translatedDescription = if (needsDescription) {
                translationManager.translate(article.description.orEmpty(), languageFilter, sourceHint)
            } else {
                existing?.description
            }
            val translatedContent = if (needsContent) {
                translationManager.translate(article.content.orEmpty(), languageFilter, sourceHint)
            } else {
                existing?.content
            }
            val map = _translations.value?.toMutableMap() ?: mutableMapOf()
            val latest = map[key] ?: TranslatedArticle()
            map[key] = latest.copy(
                title = translatedTitle ?: latest.title,
                description = translatedDescription ?: latest.description,
                content = translatedContent ?: latest.content
            )
            _translations.postValue(map)
        }
    }

    fun ensurePreviewTranslation(article: NewsArticle) {
        if (!shouldTranslate()) return
        val key = article.url ?: return
        val existing = _translations.value?.get(key)
        if (existing?.title != null) return
        if (!previewInFlight.add(key)) return
        val title = article.title?.takeIf { it.isNotBlank() } ?: run {
            previewInFlight.remove(key)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val translatedTitle = translationManager.translate(
                    title,
                    languageFilter,
                    resolveSourceLanguage(article)
                )
                val map = _translations.value?.toMutableMap() ?: mutableMapOf()
                val latest = map[key] ?: TranslatedArticle()
                map[key] = latest.copy(title = translatedTitle)
                _translations.postValue(map)
            } finally {
                previewInFlight.remove(key)
            }
        }
    }

    private fun shouldTranslate(): Boolean {
        return languageFilter.isNotBlank() && !languageFilter.contains(",")
    }

    private fun resolveSourceLanguage(article: NewsArticle): String? {
        return translationManager.resolveLanguageTag(article.language)
    }

    private fun predownloadModels(articles: List<NewsArticle>) {
        if (!shouldTranslate()) return
        val target = languageFilter
        val sources = articles.mapNotNull { it.language?.trim()?.takeIf { lang -> lang.isNotEmpty() } }
            .toSet()
            .ifEmpty {
                Constants.LANGUAGES.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }
        predownloadJob?.cancel()
        predownloadJob = viewModelScope.launch(Dispatchers.IO) {
            translationManager.predownloadModels(target, sources)
        }
    }

    private fun matchesDate(article: NewsArticle): Boolean {
        if (dateFilter == NewsPreferences.DATE_ALL) return true
        val publishedAt = parseDateMillis(article.publishedAt) ?: return false
        val now = System.currentTimeMillis()
        val windowMs = when (dateFilter) {
            NewsPreferences.DATE_24H -> 24 * 60 * 60 * 1000L
            NewsPreferences.DATE_7D -> 7 * 24 * 60 * 60 * 1000L
            NewsPreferences.DATE_30D -> 30 * 24 * 60 * 60 * 1000L
            else -> 0L
        }
        return windowMs == 0L || publishedAt >= (now - windowMs)
    }

    private fun matchesCoin(article: NewsArticle, keywordSet: Set<String>): Boolean {
        if (keywordSet.isEmpty()) return true
        val text = buildString {
            article.title?.let { append(it).append(' ') }
            article.description?.let { append(it).append(' ') }
            article.content?.let { append(it).append(' ') }
            article.keywords?.let { append(it.joinToString(" ")).append(' ') }
        }.lowercase(Locale.getDefault())
        return keywordSet.any { text.contains(it) }
    }

    private fun parseDateMillis(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.getDefault())
                if (pattern.contains("'Z'")) {
                    format.timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = format.parse(value)
                if (date != null) return date.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    override fun onCleared() {
        super.onCleared()
        contentTranslationJob?.cancel()
        predownloadJob?.cancel()
        previewInFlight.clear()
        translationManager.close()
    }
}
