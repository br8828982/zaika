package com.zaika.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.zaika.app.data.MenuItemDto
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.screens.AddressesScreen
import com.zaika.app.ui.screens.CartScreen
import com.zaika.app.ui.screens.CheckoutScreen
import com.zaika.app.ui.screens.CustomiseDishSheet
import com.zaika.app.ui.screens.HomeScreen
import com.zaika.app.ui.screens.NotificationsScreen
import com.zaika.app.ui.screens.OrderTrackingScreen
import com.zaika.app.ui.screens.OrdersScreen
import com.zaika.app.ui.screens.PartnerScreen
import com.zaika.app.ui.screens.ProfileScreen
import com.zaika.app.ui.screens.RestaurantScreen
import com.zaika.app.ui.screens.RiderScreen
import com.zaika.app.ui.screens.SearchScreen
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaTheme
import kotlinx.coroutines.delay

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ADDRESSES = "addresses"
    const val NOTIFICATIONS = "notifications"
    const val PARTNER = "partner"
    const val RIDER = "rider"
    const val RESTAURANT = "restaurant/{slug}"
    const val ORDER = "order/{id}"
    fun restaurant(slug: String) = "restaurant/$slug"
    fun order(id: String) = "order/$id"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val Tabs = listOf(
    Tab(Routes.HOME, "Delivery", Icons.Filled.DeliveryDining),
    Tab(Routes.SEARCH, "Search", Icons.Filled.Search),
    Tab(Routes.ORDERS, "Orders", Icons.Filled.ReceiptLong),
    Tab(Routes.PROFILE, "Profile", Icons.Filled.Person)
)

@Composable
fun ZaikaApp(viewModel: AppViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    ZaikaTheme(darkTheme = state.darkTheme) {
        val tokens = LocalZaikaTokens.current
        var showSplash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(1400)
            showSplash = false
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(tokens.background)
        ) {
            if (showSplash || !state.ready) {
                SplashScreen()
            } else {
                MainScaffold(state, viewModel)
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(ZaikaColors.MaroonDark),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "zaika",
            color = Color.White,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .width(56.dp)
                .height(2.dp)
                .background(ZaikaColors.Amber)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Taste that reaches home",
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun MainScaffold(state: UiState, viewModel: AppViewModel) {
    val tokens = LocalZaikaTokens.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val snackbarHost = remember { SnackbarHostState() }
    var customisingDish by remember { mutableStateOf<MenuItemDto?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHost.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    fun goTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    viewModel = viewModel,
                    onSearchClick = { goTab(Routes.SEARCH) },
                    onProfileClick = { goTab(Routes.PROFILE) },
                    onRestaurantClick = { slug ->
                        viewModel.loadRestaurant(slug)
                        navController.navigate(Routes.restaurant(slug))
                    }
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { goTab(Routes.HOME) },
                    onRestaurantClick = { slug ->
                        viewModel.loadRestaurant(slug)
                        navController.navigate(Routes.restaurant(slug))
                    },
                    onCustomiseDish = { customisingDish = it }
                )
            }
            composable(Routes.ORDERS) {
                OrdersScreen(
                    state = state,
                    viewModel = viewModel,
                    onLoginClick = { goTab(Routes.PROFILE) },
                    onBrowse = { goTab(Routes.HOME) },
                    onOrderClick = { id -> navController.navigate(Routes.order(id)) },
                    onViewCart = { navController.navigate(Routes.CART) }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    state = state,
                    viewModel = viewModel,
                    onAddresses = { navController.navigate(Routes.ADDRESSES) },
                    onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onPartnerMode = { navController.navigate(Routes.PARTNER) },
                    onRiderMode = { navController.navigate(Routes.RIDER) }
                )
            }
            composable(Routes.CART) {
                CartScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onBrowse = { goTab(Routes.HOME) },
                    onCheckout = { navController.navigate(Routes.CHECKOUT) }
                )
            }
            composable(Routes.CHECKOUT) {
                CheckoutScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onLogin = { goTab(Routes.PROFILE) },
                    onTrackOrder = { id ->
                        navController.navigate(Routes.order(id)) {
                            popUpTo(navController.graph.findStartDestination().id)
                        }
                    },
                    onBackHome = { goTab(Routes.HOME) }
                )
            }
            composable(
                Routes.ORDER,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val orderId = entry.arguments?.getString("id").orEmpty()
                OrderTrackingScreen(
                    orderId = orderId,
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.ADDRESSES) {
                AddressesScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.PARTNER) {
                PartnerScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.RIDER) {
                RiderScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                Routes.RESTAURANT,
                arguments = listOf(navArgument("slug") { type = NavType.StringType })
            ) { entry ->
                val slug = entry.arguments?.getString("slug").orEmpty()
                RestaurantScreen(
                    slug = slug,
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onCustomiseDish = { customisingDish = it }
                )
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val cart = state.cart
            val browsing = currentRoute == Routes.HOME ||
                currentRoute == Routes.SEARCH ||
                currentRoute == Routes.RESTAURANT
            val onTab = Tabs.any { it.route == currentRoute }
            AnimatedVisibility(
                visible = cart != null && cart.itemCount > 0 && browsing,
                enter = slideInVertically(tween(260)) { it } + fadeIn(),
                exit = slideOutVertically(tween(200)) { it } + fadeOut()
            ) {
                if (cart != null) {
                    FloatingCartBar(
                        restaurantName = cart.restaurant.name,
                        imageUrl = cart.restaurant.imageUrl,
                        itemCount = cart.itemCount,
                        totalPaise = cart.itemsTotalPaise,
                        onViewCart = { navController.navigate(Routes.CART) },
                        onViewMenu = {
                            viewModel.loadRestaurant(cart.restaurant.slug)
                            navController.navigate(Routes.restaurant(cart.restaurant.slug))
                        }
                    )
                }
            }
            if (onTab) {
                FloatingBottomNav(
                    currentRoute = currentRoute,
                    activeOrderCount = state.activeOrders.size,
                    onTab = { goTab(it) }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 150.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = tokens.surfaceVariant,
                contentColor = tokens.textPrimary,
                shape = RoundedCornerShape(ZaikaRadius.button)
            )
        }
    }

    customisingDish?.let { dish ->
        CustomiseDishSheet(
            dish = dish,
            onDismiss = { customisingDish = null },
            onConfirm = { variantId, addonIds ->
                customisingDish = null
                viewModel.addToCart(dish, variantId, addonIds)
            }
        )
    }

    if (state.loginRequired) {
        AlertDialog(
            onDismissRequest = { viewModel.clearLoginRequired() },
            title = { Text("Login to add to cart") },
            text = {
                Text(
                    "Browsing is open to everyone. Adding dishes needs a quick " +
                        "OTP login so your cart stays yours."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearLoginRequired()
                    goTab(Routes.PROFILE)
                }) { Text("Login") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearLoginRequired() }) { Text("Not now") }
            }
        )
    }

    state.cartConflictMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissCartConflict() },
            title = { Text("Replace cart items?") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmReplaceCart() }) { Text("Replace") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissCartConflict() }) { Text("Keep cart") }
            }
        )
    }
}

@Composable
private fun FloatingCartBar(
    restaurantName: String,
    imageUrl: String?,
    itemCount: Int,
    totalPaise: Int,
    onViewCart: () -> Unit,
    onViewMenu: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(ZaikaRadius.pill))
            .clip(RoundedCornerShape(ZaikaRadius.pill))
            .background(tokens.surface)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.pill))
            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = restaurantName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(tokens.surfaceVariant)
        )
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier
                .weight(1f)
                .clickable { onViewMenu() }
        ) {
            Text(
                restaurantName,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                "View menu ›",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.accent
            )
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(ZaikaRadius.pill))
                .background(tokens.primary)
                .clickable { onViewCart() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "View cart",
                    color = tokens.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "$itemCount item${if (itemCount == 1) "" else "s"} · ${formatPaise(totalPaise)}",
                    color = tokens.onPrimary.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomNav(
    currentRoute: String?,
    activeOrderCount: Int,
    onTab: (String) -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(ZaikaRadius.pill))
            .clip(RoundedCornerShape(ZaikaRadius.pill))
            .background(tokens.surface)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.pill))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tabs.forEach { tab ->
            val selected = currentRoute == tab.route ||
                (tab.route == Routes.HOME && currentRoute?.startsWith("restaurant") == true)
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(ZaikaRadius.pill))
                    .background(if (selected) tokens.primary else Color.Transparent)
                    .clickable { onTab(tab.route) },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        Icon(
                            tab.icon, contentDescription = tab.label,
                            tint = if (selected) tokens.onPrimary else tokens.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        if (tab.route == Routes.ORDERS && activeOrderCount > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(ZaikaColors.Amber),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    activeOrderCount.toString(),
                                    color = Color(0xFF3B2503),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) tokens.onPrimary else tokens.textSecondary,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
