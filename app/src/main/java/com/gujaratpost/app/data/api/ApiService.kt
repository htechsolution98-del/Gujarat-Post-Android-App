package com.gujaratpost.app.data.api

import com.gujaratpost.app.data.models.AdsResponseData
import com.gujaratpost.app.data.models.ApiResponse
import com.gujaratpost.app.data.models.ArticleDetailResponseData
import com.gujaratpost.app.data.models.ArticlesResponseData
import com.gujaratpost.app.data.models.CategoriesResponseData
import com.gujaratpost.app.data.models.GalleryResponseData
import com.gujaratpost.app.data.models.ReelsResponseData
import com.gujaratpost.app.data.models.VideosResponseData
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("api/public/articles")
    suspend fun getArticles(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("categorySlug") categorySlug: String? = null,
        @Query("query") query: String? = null,
        @Query("isTrending") isTrending: Boolean? = null,
        @Query("isBreaking") isBreaking: Boolean? = null,
        @Query("sort") sort: String? = "latest"
    ): Response<ApiResponse<ArticlesResponseData>>

    @GET("api/public/articles")
    suspend fun getBreakingArticles(
        @Query("isBreaking") isBreaking: Boolean = true,
        @Query("limit") limit: Int = 5
    ): Response<ApiResponse<ArticlesResponseData>>

    @GET("api/public/articles/{slugOrId}")
    suspend fun getArticleDetail(
        @Path("slugOrId") slugOrId: String
    ): Response<ApiResponse<ArticleDetailResponseData>>

    @GET("api/public/categories")
    suspend fun getCategories(): Response<ApiResponse<CategoriesResponseData>>

    @GET("api/public/videos")
    suspend fun getVideos(
        @Query("limit") limit: Int = 12
    ): Response<ApiResponse<VideosResponseData>>

    @GET("api/public/reels")
    suspend fun getReels(): Response<ApiResponse<ReelsResponseData>>

    @GET("api/public/gallery")
    suspend fun getGalleryPhotos(
        @Query("limit") limit: Int = 40
    ): Response<ApiResponse<GalleryResponseData>>

    @GET("api/public/ads")
    suspend fun getAds(): Response<ApiResponse<AdsResponseData>>
}
