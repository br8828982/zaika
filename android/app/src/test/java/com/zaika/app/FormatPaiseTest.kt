package com.zaika.app

import com.zaika.app.data.ApiFactory
import com.zaika.app.data.formatPaise
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatPaiseTest {
    @Test
    fun wholeRupees() {
        assertEquals("₹0", formatPaise(0))
        assertEquals("₹199", formatPaise(19900))
    }

    @Test
    fun withPaise() {
        assertEquals("₹225.54", formatPaise(22554))
        assertEquals("₹10.05", formatPaise(1005))
    }

    @Test
    fun baseUrlNormalisation() {
        assertEquals("http://10.0.2.2:3600/", ApiFactory.normaliseBaseUrl("10.0.2.2:3600"))
        assertEquals("https://example.com/", ApiFactory.normaliseBaseUrl("https://example.com"))
        assertEquals("https://example.com/", ApiFactory.normaliseBaseUrl("https://example.com/"))
    }
}
