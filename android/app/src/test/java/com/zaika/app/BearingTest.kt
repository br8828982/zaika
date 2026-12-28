package com.zaika.app

import com.zaika.app.ui.components.LatLng
import com.zaika.app.ui.components.bearingDegrees
import org.junit.Assert.assertEquals
import org.junit.Test

class BearingTest {
    @Test fun northIsZero() {
        assertEquals(0.0, bearingDegrees(LatLng(22.57, 88.36), LatLng(22.58, 88.36)), 0.5)
    }
    @Test fun eastIsNinety() {
        assertEquals(90.0, bearingDegrees(LatLng(22.57, 88.36), LatLng(22.57, 88.37)), 0.5)
    }
    @Test fun southIs180() {
        assertEquals(180.0, bearingDegrees(LatLng(22.58, 88.36), LatLng(22.57, 88.36)), 0.5)
    }
    @Test fun westIs270() {
        assertEquals(270.0, bearingDegrees(LatLng(22.57, 88.37), LatLng(22.57, 88.36)), 0.5)
    }
}
