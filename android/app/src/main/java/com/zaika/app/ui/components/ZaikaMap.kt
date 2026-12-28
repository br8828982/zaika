package com.zaika.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import org.maplibre.android.geometry.LatLng as MLatLng

/**
 * Modern premium vector map (MapLibre + OpenFreeMap styles, no API key)
 * with a real OSRM driving route. If the public OSRM router cannot be
 * reached, a dashed straight line is drawn and labelled as a
 * straight-line estimate — never a fake route. The rider marker is a
 * bike badge rotated by the bearing between consecutive real GPS
 * positions; when stationary the last bearing is kept. No simulated
 * movement anywhere.
 */

enum class MarkerKind { RESTAURANT, CUSTOMER, RIDER }

data class MapMarker(
    val position: LatLng,
    val title: String,
    val kind: MarkerKind
)

internal const val MAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
internal const val MAP_STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"

private const val ROUTE_SOURCE = "zaika-route"
private const val ROUTE_CASING_LAYER = "zaika-route-casing"
private const val ROUTE_LAYER = "zaika-route-line"
private const val MARKER_SOURCE = "zaika-markers"
private const val MARKER_LAYER = "zaika-marker-symbols"
private const val ICON_RESTAURANT = "zaika-icon-restaurant"
private const val ICON_CUSTOMER = "zaika-icon-customer"
private const val ICON_RIDER = "zaika-icon-rider"

private val osrmClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(8, TimeUnit.SECONDS)
    .build()

private val osrmJson = Json { ignoreUnknownKeys = true }

/** Fetch a real driving route polyline from the public OSRM router. */
private suspend fun fetchOsrmRoute(from: LatLng, to: LatLng): List<LatLng>? =
    withContext(Dispatchers.IO) {
        try {
            val url = "https://router.project-osrm.org/route/v1/driving/" +
                "${from.lng},${from.lat};${to.lng},${to.lat}" +
                "?overview=full&geometries=geojson"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Zaika/0.3.1 (Android)")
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
                        if (lat == null || lng == null) null else LatLng(lat, lng)
                    }
                }
                points.ifEmpty { null }
            }
        } catch (_: Exception) {
            null
        }
    }

/** Initial bearing in degrees (0 = north, clockwise) from a to b. */
internal fun bearingDegrees(from: LatLng, to: LatLng): Double {
    val lat1 = Math.toRadians(from.lat)
    val lat2 = Math.toRadians(to.lat)
    val dLng = Math.toRadians(to.lng - from.lng)
    val y = sin(dLng) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

/**
 * Canvas-drawn marker badges (original artwork, no drawable assets):
 * white circle, brand-coloured ring, simple glyph. The rider badge has
 * a direction arrow at the top and is rotated by GPS bearing.
 */
private fun markerBitmap(kind: MarkerKind): Bitmap {
    val size = 144
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val ringColor = when (kind) {
        MarkerKind.RESTAURANT -> android.graphics.Color.rgb(0x7F, 0x1D, 0x2D)
        MarkerKind.CUSTOMER -> android.graphics.Color.rgb(0xB4, 0x53, 0x09)
        MarkerKind.RIDER -> android.graphics.Color.rgb(0x1E, 0x8E, 0x3E)
    }
    // Soft shadow + white badge + ring.
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(70, 0, 0, 0)
    }
    canvas.drawCircle(cx, cy + 4f, size * 0.34f, shadow)
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, size * 0.34f, white)
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ringColor
        style = Paint.Style.STROKE
        strokeWidth = size * 0.055f
    }
    canvas.drawCircle(cx, cy, size * 0.315f, ring)

    val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ringColor
        style = Paint.Style.STROKE
        strokeWidth = size * 0.045f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ringColor }
    when (kind) {
        MarkerKind.RIDER -> {
            // Direction arrow above the badge (points north at bearing 0).
            val arrow = Path().apply {
                moveTo(cx, size * 0.02f)
                lineTo(cx - size * 0.09f, size * 0.17f)
                lineTo(cx + size * 0.09f, size * 0.17f)
                close()
            }
            canvas.drawPath(arrow, fill)
            // Bike: two wheels, frame, handlebar, seat.
            val wheelR = size * 0.085f
            val rearX = cx - size * 0.16f
            val frontX = cx + size * 0.16f
            val wheelY = cy + size * 0.14f
            canvas.drawCircle(rearX, wheelY, wheelR, glyph)
            canvas.drawCircle(frontX, wheelY, wheelR, glyph)
            val frame = Path().apply {
                moveTo(rearX, wheelY)
                lineTo(cx - size * 0.04f, cy - size * 0.06f) // seat tube
                lineTo(cx + size * 0.10f, cy - size * 0.04f) // top tube
                lineTo(frontX, wheelY) // fork
                moveTo(cx + size * 0.10f, cy - size * 0.04f)
                lineTo(cx - size * 0.02f, wheelY) // down tube
                lineTo(rearX, wheelY)
            }
            canvas.drawPath(frame, glyph)
            // Seat + handlebar ticks.
            canvas.drawLine(
                cx - size * 0.10f, cy - size * 0.10f,
                cx + size * 0.01f, cy - size * 0.10f, glyph
            )
            canvas.drawLine(
                cx + size * 0.10f, cy - size * 0.04f,
                cx + size * 0.14f, cy - size * 0.13f, glyph
            )
        }
        MarkerKind.RESTAURANT -> {
            // Fork + knife.
            val forkX = cx - size * 0.09f
            canvas.drawLine(forkX, cy - size * 0.18f, forkX, cy + size * 0.18f, glyph)
            canvas.drawLine(
                forkX - size * 0.05f, cy - size * 0.18f,
                forkX - size * 0.05f, cy - size * 0.06f, glyph
            )
            canvas.drawLine(
                forkX + size * 0.05f, cy - size * 0.18f,
                forkX + size * 0.05f, cy - size * 0.06f, glyph
            )
            canvas.drawLine(
                forkX - size * 0.05f, cy - size * 0.06f,
                forkX + size * 0.05f, cy - size * 0.06f, glyph
            )
            val knifeX = cx + size * 0.10f
            val knife = Path().apply {
                moveTo(knifeX, cy - size * 0.18f)
                quadTo(
                    knifeX + size * 0.09f, cy - size * 0.02f,
                    knifeX, cy + size * 0.04f
                )
                lineTo(knifeX, cy + size * 0.18f)
            }
            canvas.drawPath(knife, glyph)
        }
        MarkerKind.CUSTOMER -> {
            // House: roof + walls + door.
            val roof = Path().apply {
                moveTo(cx - size * 0.19f, cy - size * 0.02f)
                lineTo(cx, cy - size * 0.20f)
                lineTo(cx + size * 0.19f, cy - size * 0.02f)
            }
            canvas.drawPath(roof, glyph)
            canvas.drawRect(
                cx - size * 0.13f, cy - size * 0.02f,
                cx + size * 0.13f, cy + size * 0.17f, glyph
            )
            canvas.drawRect(
                cx - size * 0.045f, cy + size * 0.05f,
                cx + size * 0.045f, cy + size * 0.17f, fill
            )
        }
    }
    return bitmap
}

/** Mutable holder bridging Compose state into MapLibre callbacks. */
internal class ZaikaMapHolder {
    var map: MapLibreMap? = null
    var style: Style? = null
    var routeSource: GeoJsonSource? = null
    var markerSource: GeoJsonSource? = null
    var onUserDrag: (() -> Unit)? = null
    var onCameraIdle: ((LatLng) -> Unit)? = null

    fun installStyle(style: Style, routeDashed: Boolean) {
        this.style = style
        if (style.getSource(ROUTE_SOURCE) != null) {
            // Same style re-used (e.g. dashed toggle): just update dash.
            (style.getLayer(ROUTE_LAYER) as? LineLayer)?.setProperties(
                PropertyFactory.lineDasharray(
                    if (routeDashed) arrayOf(1.6f, 1.4f) else arrayOf(10f, 0.01f)
                )
            )
            routeSource = style.getSourceAs(ROUTE_SOURCE)
            markerSource = style.getSourceAs(MARKER_SOURCE)
            return
        }
        style.addImage(ICON_RESTAURANT, markerBitmap(MarkerKind.RESTAURANT))
        style.addImage(ICON_CUSTOMER, markerBitmap(MarkerKind.CUSTOMER))
        style.addImage(ICON_RIDER, markerBitmap(MarkerKind.RIDER))

        val route = GeoJsonSource(ROUTE_SOURCE)
        style.addSource(route)
        routeSource = route
        // Casing under the route for a premium, readable line.
        style.addLayer(
            LineLayer(ROUTE_CASING_LAYER, ROUTE_SOURCE).withProperties(
                PropertyFactory.lineColor("#FFFFFF"),
                PropertyFactory.lineWidth(9f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineOpacity(0.85f)
            )
        )
        val routeLayer = LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor("#A62B3F"),
            PropertyFactory.lineWidth(5.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
        if (routeDashed) {
            routeLayer.setProperties(
                PropertyFactory.lineDasharray(arrayOf(1.6f, 1.4f))
            )
        }
        style.addLayer(routeLayer)

        val markers = GeoJsonSource(MARKER_SOURCE)
        style.addSource(markers)
        markerSource = markers
        style.addLayer(
            SymbolLayer(MARKER_LAYER, MARKER_SOURCE).withProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconSize(0.62f),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconRotate(Expression.get("bearing")),
                PropertyFactory.iconRotationAlignment(
                    Property.ICON_ROTATION_ALIGNMENT_MAP
                )
            )
        )
    }

    fun setRoute(points: List<LatLng>?) {
        val source = routeSource ?: return
        if (points == null || points.size < 2) {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            return
        }
        val line = LineString.fromLngLats(
            points.map { Point.fromLngLat(it.lng, it.lat) }
        )
        source.setGeoJson(Feature.fromGeometry(line))
    }

    fun setMarkers(markers: List<MapMarker>, riderBearing: Float) {
        val source = markerSource ?: return
        val features = markers.map { marker ->
            val feature = Feature.fromGeometry(
                Point.fromLngLat(marker.position.lng, marker.position.lat)
            )
            feature.addStringProperty(
                "icon",
                when (marker.kind) {
                    MarkerKind.RESTAURANT -> ICON_RESTAURANT
                    MarkerKind.CUSTOMER -> ICON_CUSTOMER
                    MarkerKind.RIDER -> ICON_RIDER
                }
            )
            feature.addNumberProperty(
                "bearing",
                if (marker.kind == MarkerKind.RIDER) riderBearing else 0f
            )
            feature
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }
}

/** Create a MapView with full lifecycle forwarding. Shared by surfaces. */
@Composable
internal fun rememberZaikaMapView(
    dark: Boolean,
    holder: ZaikaMapHolder,
    initialTarget: LatLng?,
    initialZoom: Double,
    onStyleReady: () -> Unit
): MapView {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val styleUrl = if (dark) MAP_STYLE_DARK else MAP_STYLE_LIGHT

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply {
            onCreate(null)
            getMapAsync { map ->
                holder.map = map
                map.uiSettings.isCompassEnabled = false
                map.uiSettings.isAttributionEnabled = false
                map.uiSettings.isLogoEnabled = false
                map.uiSettings.isRotateGesturesEnabled = false
                map.uiSettings.isTiltGesturesEnabled = false
                map.setMinZoomPreference(4.0)
                map.setMaxZoomPreference(19.0)
                if (initialTarget != null) {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(MLatLng(initialTarget.lat, initialTarget.lng))
                        .zoom(initialZoom)
                        .build()
                }
                map.addOnCameraMoveStartedListener { reason ->
                    if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                        holder.onUserDrag?.invoke()
                    }
                }
                map.addOnCameraIdleListener {
                    val target = map.cameraPosition.target
                    if (target != null) {
                        holder.onCameraIdle?.invoke(
                            LatLng(target.latitude, target.longitude)
                        )
                    }
                }
            }
        }
    }

    // (Re)load style when theme changes; layers are reinstalled by caller
    // data effects keyed on the style-ready signal.
    LaunchedEffect(styleUrl) {
        fun load() {
            val map = holder.map
            if (map == null) return
            map.setStyle(styleUrl) { style ->
                holder.style = style
                onStyleReady()
            }
        }
        if (holder.map != null) {
            load()
        } else {
            mapView.getMapAsync { load() }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // Compose may attach after the owner already resumed.
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}

@Composable
fun ZaikaMap(
    markers: List<MapMarker>,
    routeFrom: LatLng?,
    routeTo: LatLng?,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    val holder = remember { ZaikaMapHolder() }
    var styleGeneration by remember { mutableStateOf(0) }
    var followRider by remember { mutableStateOf(true) }
    holder.onUserDrag = { followRider = false }

    val riderPos = markers.firstOrNull { it.kind == MarkerKind.RIDER }?.position

    // Bearing from consecutive real rider positions; keep last when still.
    var riderBearing by remember { mutableStateOf(0f) }
    var lastRiderPos by remember { mutableStateOf<LatLng?>(null) }
    LaunchedEffect(riderPos) {
        val current = riderPos ?: return@LaunchedEffect
        val previous = lastRiderPos
        if (previous != null &&
            haversineKm(previous.lat, previous.lng, current.lat, current.lng) > 0.008
        ) {
            riderBearing = bearingDegrees(previous, current).toFloat()
        }
        lastRiderPos = current
    }

    // Route state: real OSRM polyline, or dashed straight-line fallback.
    var routePoints by remember { mutableStateOf<List<LatLng>?>(null) }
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
            routePoints = listOf(from, to)
            routeIsStraightLine = true
        }
    }

    val firstTarget = markers.firstOrNull()?.position
    val mapView = rememberZaikaMapView(
        dark = tokens.isDark,
        holder = holder,
        initialTarget = firstTarget,
        initialZoom = 14.0,
        onStyleReady = { styleGeneration++ }
    )

    // Install layers + data whenever style (re)loads or data changes.
    LaunchedEffect(styleGeneration, routeIsStraightLine) {
        val style = holder.style ?: return@LaunchedEffect
        if (styleGeneration == 0) return@LaunchedEffect
        holder.installStyle(style, routeIsStraightLine)
        holder.setRoute(routePoints)
        holder.setMarkers(markers, riderBearing)
    }
    LaunchedEffect(routePoints, styleGeneration) {
        if (styleGeneration > 0) holder.setRoute(routePoints)
    }
    LaunchedEffect(markers, riderBearing, styleGeneration) {
        if (styleGeneration > 0) holder.setMarkers(markers, riderBearing)
    }

    // Fit fixed endpoints once per endpoint change (not every rider move).
    val fitKey = remember(markers) {
        markers.filter { it.kind != MarkerKind.RIDER }
            .joinToString("|") { "${it.kind}:${it.position.lat},${it.position.lng}" } +
            "#" + markers.size
    }
    var lastFitKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(fitKey, styleGeneration) {
        val map = holder.map ?: return@LaunchedEffect
        if (styleGeneration == 0 || markers.isEmpty() || fitKey == lastFitKey) {
            return@LaunchedEffect
        }
        lastFitKey = fitKey
        if (markers.size == 1) {
            val only = markers.first().position
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    MLatLng(only.lat, only.lng), 15.0
                ),
                700
            )
        } else {
            val builder = LatLngBounds.Builder()
            markers.forEach {
                builder.include(MLatLng(it.position.lat, it.position.lng))
            }
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(builder.build(), 110),
                700
            )
        }
    }

    // Auto-follow the rider until the user drags the map. Throttled to
    // real movement so interpolation frames do not restart the camera.
    var lastFollowPos by remember { mutableStateOf<LatLng?>(null) }
    LaunchedEffect(riderPos, followRider, styleGeneration) {
        val map = holder.map ?: return@LaunchedEffect
        val pos = riderPos ?: return@LaunchedEffect
        if (!followRider || styleGeneration == 0) return@LaunchedEffect
        // Only follow once the rider is actually moving/assigned and the
        // initial fit has happened, so the overview is seen first.
        if (lastFitKey == null) return@LaunchedEffect
        val lastFollow = lastFollowPos
        if (lastFollow != null &&
            haversineKm(lastFollow.lat, lastFollow.lng, pos.lat, pos.lng) < 0.03
        ) {
            return@LaunchedEffect
        }
        lastFollowPos = pos
        val zoom = maxOf(map.cameraPosition.zoom, 15.0)
        map.easeCamera(
            CameraUpdateFactory.newLatLngZoom(MLatLng(pos.lat, pos.lng), zoom),
            650
        )
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.matchParentSize()
        )

        if (routeIsStraightLine && routePoints != null) {
            Text(
                "Straight-line estimate — route service unreachable",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(
                        Color.Black.copy(alpha = 0.65f),
                        RoundedCornerShape(ZaikaRadius.pill)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        if (riderPos != null && !followRider) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 34.dp)
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(tokens.surface)
                    .clickable { followRider = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MyLocation,
                    contentDescription = "Follow rider",
                    tint = tokens.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Text(
            "© OpenFreeMap © OpenStreetMap contributors",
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
