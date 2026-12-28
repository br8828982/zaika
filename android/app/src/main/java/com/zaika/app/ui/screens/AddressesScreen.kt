package com.zaika.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaika.app.data.addressLabelDisplay
import com.zaika.app.data.AddressDto
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.AddressFormFields
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.PrimaryButton
import com.zaika.app.ui.components.ScreenHeader
import com.zaika.app.ui.components.ZaikaCard
import com.zaika.app.ui.components.rememberAddressForm
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing

@Composable
fun AddressesScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    var editing by remember { mutableStateOf<AddressDto?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AddressDto?>(null) }

    LaunchedEffect(Unit) { viewModel.loadAddresses() }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Saved addresses",
            subtitle = "Used at checkout",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.addressesLoading && state.addresses.isEmpty() ->
                    item { LoadingState("Loading addresses…") }
                state.addressesError != null && state.addresses.isEmpty() ->
                    item {
                        ErrorState(state.addressesError, onRetry = { viewModel.loadAddresses() })
                    }
                state.addresses.isEmpty() && !adding && editing == null ->
                    item {
                        EmptyState(
                            "No saved addresses",
                            "Add your home or work address for faster checkout."
                        )
                    }
                else -> {
                    state.addresses.forEach { address ->
                        item(key = "saved-" + address.id) {
                            AddressCard(
                                address = address,
                                busy = state.addressBusy,
                                onEdit = {
                                    editing = address
                                    adding = false
                                },
                                onDelete = { deleting = address },
                                onSetDefault = { viewModel.setDefaultAddress(address) }
                            )
                        }
                    }
                }
            }

            if (adding || editing != null) {
                item(key = "address-form") {
                    AddressEditorCard(
                        existing = editing,
                        busy = state.addressBusy,
                        onCancel = {
                            adding = false
                            editing = null
                        },
                        onSave = { body ->
                            viewModel.saveAddress(body, editing?.id) { success ->
                                if (success) {
                                    adding = false
                                    editing = null
                                }
                            }
                        }
                    )
                }
            } else {
                item {
                    Button(
                        onClick = { adding = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add new address", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    deleting?.let { address ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this address?") },
            text = { Text("${addressLabelDisplay(address.label)} — ${address.summaryLine()}") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAddress(address.id)
                        deleting = null
                    },
                    enabled = !state.addressBusy
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Keep") }
            }
        )
    }
}

@Composable
private fun AddressCard(
    address: AddressDto,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    ZaikaCard {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                when (address.label.lowercase()) {
                    "home" -> Icons.Filled.Home
                    "work" -> Icons.Filled.Work
                    else -> Icons.Filled.Place
                },
                contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        addressLabelDisplay(address.label),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (address.isDefault) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(ZaikaRadius.pill))
                                .background(tokens.surfaceVariant)
                                .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.pill))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "Default",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accent
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${address.receiverName} · ${address.receiverMobile}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary
                )
                Text(
                    address.summaryLine(),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                address.instructions?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                if (address.latitude != null && address.longitude != null) {
                    Text(
                        "GPS: ${String.format("%.5f", address.latitude)}, " +
                            String.format("%.5f", address.longitude),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accent
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onEdit, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text("Edit")
            }
            if (!address.isDefault) {
                OutlinedButton(
                    onClick = onSetDefault,
                    enabled = !busy,
                    modifier = Modifier.weight(1.4f)
                ) { Text("Set default") }
            }
            OutlinedButton(onClick = onDelete, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun AddressEditorCard(
    existing: AddressDto?,
    busy: Boolean,
    onCancel: () -> Unit,
    onSave: (com.zaika.app.data.AddressBody) -> Unit
) {
    val tokens = LocalZaikaTokens.current
    val form = rememberAddressForm(existing)
    var error by remember(existing?.id) { mutableStateOf<String?>(null) }

    ZaikaCard {
        Text(
            if (existing == null) "New address" else "Edit address",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary
        )
        Spacer(Modifier.height(ZaikaSpacing.md))
        AddressFormFields(form = form)
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(ZaikaSpacing.md))
        PrimaryButton(
            text = if (existing == null) "Save address" else "Update address",
            loading = busy,
            onClick = {
                val problem = form.validationMessage()
                if (problem != null) {
                    error = problem
                } else {
                    error = null
                    onSave(form.toBody())
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}
