package com.zaika.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zaika.app.data.ApiException
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.SectionTitle
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    state: UiState,
    viewModel: AppViewModel,
    onAddresses: () -> Unit,
    onNotifications: () -> Unit,
    onPartnerMode: () -> Unit,
    onRiderMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    // Keep the notifications badge honest.
    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) viewModel.loadNotifications(silent = true)
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(ZaikaSpacing.md))
            SectionTitle("Profile")
        }
        item {
            if (state.isLoggedIn) {
                AccountCard(state, viewModel)
            } else {
                LoginCard(viewModel)
            }
        }
        if (state.isLoggedIn) {
            item {
                AccountEntriesCard(
                    state = state,
                    onAddresses = onAddresses,
                    onNotifications = onNotifications,
                    onPartnerMode = onPartnerMode,
                    onRiderMode = onRiderMode
                )
            }
        }
        item {
            SettingsCard(state, viewModel)
        }
        item {
            ServerCard(state, viewModel)
        }
        item {
            Text(
                "Zaika 0.3.1 · Ordering, tracking, partner & rider modes\n" +
                    "UPI/Razorpay, SMS OTP and push notifications (FCM) are " +
                    "awaiting credentials — labelled honestly, never faked. " +
                    "Maps are real OpenStreetMap.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                modifier = Modifier.padding(horizontal = ZaikaSpacing.screenPadding)
            )
        }
    }
}

@Composable
private fun AccountCard(state: UiState, viewModel: AppViewModel) {
    val tokens = LocalZaikaTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(tokens.primary),
                contentAlignment = Alignment.Center
            ) {
                val initial = state.userName?.firstOrNull()?.uppercase()
                if (initial != null) {
                    Text(
                        initial, color = tokens.onPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    Icon(
                        Icons.Filled.AccountCircle, contentDescription = null,
                        tint = tokens.onPrimary, modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    state.userName ?: "Zaika customer",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
                Text(
                    listOfNotNull(state.userMobile, state.userRole?.lowercase())
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = { viewModel.logout() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Logout, contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Logout")
        }
    }
}

@Composable
private fun LoginCard(viewModel: AppViewModel) {
    val tokens = LocalZaikaTokens.current
    val scope = rememberCoroutineScope()
    var mobile by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    fun fullMobile(): String {
        val digits = mobile.filter { it.isDigit() }.takeLast(10)
        return "+91$digits"
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Lock, contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Login with OTP",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "SMS provider is awaiting credentials, so the code appears in the " +
                "admin OTP outbox for manual delivery during testing.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
            label = { Text("Mobile number") },
            prefix = { Text("+91 ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(ZaikaRadius.button),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        if (otpSent) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text("6-digit code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(ZaikaRadius.button),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Your name (new users)") },
                singleLine = true,
                shape = RoundedCornerShape(ZaikaRadius.button),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        info?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = tokens.accent, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                if (busy) return@Button
                busy = true
                error = null
                scope.launch {
                    try {
                        if (!otpSent) {
                            if (mobile.length != 10) {
                                error = "Enter a valid 10-digit mobile number."
                            } else {
                                info = viewModel.requestOtp(fullMobile())
                                otpSent = true
                            }
                        } else {
                            if (code.length != 6) {
                                error = "Enter the 6-digit code."
                            } else {
                                viewModel.verifyOtp(fullMobile(), code, name.ifBlank { null })
                            }
                        }
                    } catch (e: ApiException) {
                        error = e.message
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(
                    color = Color.White, modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    if (otpSent) "Verify & login" else "Send OTP",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        if (otpSent) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Use a different number",
                    color = tokens.primary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable {
                        otpSent = false
                        code = ""
                        error = null
                        info = null
                    }
                )
            }
        }
    }
}


/** Single entry point per function: addresses, notifications, role modes. */
@Composable
private fun AccountEntriesCard(
    state: UiState,
    onAddresses: () -> Unit,
    onNotifications: () -> Unit,
    onPartnerMode: () -> Unit,
    onRiderMode: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(vertical = 6.dp)
    ) {
        EntryRow(
            icon = Icons.Filled.Place,
            title = "Saved addresses",
            subtitle = "Home, work and more for checkout",
            badgeCount = 0,
            onClick = onAddresses
        )
        EntryDivider()
        EntryRow(
            icon = Icons.Filled.Notifications,
            title = "Notifications",
            subtitle = "Order updates inbox (push awaiting credentials)",
            badgeCount = state.unreadCount,
            onClick = onNotifications
        )
        if (state.userRole.equals("RESTAURANT", ignoreCase = true)) {
            EntryDivider()
            EntryRow(
                icon = Icons.Filled.Storefront,
                title = "Partner mode",
                subtitle = "Live orders, menu and restaurant open/close",
                badgeCount = state.partnerActiveOrders.size,
                onClick = onPartnerMode
            )
        }
        if (state.userRole.equals("RIDER", ignoreCase = true)) {
            EntryDivider()
            EntryRow(
                icon = Icons.Filled.TwoWheeler,
                title = "Rider mode",
                subtitle = "Go online, accept deliveries, earnings",
                badgeCount = 0,
                onClick = onRiderMode
            )
        }
    }
}

@Composable
private fun EntryDivider() {
    val tokens = LocalZaikaTokens.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(tokens.border)
    )
}

@Composable
private fun EntryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int,
    onClick: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
        if (badgeCount > 0) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(ZaikaColors.Amber),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    badgeCount.toString(),
                    color = Color(0xFF3B2503),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null,
            tint = tokens.textSecondary, modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingsCard(state: UiState, viewModel: AppViewModel) {
    val tokens = LocalZaikaTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(vertical = 6.dp)
    ) {
        SettingRow(
            icon = if (state.darkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
            title = "Dark theme",
            subtitle = if (state.darkTheme) "On — easy on the eyes" else "Off — cream light theme",
            trailing = {
                Switch(
                    checked = state.darkTheme,
                    onCheckedChange = { viewModel.setDarkTheme(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = tokens.primary
                    )
                )
            }
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
        trailing()
    }
}

@Composable
private fun ServerCard(state: UiState, viewModel: AppViewModel) {
    val tokens = LocalZaikaTokens.current
    val scope = rememberCoroutineScope()
    var url by remember(state.serverUrl) { mutableStateOf(state.serverUrl) }
    var status by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Dns, contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Server", style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "For phone testing, paste the backend tunnel URL here. " +
                "Default 10.0.2.2:3600 works only in the Android emulator.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Backend URL") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            shape = RoundedCornerShape(ZaikaRadius.button),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        status?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = tokens.accent)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    if (testing) return@OutlinedButton
                    testing = true
                    status = null
                    scope.launch {
                        status = try {
                            viewModel.testServer(url)
                        } catch (e: ApiException) {
                            e.message
                        } finally {
                            testing = false
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (testing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = tokens.primary)
                } else {
                    Text("Test connection")
                }
            }
            Button(
                onClick = { viewModel.setServerUrl(url) },
                modifier = Modifier.weight(1f)
            ) { Text("Save & reload") }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalZaikaTokens.current.primary,
    unfocusedBorderColor = LocalZaikaTokens.current.border,
    focusedTextColor = LocalZaikaTokens.current.textPrimary,
    unfocusedTextColor = LocalZaikaTokens.current.textPrimary,
    focusedLabelColor = LocalZaikaTokens.current.primary,
    unfocusedLabelColor = LocalZaikaTokens.current.textSecondary
)
