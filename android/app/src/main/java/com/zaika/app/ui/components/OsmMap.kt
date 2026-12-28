package com.zaika.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zaika.app.data.haversineKm
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Real OpenStreetMap (osmdroid MAPNIK tiles) with an OSRM driving route.
 * If the public OSRM router cannot be reached, a dashed straight line is
 * drawn and labelled as a straight-line estimate — never a fake route.
 */

enum class MarkerKind { RESTAURANT, CUSTOMER, RIDER }

data class MapMarker(
    val position: LatLng,
    val title: String,
    val kind: MarkerKind
)

private val osrmClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(8, TimeUnit.SECONDS)
    .build()

private val osrmJson = Json { ignoreUnknownKeys = true }

/** Fetch a real driving route polyline from the public OSRM router. */
private suspend fun fetchOsrmRoute(from: LatLng, to: LatLng): List<GeoPoint>? =
    withContext(Dispatchers.IO) {
        try {
            val url = "https://router.project-osrm.org/route/v1/driving/" +
                "${from.lng},${from.lat};${to.lng},${to.lat}" +
                "?overview=full&geometries=geojson"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Zaika/0.2.2 (Android)")
                .build()
            osrmClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val root = osrmJson.parseToJsonElement(body).jsonObject
                val routes = root["routes"]?.jsonArray ?: return@withContext null
                val first = routes.firstOrNull()?.jsonObject ?: return@withContext null
                val coordinates = first["geometry"]?.jsonObject
                    ?.get("coordinates")?.jsonArray ?: return@withContext null
                val points = coordinates.mapNotNull { pair ->
                    val arr = pair.jsonArray
                    if (arr.size < 2) {
                        null
                    } else {
                        val lng = arr[0].jsonPrimitive.content.toDoubleOrNull()
                        val lat = arr[1].jsonPrimitive.content.toDoubleOrNull()
                        if (lat == null || lng == null) null else GeoPoint(lat, lng)
                    }
                }
                points.ifEmpty { null }
            }
        } catch (_: Exception) {
            null
        }
    }

/** Canvas-drawn map pin (no drawable resources needed). */
private fun pinBitmap(kind: MarkerKind): Bitmap {
    val size = 96
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val fillColor = when (kind) {
        MarkerKind.RESTAURANT -> android.graphics.Color.rgb(0x7F, 0x1D, 0x2D)
        MarkerKind.CUSTOMER -> android.graphics.Color.rgb(0xF5, 0x9E, 0x0B)
        MarkerKind.RIDER -> android.graphics.Color.rgb(0x1E, 0x8E, 0x3E)
    }
    val letter = when (kind) {
        MarkerKind.RESTAURANT -> "R"
        MarkerKind.CUSTOMER -> "H"
        MarkerKind.RIDER -> "D"
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
    // Teardrop: circle head + triangle tail pointing down.
    canvas.drawCircle(size / 2f, size * 0.36f, size * 0.32f, paint)
    val tail = Path().apply {
        moveTo(size * 0.28f, size * 0.52f)
        lineTo(size * 0.72f, size * 0.52f)
        lineTo(size / 2f, size * 0.98f)
        close()
    }
    canvas.drawPath(tail, paint)
    // White core + letter.
    val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(size / 2f, size * 0.36f, size * 0.21f, core)
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        textSize = size * 0.30f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val textY = size * 0.36f - (text.descent() + text.ascent()) / 2f
    canvas.drawText(letter, size / 2f, textY, text)
    return bitmap
}

@Composable
fun OsmMap(
    markers: List<MapMarker>,
    routeFrom: LatLng?,
    routeTo: LatLng?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalZaikaTokens.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        val config = Configuration.getInstance()
        config.userAgentValue = "Zaika/0.2.2 (Android)"
        val basePath = File(context.cacheDir, "osmdroid")
        config.osmdroidBasePath = basePath
        config.osmdroidTileCache = File(basePath, "tiles")
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setTilesScaledToDpi(true)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            controller.setZoom(14.0)
            zoomController.setVisibility(
                org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER
            )
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    // Route state: real OSRM polyline, or dashed straight-line fallback.
    var routePoints by remember { mutableStateOf<List<GeoPoint>?>(null) }
    var routeIsStraightLine by remember { mutableStateOf(false) }
    var lastRouteFrom by remember { mutableStateOf<LatLng?>(null) }
    var lastRouteTo by remember { mutableStateOf<LatLng?>(null) }

    LaunchedEffect(routeFrom, routeTo) {
        val from = routeFrom
        val to = routeTo
        if (from == null || to == null || from == to) {
            routePoints = null
            routeIsStraightLine = false
            lastRouteFrom = null
            lastRouteTo = null
            return@LaunchedEffect
        }
        // Avoid hammering the public router for tiny rider movements.
        val previousFrom = lastRouteFrom
        val previousTo = lastRouteTo
        if (previousFrom != null && previousTo == to && routePoints != null &&
            haversineKm(previousFrom.lat, previousFrom.lng, from.lat, from.lng) < 0.1
        ) {
            return@LaunchedEffect
        }
        val fetched = fetchOsrmRoute(from, to)
        lastRouteFrom = from
        lastRouteTo = to
        if (fetched != null) {
            routePoints = fetched
            routeIsStraightLine = false
        } else {
            routePoints = listOf(GeoPoint(from.lat, from.lng), GeoPoint(to.lat, to.lng))
            routeIsStraightLine = true
        }
    }

    // Refit only when the fixed endpoints change, not on every rider move.
    val fitKey = remember(markers) {
        markers.filter { it.kind != MarkerKind.RIDER }
            .joinToString("|") { "${it.kind}:${it.position.lat},${it.position.lng}" } +
            "#" + markers.size
    }
    var lastFitKey by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.matchParentSize(),
            update = { map ->
                // Dark theme: invert tiles so the map matches the app.
                map.overlayManager.tilesOverlay.setColorFilter(
                    if (tokens.isDark) TilesOverlay.INVERT_COLORS else null
                )
                map.overlays.clear()

                val points = routePoints
                if (points != null && points.size >= 2) {
                    val line = Polyline(map).apply {
                        setPoints(points)
                        outlinePaint.color =
                            android.graphics.Color.rgb(0xA6, 0x2B, 0x3F)
                        outlinePaint.strokeWidth = 11f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        if (routeIsStraightLine) {
                            outlinePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
                        }
                    }
                    map.overlays.add(line)
                }

                markers.forEach { marker ->
                    val overlay = Marker(map).apply {
                        position = GeoPoint(marker.position.lat, marker.position.lng)
                        title = marker.title
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = BitmapDrawable(
                            context.resources, pinBitmap(marker.kind)
                        )
                        setInfoWindow(null)
                    }
                    map.overlays.add(overlay)
                }

                if (markers.isNotEmpty() && fitKey != lastFitKey) {
                    lastFitKey = fitKey
                    if (markers.size == 1) {
                        val only = markers.first().position
                        map.controller.setCenter(GeoPoint(only.lat, only.lng))
                        map.controller.setZoom(15.0)
                    } else {
                        val lats = markers.map { it.position.lat }
                        val lngs = markers.map { it.position.lng }
                        val box = BoundingBox(
                            lats.max(), lngs.max(), lats.min(), lngs.min()
                        )
                        map.post {
                            try {
                                map.zoomToBoundingBox(box, false, 90)
                            } catch (_: Exception) {
                                // Map not laid out yet; next update refits.
                                lastFitKey = null
                            }
                        }
                    }
                }
                map.invalidate()
            }
        )

        if (routeIsStraightLine && routePoints != null) {
            Text(
                "Straight-line estimate — route service unreachable",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(ZaikaRadius.pill))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        Text(
            "© OpenStreetMap contributors",
            color = Color.Black.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}
