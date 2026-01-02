package com.example.cryptonews.data.api

import com.example.cryptonews.data.api.models.ApiResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface NewsApiService {

    @GET("crypto")
    suspend fun getCryptoNews(
        @Query("apikey") apiKey: String,
        @Query("q") query: String? = null,
        @Query("language") language: String? = null,
        @Query("removeduplicate") removeDuplicate: Int = 1,
        @Query("page") page: String? = null,
        @Query("size") pageSize: Int = 10
    ): ApiResponse
}
