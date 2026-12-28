package com.zaika.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zaika.app.data.AddressBody
import com.zaika.app.data.AddressDto
import com.zaika.app.data.CheckoutAddressBody
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaSpacing

/**
 * Editable address form state, shared by checkout and the addresses
 * screen. Coordinates come only from a real GPS fix (optional).
 */
class AddressFormState(existing: AddressDto? = null) {
    var label by mutableStateOf(existing?.label ?: "Home")
    var receiverName by mutableStateOf(existing?.receiverName ?: "")
    var receiverMobile by mutableStateOf(
        existing?.receiverMobile?.filter { it.isDigit() }?.takeLast(10) ?: ""
    )
    var flat by mutableStateOf(existing?.flat ?: "")
    var building by mutableStateOf(existing?.building ?: "")
    var landmark by mutableStateOf(existing?.landmark ?: "")
    var area by mutableStateOf(existing?.area ?: "")
    var city by mutableStateOf(existing?.city ?: "")
    var state by mutableStateOf(existing?.state ?: "")
    var pinCode by mutableStateOf(existing?.pinCode ?: "")
    var instructions by mutableStateOf(existing?.instructions ?: "")
    var isDefault by mutableStateOf(existing?.isDefault ?: false)
    var latitude by mutableStateOf(existing?.latitude)
    var longitude by mutableStateOf(existing?.longitude)

    val isValid: Boolean
        get() = label.isNotBlank() &&
            receiverName.isNotBlank() &&
            receiverMobile.length == 10 &&
            flat.isNotBlank() &&
            area.isNotBlank() &&
            city.isNotBlank() &&
            state.isNotBlank() &&
            pinCode.length == 6

    fun validationMessage(): String? = when {
        receiverName.isBlank() -> "Enter the receiver's name"
        receiverMobile.length != 10 -> "Enter a valid 10-digit mobile number"
        flat.isBlank() -> "Enter flat / house number"
        area.isBlank() -> "Enter your area"
        city.isBlank() -> "Enter your city"
        state.isBlank() -> "Enter your state"
        pinCode.length != 6 -> "Enter a valid 6-digit PIN code"
        else -> null
    }

    private fun fullMobile(): String = "+91$receiverMobile"

    fun toBody(): AddressBody = AddressBody(
        label = label.trim(),
        receiverName = receiverName.trim(),
        receiverMobile = fullMobile(),
        flat = flat.trim(),
        building = building.trim().ifBlank { null },
        landmark = landmark.trim().ifBlank { null },
        area = area.trim(),
        city = city.trim(),
        state = state.trim(),
        pinCode = pinCode.trim(),
        latitude = latitude,
        longitude = longitude,
        instructions = instructions.trim().ifBlank { null },
        isDefault = isDefault
    )

    fun toCheckoutBody(save: Boolean): CheckoutAddressBody = CheckoutAddressBody(
        label = label.trim(),
        receiverName = receiverName.trim(),
        receiverMobile = fullMobile(),
        flat = flat.trim(),
        building = building.trim().ifBlank { null },
        landmark = landmark.trim().ifBlank { null },
        area = area.trim(),
        city = city.trim(),
        state = state.trim(),
        pinCode = pinCode.trim(),
        latitude = latitude,
        longitude = longitude,
        instructions = instructions.trim().ifBlank { null },
        isDefault = isDefault,
        save = save
    )
}

@Composable
fun rememberAddressForm(existing: AddressDto? = null): AddressFormState =
    remember(existing?.id) { AddressFormState(existing) }

@Composable
fun AddressFormFields(
    form: AddressFormState,
    showDefaultToggle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    var gpsRequested by remember { mutableStateOf(false) }
    val location = rememberDeviceLocation(active = gpsRequested)

    LaunchedEffect(location.fix) {
        val fix = location.fix
        if (gpsRequested && fix != null) {
            form.latitude = fix.lat
            form.longitude = fix.lng
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Home", "Work", "Other").forEach { option ->
                ZaikaChip(
                    label = option,
                    selected = form.label == option
                ) { form.label = option }
            }
        }
        Spacer(Modifier.height(ZaikaSpacing.md))
        ZaikaTextField("Receiver name", form.receiverName, { form.receiverName = it })
        Spacer(Modifier.height(10.dp))
        ZaikaTextField(
            "Receiver mobile (10 digits)", form.receiverMobile,
            { form.receiverMobile = it.filter { c -> c.isDigit() }.take(10) },
            keyboardType = KeyboardType.Phone
        )
        Spacer(Modifier.height(10.dp))
        ZaikaTextField("Flat / house no.", form.flat, { form.flat = it })
        Spacer(Modifier.height(10.dp))
        ZaikaTextField("Building (optional)", form.building, { form.building = it })
        Spacer(Modifier.height(10.dp))
        ZaikaTextField("Landmark (optional)", form.landmark, { form.landmark = it })
        Spacer(Modifier.height(10.dp))
        ZaikaTextField("Area", form.area, { form.area = it })
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ZaikaTextField(
                "City", form.city, { form.city = it },
                modifier = Modifier.weight(1f)
            )
            ZaikaTextField(
                "State", form.state, { form.state = it },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        ZaikaTextField(
            "PIN code", form.pinCode,
            { form.pinCode = it.filter { c -> c.isDigit() }.take(6) },
            keyboardType = KeyboardType.Number
        )
        Spacer(Modifier.height(10.dp))
        ZaikaTextField(
            "Delivery instructions (optional)", form.instructions,
            { form.instructions = it },
            singleLine = false
        )
        Spacer(Modifier.height(ZaikaSpacing.md))

        OutlinedButton(
            onClick = {
                gpsRequested = true
                if (!location.permissionGranted) location.requestPermission()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Filled.MyLocation, contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Use current location (GPS)")
        }
        val lat = form.latitude
        val lng = form.longitude
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                lat != null && lng != null ->
                    "GPS coordinates attached: ${String.format("%.5f", lat)}, " +
                        String.format("%.5f", lng)
                gpsRequested -> location.statusText
                else -> "Optional — helps the rider find you on the map."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (lat != null) tokens.accent else tokens.textSecondary
        )

        if (showDefaultToggle) {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Checkbox(
                    checked = form.isDefault,
                    onCheckedChange = { form.isDefault = it },
                    colors = CheckboxDefaults.colors(checkedColor = tokens.primary)
                )
                Text(
                    "Set as default address",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary
                )
            }
        }
    }
}
