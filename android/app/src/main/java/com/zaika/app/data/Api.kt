package com.zaika.app.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

interface ZaikaApi {
    @GET("api/v1/health")
    suspend fun health(): HealthResponse

    @POST("api/v1/auth/otp/request")
    suspend fun requestOtp(@Body body: OtpRequestBody): OtpRequestResponse

    @POST("api/v1/auth/otp/verify")
    suspend fun verifyOtp(@Body body: OtpVerifyBody): AuthResponse

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body body: RefreshBody): AuthResponse

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body body: RefreshBody): OkResponse

    @GET("api/v1/me")
    suspend fun me(@Header("Authorization") auth: String): MeResponse

    @GET("api/v1/discovery/restaurants")
    suspend fun restaurants(
        @Query("search") search: String? = null,
        @Query("vegOnly") vegOnly: Boolean? = null,
        @Query("sort") sort: String? = null,
        @Query("cuisine") cuisine: String? = null
    ): RestaurantsResponse

    @GET("api/v1/discovery/restaurants/{slug}")
    suspend fun restaurant(@Path("slug") slug: String): RestaurantDetailResponse

    @GET("api/v1/discovery/search")
    suspend fun search(@Query("q") query: String): SearchResponse

    @GET("api/v1/discovery/banners")
    suspend fun banners(@Query("placement") placement: String? = null): BannersResponse

    @GET("api/v1/discovery/categories")
    suspend fun categories(): CategoriesResponse

    @GET("api/v1/cart")
    suspend fun cart(@Header("Authorization") auth: String): CartResponse

    @POST("api/v1/cart/items")
    suspend fun addCartItem(
        @Header("Authorization") auth: String,
        @Body body: AddCartItemBody
    ): CartResponse

    @PATCH("api/v1/cart/items/{id}")
    suspend fun patchCartItem(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: PatchCartItemBody
    ): CartResponse

    @DELETE("api/v1/cart/items/{id}")
    suspend fun deleteCartItem(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): CartResponse

    @POST("api/v1/cart/quote")
    suspend fun quote(
        @Header("Authorization") auth: String,
        @Body body: QuoteBody
    ): QuoteResponse
}

class ApiException(val code: String, message: String, val httpStatus: Int = 0) :
    Exception(message)

object ApiFactory {
    @OptIn(ExperimentalSerializationApi::class)
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    /** Normalise a user-entered server URL to a Retrofit base URL. */
    fun normaliseBaseUrl(raw: String): String {
        var url = raw.trim()
        if (url.isEmpty()) url = DEFAULT_SERVER_URL
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://$url"
        if (!url.endsWith("/")) url += "/"
        return url
    }

    fun create(serverUrl: String): ZaikaApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(normaliseBaseUrl(serverUrl))
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(ZaikaApi::class.java)
    }

    /** Emulator host loopback; on a real phone set a tunnel/LAN URL in Profile. */
    const val DEFAULT_SERVER_URL = "http://10.0.2.2:3600"
}

/** Run an API call, translating HTTP/network failures into honest messages. */
suspend fun <T> apiCall(block: suspend () -> T): T {
    try {
        return block()
    } catch (e: HttpException) {
        val raw = try {
            e.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        val parsed = raw?.let {
            try {
                ApiFactory.json.decodeFromString(ApiErrorBody.serializer(), it)
            } catch (_: Exception) {
                null
            }
        }
        throw ApiException(
            code = parsed?.code ?: "HTTP_${e.code()}",
            message = parsed?.message ?: "Server error (${e.code()})",
            httpStatus = e.code()
        )
    } catch (e: IOException) {
        throw ApiException(
            code = "NETWORK",
            message = "Cannot reach the Zaika server. Check the server URL in Profile and your connection."
        )
    }
}
