package com.example.cryptonews.utils

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class TranslationManager {
    private val maxChars = 4000
    private val translators = ConcurrentHashMap<String, Translator>()
    private val languageIdentifier = LanguageIdentification.getClient()
    private val downloadConditions = DownloadConditions.Builder().build()
    private val nameMap = mapOf(
        "english" to "en",
        "russian" to "ru",
        "georgian" to "ka",
        "ukrainian" to "uk",
        "korean" to "ko",
        "japanese" to "ja",
        "chinese" to "zh",
        "hindi" to "hi",
        "spanish" to "es",
        "french" to "fr",
        "german" to "de",
        "italian" to "it",
        "portuguese" to "pt",
        "turkish" to "tr"
    )

    suspend fun translate(
        text: String,
        targetLanguageTag: String,
        sourceLanguageTag: String? = null
    ): String {
        val normalized = text.trim()
        if (normalized.isEmpty()) return text

        val target = resolveLanguageTag(targetLanguageTag) ?: return text
        val source = resolveLanguageTag(sourceLanguageTag) ?: detectSourceLanguage(normalized) ?: return text
        if (source == target) return text

        val translator = getTranslator(source, target)
        return try {
            translator.downloadModelIfNeeded(downloadConditions).await()
            translateChunked(translator, normalized)
        } catch (_: Exception) {
            text
        }
    }

    private suspend fun detectSourceLanguage(text: String): String? {
        return try {
            val lang = languageIdentifier.identifyLanguage(text).await()
            if (lang == "und") null else TranslateLanguage.fromLanguageTag(lang)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveLanguageTag(input: String?): String? {
        val normalized = input?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        if (normalized.isEmpty()) return null
        val mapped = nameMap[normalized] ?: normalized
        return TranslateLanguage.fromLanguageTag(mapped)
    }

    suspend fun predownloadModels(targetLanguageTag: String, sourceLanguageTags: Set<String>) {
        val target = resolveLanguageTag(targetLanguageTag) ?: return
        sourceLanguageTags.forEach { sourceTag ->
            val source = resolveLanguageTag(sourceTag) ?: return@forEach
            if (source == target) return@forEach
            try {
                getTranslator(source, target).downloadModelIfNeeded(downloadConditions).await()
            } catch (_: Exception) {
                // ignore download failures
            }
        }
    }

    private fun getTranslator(source: String, target: String): Translator {
        val key = "$source->$target"
        return translators.getOrPut(key) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(source)
                .setTargetLanguage(target)
                .build()
            Translation.getClient(options)
        }
    }

    private suspend fun translateChunked(translator: Translator, text: String): String {
        if (text.length <= maxChars) {
            return translator.translate(text).await()
        }
        val builder = StringBuilder(text.length)
        var start = 0
        while (start < text.length) {
            val end = (start + maxChars).coerceAtMost(text.length)
            val chunk = text.substring(start, end)
            builder.append(translator.translate(chunk).await())
            start = end
        }
        return builder.toString()
    }

    fun close() {
        translators.values.forEach { it.close() }
        translators.clear()
        languageIdentifier.close()
    }
}
