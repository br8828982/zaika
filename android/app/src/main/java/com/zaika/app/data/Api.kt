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

    // ---- Addresses ----
    // Mutation endpoints whose response shape is not part of the contract
    // return Unit: Retrofit discards any body, errors still throw.

    @GET("api/v1/addresses")
    suspend fun addresses(@Header("Authorization") auth: String): AddressesResponse

    @POST("api/v1/addresses")
    suspend fun createAddress(
        @Header("Authorization") auth: String,
        @Body body: AddressBody
    ): Unit

    @PATCH("api/v1/addresses/{id}")
    suspend fun patchAddress(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: AddressBody
    ): Unit

    @DELETE("api/v1/addresses/{id}")
    suspend fun deleteAddress(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): Unit

    // ---- Orders ----

    @POST("api/v1/orders")
    suspend fun placeOrder(
        @Header("Authorization") auth: String,
        @Body body: PlaceOrderBody
    ): OrderDetailResponse

    @GET("api/v1/orders")
    suspend fun orders(
        @Header("Authorization") auth: String,
        @Query("scope") scope: String
    ): OrdersResponse

    @GET("api/v1/orders/{id}")
    suspend fun orderDetail(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): OrderDetailResponse

    @POST("api/v1/orders/{id}/cancel")
    suspend fun cancelOrder(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: CancelOrderBody
    ): Unit

    @POST("api/v1/orders/{id}/reorder")
    suspend fun reorder(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): ReorderResponse

    @POST("api/v1/orders/{id}/review")
    suspend fun reviewOrder(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: ReviewBody
    ): Unit

    // ---- Notifications ----

    @GET("api/v1/notifications")
    suspend fun notifications(@Header("Authorization") auth: String): NotificationsResponse

    @POST("api/v1/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): Unit

    @POST("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(@Header("Authorization") auth: String): Unit

    // ---- Partner ----

    @GET("api/v1/partner/restaurants")
    suspend fun partnerRestaurants(
        @Header("Authorization") auth: String
    ): PartnerRestaurantsResponse

    @GET("api/v1/partner/orders")
    suspend fun partnerOrders(
        @Header("Authorization") auth: String,
        @Query("scope") scope: String
    ): PartnerOrdersResponse

    @POST("api/v1/partner/orders/{id}/accept")
    suspend fun partnerAccept(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: PartnerAcceptBody
    ): Unit

    @POST("api/v1/partner/orders/{id}/reject")
    suspend fun partnerReject(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: PartnerRejectBody
    ): Unit

    @POST("api/v1/partner/orders/{id}/preparing")
    suspend fun partnerPreparing(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): Unit

    @POST("api/v1/partner/orders/{id}/ready")
    suspend fun partnerReady(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): Unit

    @GET("api/v1/partner/menu")
    suspend fun partnerMenu(
        @Header("Authorization") auth: String,
        @Query("restaurantId") restaurantId: String
    ): PartnerMenuResponse

    @PATCH("api/v1/partner/menu/items/{id}")
    suspend fun patchPartnerMenuItem(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: PatchMenuItemBody
    ): Unit

    @PATCH("api/v1/partner/restaurants/{id}")
    suspend fun patchPartnerRestaurant(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body body: PatchPartnerRestaurantBody
    ): Unit

    @GET("api/v1/partner/stats")
    suspend fun partnerStats(@Header("Authorization") auth: String): PartnerStats

    // ---- Rider ----

    @GET("api/v1/rider/me")
    suspend fun riderMe(@Header("Authorization") auth: String): RiderMeResponse

    @POST("api/v1/rider/online")
    suspend fun riderOnline(
        @Header("Authorization") auth: String,
        @Body body: RiderOnlineBody
    ): Unit

    @GET("api/v1/rider/deliveries/available")
    suspend fun riderAvailable(
        @Header("Authorization") auth: String
    ): RiderDeliveriesResponse

    @GET("api/v1/rider/deliveries/active")
    suspend fun riderActive(@Header("Authorization") auth: String): RiderActiveResponse

    @POST("api/v1/rider/deliveries/{orderId}/accept")
    suspend fun riderAccept(
        @Header("Authorization") auth: String,
        @Path("orderId") orderId: String
    ): Unit

    @POST("api/v1/rider/deliveries/{orderId}/picked-up")
    suspend fun riderPickedUp(
        @Header("Authorization") auth: String,
        @Path("orderId") orderId: String
    ): Unit

    @POST("api/v1/rider/deliveries/{orderId}/delivered")
    suspend fun riderDelivered(
        @Header("Authorization") auth: String,
        @Path("orderId") orderId: String,
        @Body body: RiderDeliveredBody
    ): Unit

    @POST("api/v1/rider/location")
    suspend fun riderLocation(
        @Header("Authorization") auth: String,
        @Body body: RiderLocationBody
    ): Unit

    @GET("api/v1/rider/earnings")
    suspend fun riderEarnings(@Header("Authorization") auth: String): RiderEarnings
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
