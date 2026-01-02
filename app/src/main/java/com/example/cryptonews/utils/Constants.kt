package com.example.cryptonews.utils

object Constants {
    // Newsdata.io API
    const val BASE_URL = "https://newsdata.io/api/1/"
    const val API_KEY = "pub_87cf6c6c38ac4c479a917239e448f371"

    // Query parameters
    const val CRYPTO_QUERY = "(crypto OR cryptocurrency) AND market AND (bitcoin OR ethereum)"
    const val LANGUAGES = "en,ka,ru"

    // Database
    const val DATABASE_NAME = "crypto_news_database"

    // Navigation arguments
    const val ARG_NEWS_ID = "newsId"

    // Time intervals for updates
    const val NEWS_UPDATE_INTERVAL = 30 * 60 * 1000L // 30 minutes
}
