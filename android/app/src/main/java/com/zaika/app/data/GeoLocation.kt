package com.zaika.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * A real place the user picked (map pin / GPS / saved address).
 * Address parts come only from OpenStreetMap Nominatim reverse
 * geocoding — when that fails they stay blank and the UI shows the
 * raw coordinates instead of inventing an address.
 */
data class PickedLocation(
    val latitude: Double?,
    val longitude: Double?,
    val title: String,
    val addressLine: String,
    val area: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = ""
) {
    fun coordinatesText(): String =
        if (latitude != null && longitude != null) {
            String.format("%.5f, %.5f", latitude, longitude)
        } else {
            ""
        }
}

object Nominatim {
    private const val USER_AGENT = "Zaika/0.2.1 (Android food delivery app)"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.content?.trim().orEmpty()

    private fun parsePlace(root: JsonObject, lat: Double, lng: Double): PickedLocation {
        val address = root["address"]?.jsonObject
        fun part(vararg keys: String): String {
            if (address == null) return ""
            for (key in keys) {
                val value = address.str(key)
                if (value.isNotBlank()) return value
            }
            return ""
        }
        val area = part(
            "suburb", "neighbourhood", "city_district", "quarter",
            "residential", "road", "hamlet", "village"
        )
        val city = part("city", "town", "municipality", "county", "state_district")
        val state = part("state")
        val pin = part("postcode").filter { it.isDigit() }.take(6)
        val displayName = root.str("display_name")
        val title = when {
            area.isNotBlank() -> area
            city.isNotBlank() -> city
            else -> "Pinned location"
        }
        return PickedLocation(
            latitude = lat,
            longitude = lng,
            title = title,
            addressLine = displayName.ifBlank { title },
            area = area,
            city = city,
            state = state,
            pinCode = pin
        )
    }

    /** Reverse-geocode a point; null when Nominatim is unreachable. */
    suspend fun reverse(lat: Double, lng: Double): PickedLocation? =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://nominatim.openstreetmap.org/reverse".toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("format", "jsonv2")
                    .addQueryParameter("lat", lat.toString())
                    .addQueryParameter("lon", lng.toString())
                    .addQueryParameter("zoom", "18")
                    .addQueryParameter("addressdetails", "1")
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept-Language", "en")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    val root = json.parseToJsonElement(body).jsonObject
                    if (root.str("display_name").isBlank()) {
                        null
                    } else {
                        parsePlace(root, lat, lng)
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

    /** Place search (India); empty list when nothing matches / offline. */
    suspend fun search(query: String): List<PickedLocation> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://nominatim.openstreetmap.org/search".toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("format", "jsonv2")
                    .addQueryParameter("q", query)
                    .addQueryParameter("limit", "5")
                    .addQueryParameter("countrycodes", "in")
                    .addQueryParameter("addressdetails", "1")
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept-Language", "en")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    val body = response.body?.string() ?: return@withContext emptyList()
                    json.parseToJsonElement(body).jsonArray.mapNotNull { element ->
                        val obj = element.jsonObject
                        val lat = obj.str("lat").toDoubleOrNull()
                        val lng = obj.str("lon").toDoubleOrNull()
                        if (lat == null || lng == null) null else parsePlace(obj, lat, lng)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
}
