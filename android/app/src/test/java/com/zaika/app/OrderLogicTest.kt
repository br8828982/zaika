package com.zaika.app

import com.zaika.app.data.OrderStatus
import com.zaika.app.data.formatDistanceKm
import com.zaika.app.data.haversineKm
import com.zaika.app.data.parseIsoToEpochMillis
import com.zaika.app.data.timeAgo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderLogicTest {

    @Test
    fun timelineSteps() {
        assertEquals(0, OrderStatus.timelineStep("PLACED"))
        assertEquals(1, OrderStatus.timelineStep("RESTAURANT_ACCEPTED"))
        assertEquals(2, OrderStatus.timelineStep("PREPARING"))
        assertEquals(3, OrderStatus.timelineStep("READY_FOR_PICKUP"))
        assertEquals(4, OrderStatus.timelineStep("RIDER_ASSIGNED"))
        assertEquals(5, OrderStatus.timelineStep("PICKED_UP"))
        assertEquals(6, OrderStatus.timelineStep("ON_THE_WAY"))
        assertEquals(6, OrderStatus.timelineStep("NEARBY"))
        assertEquals(7, OrderStatus.timelineStep("DELIVERED"))
        assertEquals(7, OrderStatus.timelineStep("COMPLETED"))
        assertEquals(-1, OrderStatus.timelineStep("CANCELLED_BY_CUSTOMER"))
        assertEquals(-1, OrderStatus.timelineStep("RESTAURANT_REJECTED"))
        assertEquals(-1, OrderStatus.timelineStep("SOMETHING_NEW"))
        assertEquals(8, OrderStatus.timelineLabels.size)
    }

    @Test
    fun statusClassification() {
        assertTrue(OrderStatus.isActive("PLACED"))
        assertTrue(OrderStatus.isActive("ON_THE_WAY"))
        assertFalse(OrderStatus.isActive("DELIVERED"))
        assertFalse(OrderStatus.isActive("CANCELLED_BY_CUSTOMER"))
        assertTrue(OrderStatus.isDelivered("COMPLETED"))
        assertTrue(OrderStatus.isCancelledOrRejected("RESTAURANT_REJECTED"))
        assertTrue(OrderStatus.canCancel("PLACED"))
        assertTrue(OrderStatus.canCancel("RESTAURANT_ACCEPTED"))
        assertFalse(OrderStatus.canCancel("PREPARING"))
        assertFalse(OrderStatus.canCancel("DELIVERED"))
        assertFalse(OrderStatus.isPickedUpOrLater("RIDER_ASSIGNED"))
        assertTrue(OrderStatus.isPickedUpOrLater("PICKED_UP"))
        assertTrue(OrderStatus.isPickedUpOrLater("NEARBY"))
        assertFalse(OrderStatus.isPickedUpOrLater("DELIVERED"))
    }

    @Test
    fun statusLabelsAndMessages() {
        assertEquals("On the way", OrderStatus.label("ON_THE_WAY"))
        assertEquals("Rejected by restaurant", OrderStatus.label("RESTAURANT_REJECTED"))
        assertEquals(
            "Waiting for the restaurant to accept your order",
            OrderStatus.waitingMessage("PLACED", hasRider = false, hasRiderLocation = false)
        )
        assertEquals(
            "Rider assigned — waiting for rider location…",
            OrderStatus.waitingMessage("RIDER_ASSIGNED", hasRider = true, hasRiderLocation = false)
        )
    }

    @Test
    fun haversineKnownDistances() {
        // Same point.
        assertEquals(0.0, haversineKm(22.5726, 88.3639, 22.5726, 88.3639), 0.001)
        // Kolkata -> Delhi is roughly 1,307 km great-circle.
        val kolkataDelhi = haversineKm(22.5726, 88.3639, 28.6139, 77.2090)
        assertTrue(kolkataDelhi in 1280.0..1340.0)
        // ~1 degree of latitude is ~111 km.
        val oneDegree = haversineKm(22.0, 88.0, 23.0, 88.0)
        assertTrue(oneDegree in 110.0..112.0)
        assertEquals("500 m away", formatDistanceKm(0.5))
        assertEquals("2.5 km away", formatDistanceKm(2.5))
    }

    @Test
    fun isoParsingAndTimeAgo() {
        val now = parseIsoToEpochMillis("2026-12-28T10:00:00Z")!!
        assertEquals("just now", timeAgo("2026-12-28T09:59:40Z", now))
        assertEquals("5 min ago", timeAgo("2026-12-28T09:55:00Z", now))
        assertEquals("2 hr ago", timeAgo("2026-12-28T08:00:00Z", now))
        assertEquals("1 day ago", timeAgo("2026-12-27T10:00:00Z", now))
        assertEquals("3 days ago", timeAgo("2026-12-25T10:00:00Z", now))
        assertEquals("", timeAgo("not-a-date", now))
        assertEquals("", timeAgo(null, now))
        assertNull(parseIsoToEpochMillis(""))
        // Offset form parses too.
        assertEquals(now, parseIsoToEpochMillis("2026-12-28T15:30:00+05:30"))
    }
}
