package com.zaika.app.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zaika.app.data.AddCartItemBody
import com.zaika.app.data.ApiException
import com.zaika.app.data.ApiFactory
import com.zaika.app.data.BannerDto
import com.zaika.app.data.CartDto
import com.zaika.app.data.CategoryDto
import com.zaika.app.data.MenuItemDto
import com.zaika.app.data.OtpRequestBody
import com.zaika.app.data.OtpVerifyBody
import com.zaika.app.data.PatchCartItemBody
import com.zaika.app.data.QuoteBody
import com.zaika.app.data.QuoteDto
import com.zaika.app.data.RefreshBody
import com.zaika.app.data.RestaurantCard
import com.zaika.app.data.RestaurantDetailResponse
import com.zaika.app.data.SearchResponse
import com.zaika.app.data.Store
import com.zaika.app.data.ZaikaApi
import com.zaika.app.data.apiCall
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
    val pendingAdd: PendingAdd? = null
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
                    recentSearches = prefs.recentSearches
                )
            }
            loadHome()
            if (prefs.accessToken != null) {
                refreshMe()
                loadCart()
            }
        }
        // Keep persisted prefs (theme, veg, recents) reflected live.
        viewModelScope.launch {
            store.prefs.collect { prefs ->
                _state.update {
                    it.copy(
                        darkTheme = prefs.darkTheme,
                        vegMode = prefs.vegMode,
                        recentSearches = prefs.recentSearches
                    )
                }
            }
        }
    }

    private fun authHeader(): String = "Bearer ${accessToken.orEmpty()}"

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearLoginRequired() = _state.update { it.copy(loginRequired = false) }

    fun setDarkTheme(value: Boolean) {
        viewModelScope.launch { store.setDarkTheme(value) }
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
            if (_state.value.isLoggedIn) loadCart()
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
        val token = refreshToken
        if (token == null) {
            forceLogout()
            return
        }
        try {
            val response = apiCall { api.refresh(RefreshBody(token)) }
            accessToken = response.accessToken
            refreshToken = response.refreshToken
            store.saveSession(response.accessToken, response.refreshToken, response.user)
            loadCart()
        } catch (_: ApiException) {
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
                userRole = null, cart = null, quote = null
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

    /** Stepper +/- for a dish: adjusts its first cart line. */
    fun changeDishQuantity(itemId: String, delta: Int) {
        val line = _state.value.cart?.items?.firstOrNull { it.itemId == itemId } ?: return
        changeLineQuantity(line.id, line.quantity + delta)
    }

    fun changeLineQuantity(lineId: String, quantity: Int) {
        viewModelScope.launch {
            _state.update { it.copy(cartBusy = true) }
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
                val quote = apiCall {
                    api.quote(authHeader(), QuoteBody(couponCode?.ifBlank { null }, tipPaise))
                }.quote
                _state.update { it.copy(quoteLoading = false, quote = quote) }
            } catch (e: ApiException) {
                _state.update { it.copy(quoteLoading = false, quoteError = e.message, quote = null) }
            }
        }
    }
}
