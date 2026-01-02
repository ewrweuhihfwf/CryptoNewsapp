package com.example.cryptonews.utils

import android.content.Context

object NewsPreferences {
    private const val PREFS_NAME = "news_settings"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_DATE_FILTER = "date_filter"
    private const val KEY_COIN_FILTERS = "coin_filters"
    private const val COIN_SEPARATOR = ","

    const val DATE_ALL = "all"
    const val DATE_24H = "24h"
    const val DATE_7D = "7d"
    const val DATE_30D = "30d"

    fun getLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, Constants.LANGUAGES) ?: Constants.LANGUAGES
    }

    fun setLanguage(context: Context, value: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, value).apply()
    }

    fun getDateFilter(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DATE_FILTER, DATE_ALL) ?: DATE_ALL
    }

    fun setDateFilter(context: Context, value: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DATE_FILTER, value).apply()
    }

    fun getCoinFilters(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_COIN_FILTERS, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split(COIN_SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun setCoinFilters(context: Context, values: Set<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = values.joinToString(COIN_SEPARATOR)
        prefs.edit().putString(KEY_COIN_FILTERS, raw).apply()
    }

    fun reset(context: Context) {
        setLanguage(context, Constants.LANGUAGES)
        setDateFilter(context, DATE_ALL)
        setCoinFilters(context, emptySet())
    }
}
