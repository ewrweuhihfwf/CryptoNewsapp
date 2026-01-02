package com.example.cryptonews.data.api.models

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.io.Serializable
import java.lang.reflect.Type

data class NewsResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("totalResults") val totalResults: Int?,
    @SerializedName("results") val results: List<NewsArticle>?,
    @SerializedName("nextPage") val nextPage: String?,
    @SerializedName("message") val message: String? = null
)

data class NewsArticle(
    @SerializedName("article_id") val articleId: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("link") val url: String? = null,
    @SerializedName("keywords") val keywords: List<String>? = null,
    @SerializedName("creator") val creator: List<String>? = null,
    @SerializedName("video_url") val videoUrl: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("content") val content: String? = null,
    @SerializedName("pubDate") val publishedAt: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("source_id") val sourceId: String? = null,
    @SerializedName("source_priority") val sourcePriority: Int? = null,
    @SerializedName("source_name") val sourceName: String? = null,
    @SerializedName("source_url") val sourceUrl: String? = null,
    @SerializedName("source_icon") val sourceIcon: String? = null,
    @SerializedName("language") val language: String? = null,
    @SerializedName("country") val country: List<String>? = null,
    @SerializedName("category") val category: List<String>? = null,
    @JsonAdapter(StringListAdapter::class)
    @SerializedName("ai_tag") val aiTag: List<String>? = null,
    @SerializedName("sentiment") val sentiment: String? = null,
    @JsonAdapter(SentimentStatsAdapter::class)
    @SerializedName("sentiment_stats") val sentimentStats: SentimentStats? = null,
    @JsonAdapter(StringListAdapter::class)
    @SerializedName("ai_region") val aiRegion: List<String>? = null
) : Serializable {
    fun authorDisplay(): String {
        return creator?.joinToString(", ") ?: sourceName ?: "Unknown"
    }

    fun titleDisplay(): String {
        return title ?: "No title available"
    }

    fun descriptionDisplay(): String {
        return description ?: content ?: "No description available"
    }
}

data class SentimentStats(
    @SerializedName("positive") val positive: Double? = null,
    @SerializedName("neutral") val neutral: Double? = null,
    @SerializedName("negative") val negative: Double? = null
) : Serializable

class SentimentStatsAdapter : JsonDeserializer<SentimentStats?> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): SentimentStats? {
        if (json == null || json.isJsonNull) return null
        if (json.isJsonObject) {
            return parseObject(json)
        }
        if (json.isJsonPrimitive && json.asJsonPrimitive.isString) {
            val raw = json.asString
            if (raw.isBlank()) return null
            return runCatching {
                val element = JsonParser().parse(raw)
                if (element.isJsonObject) parseObject(element) else null
            }.getOrNull()
        }
        return null
    }

    private fun parseObject(element: JsonElement): SentimentStats {
        val obj = element.asJsonObject
        val positive = obj.get("positive")?.takeIf { it.isJsonPrimitive }?.asDouble
        val neutral = obj.get("neutral")?.takeIf { it.isJsonPrimitive }?.asDouble
        val negative = obj.get("negative")?.takeIf { it.isJsonPrimitive }?.asDouble
        return SentimentStats(positive, neutral, negative)
    }
}

class StringListAdapter : JsonDeserializer<List<String>?> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): List<String>? {
        if (json == null || json.isJsonNull) return null
        if (json.isJsonArray) {
            val values = json.asJsonArray.mapNotNull { element ->
                if (element.isJsonPrimitive && element.asJsonPrimitive.isString) {
                    element.asString.trim().takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            }
            return values.ifEmpty { null }
        }
        if (json.isJsonPrimitive && json.asJsonPrimitive.isString) {
            val value = json.asString.trim()
            return if (value.isNotEmpty()) listOf(value) else null
        }
        return null
    }
}
typealias ApiResponse = NewsResponse
