package com.example.data.api.tether

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface TetherKbApi {

    @GET("kb/paginated")
    suspend fun getKbArticles(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 10,
        @Query("category") category: String? = null,
        @Query("block") block: String? = null,
        @Query("q") q: String? = null
    ): Response<KbPaginatedResponseDto>

    @GET("kb/blocks")
    suspend fun getKbBlocks(
        @Query("category") category: String? = null
    ): Response<List<String>>
}
