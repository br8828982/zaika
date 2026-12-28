package com.zaika.app.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zaika.app.data.PickedLocation
import com.zaika.app.data.AddCartItemBody
import com.zaika.app.data.AddressBody
import com.zaika.app.data.AddressDto
import com.zaika.app.data.ApiException
import com.zaika.app.data.ApiFactory
import com.zaika.app.data.BannerDto
import com.zaika.app.data.CancelOrderBody
import com.zaika.app.data.CartDto
import com.zaika.app.data.CategoryDto
import com.zaika.app.data.CheckoutAddressBody
import com.zaika.app.data.MenuItemDto
import com.zaika.app.data.NotificationDto
import com.zaika.app.data.OrderDetail
import com.zaika.app.data.OrderSummary
import com.zaika.app.data.OtpRequestBody
import com.zaika.app.data.OtpVerifyBody
import com.zaika.app.data.PartnerAcceptBody
import com.zaika.app.data.PartnerMenuCategory
import com.zaika.app.data.PartnerMenuItem
import com.zaika.app.data.PartnerOrderDto
import com.zaika.app.data.PartnerRejectBody
import com.zaika.app.data.PartnerRestaurant
import com.zaika.app.data.PartnerStats
import com.zaika.app.data.PatchCartItemBody
import com.zaika.app.data.PatchMenuItemBody
import com.zaika.app.data.PatchPartnerRestaurantBody
import com.zaika.app.data.PlaceOrderBody
import com.zaika.app.data.QuoteBody
import com.zaika.app.data.QuoteDto
import com.zaika.app.data.RefreshBody
import com.zaika.app.data.RestaurantCard
import com.zaika.app.data.RestaurantDetailResponse
import com.zaika.app.data.ReviewBody
import com.zaika.app.data.RiderDeliveredBody
import com.zaika.app.data.RiderDeliveryDto
import com.zaika.app.data.RiderEarnings
import com.zaika.app.data.RiderLocationBody
import com.zaika.app.data.RiderMe
import com.zaika.app.data.RiderOnlineBody
import com.zaika.app.data.SearchResponse
import com.zaika.app.data.Store
import com.zaika.app.data.ZaikaApi
import com.zaika.app.data.apiCall
import com.zaika.app.data.toBody
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortOption(val apiValue: String, val label: String) {
    RATING("rating", "Top rated"),
    FASTEST("deliveryTime", "Near & Fast"),
    COST_LOW("costLow", "Cost: low to high"),
    COST_HIGH("costHigh", "Cost: high to low")
}

data class UiState(
    val ready: Boolean = false,
    val darkTheme: Boolean = true,
    val serverUrl: String = ApiFactory.DEFAULT_SERVER_URL,
    val userName: String? = null,
    val userMobile: String? = null,
    val userRole: String? = null,
    val isLoggedIn: Boolean = false,
    val vegMode: Boolean = false,
    val pickedLocation: PickedLocation? = null,
    val homeLoading: Boolean = false,
    val homeError: String? = null,
    val banners: List<BannerDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val restaurants: List<RestaurantCard> = emptyList(),
    val selectedCategory: String? = null,
    val sort: SortOption = SortOption.RATING,
    val cart: CartDto? = null,
    val cartBusy: Boolean = false,
    val quote: QuoteDto? = null,
    val quoteError: String? = null,
    val quoteLoading: Boolean = false,
    val searchLoading: Boolean = false,
    val searchError: String? = null,
    val searchResult: SearchResponse? = null,
    val recentSearches: List<String> = emptyList(),
    val detailLoading: Boolean = false,
    val detailError: String? = null,
    val detail: RestaurantDetailResponse? = null,
    val message: String? = null,
    val loginRequired: Boolean = false,
    val cartConflictMessage: String? = null,
    val pendingAdd: PendingAdd? = null,
    // Checkout (coupon/tip chosen in cart, consumed at checkout)
    val couponCode: String = "",
    val tipPaise: Int = 0,
    val checkoutBusy: Boolean = false,
    val checkoutError: String? = null,
    val placedOrder: OrderDetail? = null,
    // Addresses
    val addresses: List<AddressDto> = emptyList(),
    val addressesLoading: Boolean = false,
    val addressesError: String? = null,
    val addressBusy: Boolean = false,
    // Orders
    val activeOrders: List<OrderSummary> = emptyList(),
    val pastOrders: List<OrderSummary> = emptyList(),
    val ordersLoading: Boolean = false,
    val ordersError: String? = null,
    val orderDetail: OrderDetail? = null,
    val orderDetailLoading: Boolean = false,
    val orderDetailError: String? = null,
    val orderActionBusy: Boolean = false,
    // Notifications
    val notifications: List<NotificationDto> = emptyList(),
    val unreadCount: Int = 0,
    val notificationsLoading: Boolean = false,
    val notificationsError: String? = null,
    // Partner
    val partnerRestaurants: List<PartnerRestaurant> = emptyList(),
    val partnerRestaurantId: String? = null,
    val partnerActiveOrders: List<PartnerOrderDto> = emptyList(),
    val partnerPastOrders: List<PartnerOrderDto> = emptyList(),
    val partnerMenu: List<PartnerMenuCategory> = emptyList(),
    val partnerStats: PartnerStats? = null,
    val partnerLoading: Boolean = false,
    val partnerError: String? = null,
    val partnerBusy: Boolean = false,
    // Rider
    val riderMe: RiderMe? = null,
    val riderAvailable: List<RiderDeliveryDto> = emptyList(),
    val riderActive: OrderDetail? = null,
    val riderEarnings: RiderEarnings? = null,
    val riderLoading: Boolean = false,
    val riderError: String? = null,
    val riderBusy: Boolean = false
)

data class PendingAdd(
    val itemId: String,
    val variantId: String? = null,
    val addonIds: List<String> = emptyList()
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val store = Store(application)
    private var api: ZaikaApi = ApiFactory.create(ApiFactory.DEFAULT_SERVER_URL)
    private var accessToken: String? = null
    private var refreshToken: String? = null

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = store.prefs.first()
            accessToken = prefs.accessToken
            refreshToken = prefs.refreshToken
            api = ApiFactory.create(prefs.serverUrl)
            _state.update {
                it.copy(
                    ready = true,
                    darkTheme = prefs.darkTheme,
                    serverUrl = prefs.serverUrl,
                    userName = prefs.userName?.ifBlank { null },
                    userMobile = prefs.userMobile?.ifBlank { null },
                    userRole = prefs.userRole,
                    isLoggedIn = prefs.accessToken != null,
                    vegMode = prefs.vegMode,
                    pickedLocation = prefs.pickedLocation,
                    recentSearches = prefs.recentSearches
                )
            }
            loadHome()
            if (prefs.accessToken != null) {
                refreshMe()
                loadCart()
                loadOrders(silent = true)
                loadNotifications(silent = true)
            }
        }
        // Keep persisted prefs (theme, veg, recents) reflected live.
        viewModelScope.launch {
            store.prefs.collect { prefs ->
                _state.update {
                    it.copy(
                        darkTheme = prefs.darkTheme,
                        vegMode = prefs.vegMode,
                        pickedLocation = prefs.pickedLocation,
                        recentSearches = prefs.recentSearches
                    )
                }
            }
        }
    }

    private fun authHeader(): String = "Bearer ${accessToken.orEmpty()}"

    /**
     * Authenticated API call with one transparent token refresh on 401.
     * Throws ApiException with the server's honest message otherwise.
     */
    private suspend fun <T> authed(block: suspend (String) -> T): T {
        try {
            return apiCall { block(authHeader()) }
        } catch (e: ApiException) {
            if (e.httpStatus != 401) throw e
            if (!refreshSession()) {
                forceLogout()
                throw e
            }
            return apiCall { block(authHeader()) }
        }
    }

    private suspend fun refreshSession(): Boolean {
        val token = refreshToken ?: return false
        return try {
            val response = apiCall { api.refresh(RefreshBody(token)) }
            accessToken = response.accessToken
            refreshToken = response.refreshToken
            store.saveSession(response.accessToken, response.refreshToken, response.user)
            true
        } catch (_: ApiException) {
            false
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearLoginRequired() = _state.update { it.copy(loginRequired = false) }

    fun setDarkTheme(value: Boolean) {
        viewModelScope.launch { store.setDarkTheme(value) }
    }

    fun setPickedLocation(location: PickedLocation) {
        _state.update { it.copy(pickedLocation = location) }
        viewModelScope.launch { store.setPickedLocation(location) }
    }

    fun setVegMode(value: Boolean) {
        viewModelScope.launch {
            store.setVegMode(value)
            _state.update { it.copy(vegMode = value) }
            loadRestaurants()
        }
    }

    fun setServerUrl(url: String) {
        viewModelScope.launch {
            store.setServerUrl(url)
            api = ApiFactory.create(url)
            _state.update { it.copy(serverUrl = url.trim(), message = "Server updated. Reloading…") }
            loadHome()
            if (_state.value.isLoggedIn) {
                loadCart()
                loadOrders(silent = true)
                loadNotifications(silent = true)
            }
        }
    }

    suspend fun testServer(url: String): String {
        val probe = ApiFactory.create(url)
        val health = apiCall { probe.health() }
        return "Connected: ${health.service} (${health.status}, database ${health.database})"
    }

    fun loadHome() {
        viewModelScope.launch {
            _state.update { it.copy(homeLoading = true, homeError = null) }
            try {
                val banners = apiCall { api.banners("HOME_TOP") }.banners
                val categories = apiCall { api.categories() }.categories
                _state.update { it.copy(banners = banners, categories = categories) }
                loadRestaurantsInternal()
                _state.update { it.copy(homeLoading = false) }
            } catch (e: ApiException) {
                _state.update { it.copy(homeLoading = false, homeError = e.message) }
            }
        }
    }

    private suspend fun loadRestaurantsInternal() {
        val s = _state.value
        val result = apiCall {
            api.restaurants(
                vegOnly = if (s.vegMode) true else null,
                sort = s.sort.apiValue,
                cuisine = s.selectedCategory
            )
        }
        _state.update { it.copy(restaurants = result.restaurants) }
    }

    fun loadRestaurants() {
        viewModelScope.launch {
            _state.update { it.copy(homeLoading = true, homeError = null) }
            try {
                loadRestaurantsInternal()
                _state.update { it.copy(homeLoading = false) }
            } catch (e: ApiException) {
                _state.update { it.copy(homeLoading = false, homeError = e.message) }
            }
        }
    }

    fun selectCategory(name: String?) {
        _state.update { it.copy(selectedCategory = name) }
        loadRestaurants()
    }

    fun selectSort(sort: SortOption) {
        _state.update { it.copy(sort = sort) }
        loadRestaurants()
    }

    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            _state.update { it.copy(searchResult = null, searchError = null) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searchLoading = true, searchError = null) }
            try {
                val result = apiCall { api.search(q) }
                store.addRecentSearch(q)
                _state.update { it.copy(searchLoading = false, searchResult = result) }
            } catch (e: ApiException) {
                _state.update { it.copy(searchLoading = false, searchError = e.message) }
            }
        }
    }

    fun clearSearch() = _state.update { it.copy(searchResult = null, searchError = null) }

    fun clearRecentSearches() {
        viewModelScope.launch { store.clearRecentSearches() }
    }

    fun loadRestaurant(slug: String) {
        viewModelScope.launch {
            _state.update { it.copy(detailLoading = true, detailError = null, detail = null) }
            try {
                val detail = apiCall { api.restaurant(slug) }
                _state.update { it.copy(detailLoading = false, detail = detail) }
            } catch (e: ApiException) {
                _state.update { it.copy(detailLoading = false, detailError = e.message) }
            }
        }
    }

    // ---- Auth ----

    suspend fun requestOtp(mobile: String): String {
        val response = apiCall { api.requestOtp(OtpRequestBody(mobile)) }
        return response.message.ifBlank { "Code sent." }
    }

    suspend fun verifyOtp(mobile: String, code: String, name: String?) {
        val response = apiCall {
            api.verifyOtp(
                OtpVerifyBody(
                    mobile = mobile,
                    code = code,
                    name = name?.ifBlank { null },
                    deviceName = "${Build.MANUFACTURER} ${Build.MODEL}"
                )
            )
        }
        accessToken = response.accessToken
        refreshToken = response.refreshToken
        store.saveSession(response.accessToken, response.refreshToken, response.user)
        _state.update {
            it.copy(
                isLoggedIn = true,
                userName = response.user.name?.ifBlank { null },
                userMobile = response.user.mobile,
                userRole = response.user.role,
                loginRequired = false,
                message = "Welcome to Zaika!"
            )
        }
        loadCart()
        loadOrders(silent = true)
        loadNotifications(silent = true)
    }

    private fun refreshMe() {
        viewModelScope.launch {
            try {
                val me = apiCall { api.me(authHeader()) }.user
                _state.update {
                    it.copy(
                        userName = me.name?.ifBlank { null },
                        userMobile = me.mobile,
                        userRole = me.role
                    )
                }
            } catch (e: ApiException) {
                if (e.httpStatus == 401) tryRefreshOrLogout()
            }
        }
    }

    private suspend fun tryRefreshOrLogout() {
        if (refreshSession()) {
            loadCart()
        } else {
            forceLogout()
        }
    }

    private suspend fun forceLogout() {
        accessToken = null
        refreshToken = null
        store.clearSession()
        _state.update {
            it.copy(
                isLoggedIn = false, userName = null, userMobile = null,
                userRole = null, cart = null, quote = null,
                couponCode = "", tipPaise = 0, placedOrder = null,
                addresses = emptyList(), activeOrders = emptyList(),
                pastOrders = emptyList(), orderDetail = null,
                notifications = emptyList(), unreadCount = 0,
                partnerRestaurants = emptyList(), partnerRestaurantId = null,
                partnerActiveOrders = emptyList(), partnerPastOrders = emptyList(),
                partnerMenu = emptyList(), partnerStats = null,
                riderMe = null, riderAvailable = emptyList(),
                riderActive = null, riderEarnings = null
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            val token = refreshToken
            if (token != null) {
                try {
                    apiCall { api.logout(RefreshBody(token)) }
                } catch (_: ApiException) {
                    // Local logout proceeds regardless; server session expires.
                }
            }
            forceLogout()
            _state.update { it.copy(message = "Logged out.") }
        }
    }

    // ---- Cart ----

    fun loadCart() {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            try {
                val cart = apiCall { api.cart(authHeader()) }.cart
                _state.update { it.copy(cart = cart) }
            } catch (e: ApiException) {
                if (e.httpStatus == 401) tryRefreshOrLogout()
            }
        }
    }

    /** Quantity of a dish (any variant) currently in cart, for steppers. */
    fun cartQuantityFor(itemId: String): Int =
        _state.value.cart?.items?.filter { it.itemId == itemId }?.sumOf { it.quantity } ?: 0

    fun addToCart(item: MenuItemDto, variantId: String? = null, addonIds: List<String> = emptyList()) {
        if (!_state.value.isLoggedIn) {
            _state.update { it.copy(loginRequired = true) }
            return
        }
        addToCartInternal(PendingAdd(item.id, variantId, addonIds), replace = false)
    }

    private fun addToCartInternal(pending: PendingAdd, replace: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(cartBusy = true) }
            try {
                val cart = apiCall {
                    api.addCartItem(
                        authHeader(),
                        AddCartItemBody(
                            itemId = pending.itemId,
                            variantId = pending.variantId,
                            addonIds = pending.addonIds,
                            quantity = 1,
                            replace = replace
                        )
                    )
                }.cart
                _state.update {
                    it.copy(cart = cart, cartBusy = false, quote = null, cartConflictMessage = null, pendingAdd = null)
                }
            } catch (e: ApiException) {
                if (e.code == "CART_RESTAURANT_CONFLICT") {
                    _state.update {
                        it.copy(cartBusy = false, cartConflictMessage = e.message, pendingAdd = pending)
                    }
                } else if (e.httpStatus == 401) {
                    _state.update { it.copy(cartBusy = false) }
                    tryRefreshOrLogout()
                } else {
                    _state.update { it.copy(cartBusy = false, message = e.message) }
                }
            }
        }
    }

    fun confirmReplaceCart() {
        val pending = _state.value.pendingAdd ?: return
        addToCartInternal(pending, replace = true)
    }

    fun dismissCartConflict() =
        _state.update { it.copy(cartConflictMessage = null, pendingAdd = null) }

    /**
     * Stepper +/- for a dish: adjusts its first cart line by [delta].
     * [changeLineQuantity] takes an absolute quantity (0 removes the line);
     * both are guarded by cartBusy so rapid taps cannot write a stale
     * absolute quantity computed from an outdated cart.
     */
    fun changeDishQuantity(itemId: String, delta: Int) {
        if (_state.value.cartBusy) return
        val line = _state.value.cart?.items?.firstOrNull { it.itemId == itemId } ?: return
        changeLineQuantity(line.id, line.quantity + delta)
    }

    fun changeLineQuantity(lineId: String, quantity: Int) {
        if (_state.value.cartBusy) return
        // Set synchronously so a second rapid tap sees the guard.
        _state.update { it.copy(cartBusy = true) }
        viewModelScope.launch {
            try {
                val cart = if (quantity <= 0) {
                    apiCall { api.deleteCartItem(authHeader(), lineId) }.cart
                } else {
                    apiCall { api.patchCartItem(authHeader(), lineId, PatchCartItemBody(quantity)) }.cart
                }
                _state.update { it.copy(cart = cart, cartBusy = false, quote = null) }
            } catch (e: ApiException) {
                _state.update { it.copy(cartBusy = false, message = e.message) }
            }
        }
    }

    fun loadQuote(couponCode: String?, tipPaise: Int) {
        viewModelScope.launch {
            _state.update { it.copy(quoteLoading = true, quoteError = null) }
            try {
                val quote = authed {
                    api.quote(it, QuoteBody(couponCode?.ifBlank { null }, tipPaise))
                }.quote
                _state.update { it.copy(quoteLoading = false, quote = quote) }
            } catch (e: ApiException) {
                _state.update { it.copy(quoteLoading = false, quoteError = e.message, quote = null) }
            }
        }
    }

    /** Coupon/tip chosen in cart; carried into checkout unchanged. */
    fun setCouponTip(couponCode: String, tipPaise: Int) {
        _state.update { it.copy(couponCode = couponCode, tipPaise = tipPaise) }
    }

    // ---- Addresses ----

    fun loadAddresses(silent: Boolean = false) {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(addressesLoading = true, addressesError = null) }
            try {
                val addresses = authed { api.addresses(it) }.addresses
                _state.update {
                    it.copy(addresses = addresses, addressesLoading = false, addressesError = null)
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        addressesLoading = false,
                        addressesError = if (silent) it.addressesError else e.message
                    )
                }
            }
        }
    }

    fun saveAddress(body: AddressBody, existingId: String?, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(addressBusy = true) }
            try {
                if (existingId == null) {
                    authed { api.createAddress(it, body) }
                } else {
                    authed { api.patchAddress(it, existingId, body) }
                }
                _state.update {
                    it.copy(
                        addressBusy = false,
                        message = if (existingId == null) "Address saved" else "Address updated"
                    )
                }
                loadAddresses(silent = true)
                onDone(true)
            } catch (e: ApiException) {
                _state.update { it.copy(addressBusy = false, message = e.message) }
                onDone(false)
            }
        }
    }

    fun deleteAddress(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(addressBusy = true) }
            try {
                authed { api.deleteAddress(it, id) }
                _state.update { it.copy(addressBusy = false, message = "Address deleted") }
                loadAddresses(silent = true)
            } catch (e: ApiException) {
                _state.update { it.copy(addressBusy = false, message = e.message) }
            }
        }
    }

    fun setDefaultAddress(address: AddressDto) {
        viewModelScope.launch {
            _state.update { it.copy(addressBusy = true) }
            try {
                authed { api.patchAddress(it, address.id, address.toBody(isDefault = true)) }
                _state.update { it.copy(addressBusy = false) }
                loadAddresses(silent = true)
            } catch (e: ApiException) {
                _state.update { it.copy(addressBusy = false, message = e.message) }
            }
        }
    }

    // ---- Checkout / orders ----

    fun clearCheckoutError() = _state.update { it.copy(checkoutError = null) }
    fun clearPlacedOrder() = _state.update { it.copy(placedOrder = null) }

    /**
     * Place a COD order. [idempotencyKey] is generated once per checkout
     * attempt by the screen and reused on retry, so a network retry can
     * never create a duplicate order.
     */
    fun placeOrder(
        addressId: String?,
        newAddress: CheckoutAddressBody?,
        instructions: String?,
        idempotencyKey: String
    ) {
        if (_state.value.checkoutBusy) return
        _state.update { it.copy(checkoutBusy = true, checkoutError = null) }
        viewModelScope.launch {
            try {
                val s = _state.value
                val order = authed {
                    api.placeOrder(
                        it,
                        PlaceOrderBody(
                            addressId = addressId,
                            address = newAddress,
                            paymentMethod = "COD",
                            couponCode = s.couponCode.ifBlank { null },
                            tipPaise = s.tipPaise,
                            instructions = instructions?.ifBlank { null },
                            idempotencyKey = idempotencyKey
                        )
                    )
                }.order
                _state.update {
                    it.copy(
                        checkoutBusy = false, placedOrder = order,
                        cart = null, quote = null, couponCode = "", tipPaise = 0
                    )
                }
                loadOrders(silent = true)
                if (newAddress?.save == true) loadAddresses(silent = true)
            } catch (e: ApiException) {
                _state.update { it.copy(checkoutBusy = false, checkoutError = e.message) }
                // Prices/cart may have moved under us; refresh honestly.
                if (e.code == "PRICE_CHANGED") {
                    loadCart()
                    val s = _state.value
                    loadQuote(s.couponCode.ifBlank { null }, s.tipPaise)
                }
            }
        }
    }

    fun loadOrders(silent: Boolean = false) {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(ordersLoading = true, ordersError = null) }
            try {
                val active = authed { api.orders(it, "active") }.orders
                val past = authed { api.orders(it, "past") }.orders
                _state.update {
                    it.copy(
                        activeOrders = active, pastOrders = past,
                        ordersLoading = false, ordersError = null
                    )
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        ordersLoading = false,
                        ordersError = if (silent) it.ordersError else e.message
                    )
                }
            }
        }
    }

    fun loadOrderDetail(id: String, silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _state.update {
                    it.copy(
                        orderDetailLoading = true, orderDetailError = null,
                        orderDetail = if (it.orderDetail?.id == id) it.orderDetail else null
                    )
                }
            }
            try {
                val order = authed { api.orderDetail(it, id) }.order
                _state.update {
                    it.copy(orderDetail = order, orderDetailLoading = false, orderDetailError = null)
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        orderDetailLoading = false,
                        orderDetailError = if (silent && it.orderDetail != null) {
                            it.orderDetailError
                        } else {
                            e.message
                        }
                    )
                }
            }
        }
    }

    fun clearOrderDetail() =
        _state.update { it.copy(orderDetail = null, orderDetailError = null) }

    fun cancelOrder(id: String, reason: String?, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(orderActionBusy = true) }
            try {
                authed { api.cancelOrder(it, id, CancelOrderBody(reason?.ifBlank { null })) }
                _state.update { it.copy(orderActionBusy = false, message = "Order cancelled") }
                loadOrderDetail(id, silent = true)
                loadOrders(silent = true)
                onDone(true)
            } catch (e: ApiException) {
                _state.update { it.copy(orderActionBusy = false, message = e.message) }
                onDone(false)
            }
        }
    }

    fun reorder(id: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(orderActionBusy = true) }
            try {
                val result = authed { api.reorder(it, id) }
                val unavailableNote = if (result.unavailable.isNotEmpty()) {
                    " Unavailable now: ${result.unavailable.joinToString(", ")}."
                } else {
                    ""
                }
                _state.update {
                    it.copy(
                        orderActionBusy = false,
                        message = if (result.addedCount > 0) {
                            "${result.addedCount} item(s) added to cart.$unavailableNote"
                        } else {
                            "Nothing could be re-added.$unavailableNote"
                        }
                    )
                }
                loadCart()
                onDone(result.addedCount > 0)
            } catch (e: ApiException) {
                _state.update { it.copy(orderActionBusy = false, message = e.message) }
                onDone(false)
            }
        }
    }

    fun reviewOrder(
        id: String,
        foodRating: Int,
        deliveryRating: Int?,
        text: String?,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(orderActionBusy = true) }
            try {
                authed {
                    api.reviewOrder(it, id, ReviewBody(foodRating, deliveryRating, text?.ifBlank { null }))
                }
                _state.update { it.copy(orderActionBusy = false, message = "Thanks for rating!") }
                loadOrderDetail(id, silent = true)
                onDone(true)
            } catch (e: ApiException) {
                _state.update { it.copy(orderActionBusy = false, message = e.message) }
                onDone(false)
            }
        }
    }

    // ---- Notifications ----

    fun loadNotifications(silent: Boolean = false) {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            if (!silent) {
                _state.update { it.copy(notificationsLoading = true, notificationsError = null) }
            }
            try {
                val response = authed { api.notifications(it) }
                _state.update {
                    it.copy(
                        notifications = response.notifications,
                        unreadCount = response.unreadCount,
                        notificationsLoading = false, notificationsError = null
                    )
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        notificationsLoading = false,
                        notificationsError = if (silent) it.notificationsError else e.message
                    )
                }
            }
        }
    }

    fun markNotificationRead(id: String) {
        // Optimistic local read; server confirms in background.
        _state.update { s ->
            val updated = s.notifications.map {
                if (it.id == id && !it.isRead) it.copy(readAt = "read") else it
            }
            s.copy(
                notifications = updated,
                unreadCount = updated.count { !it.isRead }
            )
        }
        viewModelScope.launch {
            try {
                authed { api.markNotificationRead(it, id) }
            } catch (_: ApiException) {
                loadNotifications(silent = true)
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            try {
                authed { api.markAllNotificationsRead(it) }
                loadNotifications(silent = true)
            } catch (e: ApiException) {
                _state.update { it.copy(message = e.message) }
            }
        }
    }

    // ---- Partner ----

    fun loadPartner(silent: Boolean = false) {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(partnerLoading = true, partnerError = null) }
            try {
                val restaurants = authed { api.partnerRestaurants(it) }.restaurants
                val selectedId = _state.value.partnerRestaurantId
                    ?.takeIf { id -> restaurants.any { it.id == id } }
                    ?: restaurants.firstOrNull()?.id
                val stats = try {
                    authed { api.partnerStats(it) }
                } catch (_: ApiException) {
                    _state.value.partnerStats
                }
                val active = authed { api.partnerOrders(it, "active") }.orders
                val past = authed { api.partnerOrders(it, "past") }.orders
                val menu = if (selectedId != null) {
                    try {
                        authed { api.partnerMenu(it, selectedId) }.categories
                    } catch (_: ApiException) {
                        _state.value.partnerMenu
                    }
                } else {
                    emptyList()
                }
                _state.update {
                    it.copy(
                        partnerRestaurants = restaurants,
                        partnerRestaurantId = selectedId,
                        partnerStats = stats,
                        partnerActiveOrders = active,
                        partnerPastOrders = past,
                        partnerMenu = menu,
                        partnerLoading = false, partnerError = null
                    )
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        partnerLoading = false,
                        partnerError = if (silent) it.partnerError else e.message
                    )
                }
            }
        }
    }

    fun selectPartnerRestaurant(id: String) {
        _state.update { it.copy(partnerRestaurantId = id, partnerMenu = emptyList()) }
        loadPartner(silent = true)
    }

    private fun partnerAction(block: suspend (String) -> Unit) {
        if (_state.value.partnerBusy) return
        _state.update { it.copy(partnerBusy = true) }
        viewModelScope.launch {
            try {
                authed(block)
                _state.update { it.copy(partnerBusy = false) }
                loadPartner(silent = true)
            } catch (e: ApiException) {
                _state.update { it.copy(partnerBusy = false, message = e.message) }
                loadPartner(silent = true)
            }
        }
    }

    fun partnerSetOpen(restaurantId: String, isOpen: Boolean) = partnerAction {
        api.patchPartnerRestaurant(it, restaurantId, PatchPartnerRestaurantBody(isOpen))
    }

    fun partnerAccept(orderId: String, prepMinutes: Int) = partnerAction {
        api.partnerAccept(it, orderId, PartnerAcceptBody(prepMinutes))
    }

    fun partnerReject(orderId: String, reason: String) = partnerAction {
        api.partnerReject(it, orderId, PartnerRejectBody(reason))
    }

    fun partnerPreparing(orderId: String) = partnerAction {
        api.partnerPreparing(it, orderId)
    }

    fun partnerReady(orderId: String) = partnerAction {
        api.partnerReady(it, orderId)
    }

    fun partnerToggleItem(item: PartnerMenuItem, isAvailable: Boolean) = partnerAction {
        api.patchPartnerMenuItem(it, item.id, PatchMenuItemBody(isAvailable = isAvailable))
    }

    fun partnerSetItemPrice(item: PartnerMenuItem, pricePaise: Int) = partnerAction {
        api.patchPartnerMenuItem(it, item.id, PatchMenuItemBody(pricePaise = pricePaise))
    }

    // ---- Rider ----

    fun loadRider(silent: Boolean = false) {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(riderLoading = true, riderError = null) }
            try {
                val me = authed { api.riderMe(it) }.rider
                val active = authed { api.riderActive(it) }.delivery
                val earnings = try {
                    authed { api.riderEarnings(it) }
                } catch (_: ApiException) {
                    _state.value.riderEarnings
                }
                val available = if (me.isOnline) {
                    try {
                        authed { api.riderAvailable(it) }.deliveries
                    } catch (e: ApiException) {
                        // 409 RIDER_OFFLINE: server says offline; show none.
                        if (e.code == "RIDER_OFFLINE" || e.httpStatus == 409) {
                            emptyList()
                        } else {
                            throw e
                        }
                    }
                } else {
                    emptyList()
                }
                _state.update {
                    it.copy(
                        riderMe = me, riderActive = active,
                        riderEarnings = earnings, riderAvailable = available,
                        riderLoading = false, riderError = null
                    )
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        riderLoading = false,
                        riderError = if (silent) it.riderError else e.message
                    )
                }
            }
        }
    }

    private fun riderAction(successMessage: String?, block: suspend (String) -> Unit) {
        if (_state.value.riderBusy) return
        _state.update { it.copy(riderBusy = true) }
        viewModelScope.launch {
            try {
                authed(block)
                _state.update {
                    it.copy(riderBusy = false, message = successMessage ?: it.message)
                }
                loadRider(silent = true)
            } catch (e: ApiException) {
                _state.update { it.copy(riderBusy = false, message = e.message) }
                loadRider(silent = true)
            }
        }
    }

    fun riderSetOnline(isOnline: Boolean) = riderAction(
        if (isOnline) "You are online" else "You are offline"
    ) {
        api.riderOnline(it, RiderOnlineBody(isOnline))
    }

    fun riderAccept(orderId: String) = riderAction("Delivery accepted") {
        api.riderAccept(it, orderId)
    }

    fun riderPickedUp(orderId: String) = riderAction("Marked picked up") {
        api.riderPickedUp(it, orderId)
    }

    fun riderDelivered(orderId: String, codCollectedPaise: Int) =
        riderAction("Delivery completed") {
            api.riderDelivered(it, orderId, RiderDeliveredBody(codCollectedPaise))
        }

    /** Fire-and-forget real GPS ping; failures surface on next poll. */
    fun riderPingLocation(lat: Double, lng: Double, orderId: String?) {
        if (!_state.value.isLoggedIn) return
        viewModelScope.launch {
            try {
                authed { api.riderLocation(it, RiderLocationBody(lat, lng, orderId)) }
            } catch (_: ApiException) {
                // Next ping retries; do not spam the rider with errors.
            }
        }
    }
}
