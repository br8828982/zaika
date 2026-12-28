package com.zaika.app.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-JVM order/geo/time logic (unit-tested). No Android dependencies.
 */

object OrderStatus {
    const val PLACED = "PLACED"
    const val RESTAURANT_ACCEPTED = "RESTAURANT_ACCEPTED"
    const val PREPARING = "PREPARING"
    const val READY_FOR_PICKUP = "READY_FOR_PICKUP"
    const val RIDER_ASSIGNED = "RIDER_ASSIGNED"
    const val PICKED_UP = "PICKED_UP"
    const val ON_THE_WAY = "ON_THE_WAY"
    const val NEARBY = "NEARBY"
    const val DELIVERED = "DELIVERED"
    const val COMPLETED = "COMPLETED"
    const val RESTAURANT_REJECTED = "RESTAURANT_REJECTED"
    const val CANCELLED_BY_CUSTOMER = "CANCELLED_BY_CUSTOMER"

    /** Tracking timeline steps, in order. */
    val timelineLabels: List<String> = listOf(
        "Order placed",
        "Restaurant accepted",
        "Preparing",
        "Ready for pickup",
        "Rider assigned",
        "Picked up",
        "On the way",
        "Delivered"
    )

    private val stepByStatus: Map<String, Int> = mapOf(
        PLACED to 0,
        RESTAURANT_ACCEPTED to 1,
        PREPARING to 2,
        READY_FOR_PICKUP to 3,
        RIDER_ASSIGNED to 4,
        PICKED_UP to 5,
        ON_THE_WAY to 6,
        NEARBY to 6,
        DELIVERED to 7,
        COMPLETED to 7
    )

    /** Timeline step index for a status, or -1 when cancelled/rejected/unknown. */
    fun timelineStep(status: String): Int = stepByStatus[status.uppercase()] ?: -1

    fun isDelivered(status: String): Boolean =
        status.uppercase() == DELIVERED || status.uppercase() == COMPLETED

    fun isCancelledOrRejected(status: String): Boolean {
        val s = status.uppercase()
        return s.contains("CANCEL") || s.contains("REJECT") || s.contains("FAILED")
    }

    fun isActive(status: String): Boolean =
        !isDelivered(status) && !isCancelledOrRejected(status)

    /** Customer may cancel only before preparation starts. */
    fun canCancel(status: String): Boolean =
        status.uppercase() == PLACED || status.uppercase() == RESTAURANT_ACCEPTED

    /** True once the rider has the food (route switches to rider -> customer). */
    fun isPickedUpOrLater(status: String): Boolean =
        timelineStep(status) >= 5 && !isDelivered(status)

    fun label(status: String): String = when (status.uppercase()) {
        PLACED -> "Placed"
        RESTAURANT_ACCEPTED -> "Accepted"
        PREPARING -> "Preparing"
        READY_FOR_PICKUP -> "Ready for pickup"
        RIDER_ASSIGNED -> "Rider assigned"
        PICKED_UP -> "Picked up"
        ON_THE_WAY -> "On the way"
        NEARBY -> "Rider nearby"
        DELIVERED -> "Delivered"
        COMPLETED -> "Completed"
        RESTAURANT_REJECTED -> "Rejected by restaurant"
        CANCELLED_BY_CUSTOMER -> "Cancelled"
        else -> status.lowercase().replace('_', ' ')
            .replaceFirstChar { it.uppercase() }
    }

    /** Honest one-line state for the tracking screen. */
    fun waitingMessage(status: String, hasRider: Boolean, hasRiderLocation: Boolean): String =
        when (status.uppercase()) {
            PLACED -> "Waiting for the restaurant to accept your order"
            RESTAURANT_ACCEPTED -> "Restaurant accepted — kitchen will start soon"
            PREPARING -> "Your food is being prepared"
            READY_FOR_PICKUP ->
                if (hasRider) "Food is ready — rider is heading to pick it up"
                else "Food is ready — rider not assigned yet"
            RIDER_ASSIGNED ->
                if (hasRiderLocation) "Rider assigned and heading to the restaurant"
                else "Rider assigned — waiting for rider location…"
            PICKED_UP, ON_THE_WAY ->
                if (hasRiderLocation) "Rider picked up your order and is on the way"
                else "Picked up — waiting for rider location…"
            NEARBY -> "Rider is nearby — keep your phone handy"
            DELIVERED, COMPLETED -> "Delivered. Enjoy your meal!"
            RESTAURANT_REJECTED -> "The restaurant could not accept this order"
            CANCELLED_BY_CUSTOMER -> "This order was cancelled"
            else -> label(status)
        }

    /** Event statuses that timestamp a given timeline step. */
    fun eventStatusesForStep(step: Int): List<String> = when (step) {
        0 -> listOf(PLACED)
        1 -> listOf(RESTAURANT_ACCEPTED)
        2 -> listOf(PREPARING)
        3 -> listOf(READY_FOR_PICKUP)
        4 -> listOf(RIDER_ASSIGNED)
        5 -> listOf(PICKED_UP)
        6 -> listOf(ON_THE_WAY, NEARBY)
        7 -> listOf(DELIVERED, COMPLETED)
        else -> emptyList()
    }
}

/** Great-circle distance in kilometres. */
fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    return earthRadiusKm * 2 * atan2(sqrt(a), sqrt(1 - a))
}

fun formatDistanceKm(km: Double): String =
    if (km < 1.0) "${(km * 1000).roundToInt()} m away"
    else String.format("%.1f km away", km)

/** Parse an ISO-8601 timestamp to epoch millis; null when unparseable. */
fun parseIsoToEpochMillis(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return try {
        Instant.parse(iso).toEpochMilli()
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(iso).toInstant().toEpochMilli()
        } catch (_: Exception) {
            try {
                LocalDateTime.parse(iso)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }
}

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a")

/** "7:42 PM" for today, "28 Dec, 7:42 PM" otherwise. Empty when unparseable. */
fun formatOrderTime(iso: String?, nowMillis: Long = System.currentTimeMillis()): String {
    val millis = parseIsoToEpochMillis(iso) ?: return ""
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(millis).atZone(zone)
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    return if (dateTime.toLocalDate() == today) {
        dateTime.format(timeFormatter)
    } else {
        dateTime.format(dateTimeFormatter)
    }
}

/** "just now", "3 min ago", "2 hr ago", "5 days ago". Empty when unparseable. */
fun timeAgo(iso: String?, nowMillis: Long = System.currentTimeMillis()): String {
    val millis = parseIsoToEpochMillis(iso) ?: return ""
    val diffSeconds = (nowMillis - millis) / 1000
    return when {
        diffSeconds < 45 -> "just now"
        diffSeconds < 3600 -> "${(diffSeconds / 60).coerceAtLeast(1)} min ago"
        diffSeconds < 86400 -> "${diffSeconds / 3600} hr ago"
        else -> "${diffSeconds / 86400} day${if (diffSeconds / 86400 == 1L) "" else "s"} ago"
    }
}
