package com.zaika.app

import com.zaika.app.data.AddressDto
import com.zaika.app.data.addressLabelDisplay
import com.zaika.app.data.toBody
import org.junit.Assert.assertEquals
import org.junit.Test

class AddressLabelTest {

    @Test
    fun displayIsTitleCase() {
        assertEquals("Home", addressLabelDisplay("HOME"))
        assertEquals("Work", addressLabelDisplay("WORK"))
        assertEquals("Other", addressLabelDisplay("OTHER"))
        assertEquals("Home", addressLabelDisplay("Home"))
    }

    @Test
    fun bodyLabelIsUppercaseEnum() {
        // Regression: app once sent "Home", backend expects "HOME".
        assertEquals("HOME", AddressDto(id = "1", label = "Home").toBody().label)
        assertEquals("WORK", AddressDto(id = "1", label = "work").toBody().label)
        assertEquals("HOME", AddressDto(id = "1").toBody().label)
    }
}
