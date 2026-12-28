package com.zaika.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Stage 2+3 API models: addresses, orders, notifications, partner, rider.
 * Money is integer paise everywhere. Unknown keys are ignored by the
 * shared Json config, and optional fields default so a leaner backend
 * payload never crashes parsing.
 */

// ---- Addresses ----

@Serializable
data class AddressDto(
    val id: String,
    val label: String = "HOME",
    val receiverName: String = "",
    val receiverMobile: String = "",
    val flat: String = "",
    val building: String? = null,
    val landmark: String? = null,
    val area: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val instructions: String? = null,
    val isDefault: Boolean = false
) {
    fun summaryLine(): String =
        listOfNotNull(
            flat.ifBlank { null }, building?.ifBlank { null },
            landmark?.ifBlank { null }, area.ifBlank { null },
            city.ifBlank { null }, pinCode.ifBlank { null }
        ).joinToString(", ")
}

@Serializable
data class AddressesResponse(val addresses: List<AddressDto> = emptyList())

@Serializable
data class AddressBody(
    val label: String,
    val receiverName: String,
    val receiverMobile: String,
    val flat: String,
    val building: String? = null,
    val landmark: String? = null,
    val area: String,
    val city: String,
    val state: String,
    val pinCode: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val instructions: String? = null,
    val isDefault: Boolean = false
)

fun AddressDto.toBody(isDefault: Boolean = this.isDefault): AddressBody = AddressBody(
    label = label.trim().uppercase(), receiverName = receiverName, receiverMobile = receiverMobile,
    flat = flat, building = building, landmark = landmark, area = area,
    city = city, state = state, pinCode = pinCode,
    latitude = latitude, longitude = longitude,
    instructions = instructions, isDefault = isDefault
)

// ---- Orders ----

@Serializable
data class OrderRestaurant(
    val id: String = "",
    val name: String = "",
    val slug: String = "",
    val imageUrl: String? = null,
    val area: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val addressLine: String = "",
    /** Only shown as a call button if the backend actually sends it. */
    val mobile: String? = null
)

@Serializable
data class OrderSummary(
    val id: String,
    val orderNumber: String = "",
    val status: String = "",
    val placedAt: String = "",
    val deliveredAt: String? = null,
    val restaurant: OrderRestaurant = OrderRestaurant(),
    val itemsCount: Int = 0,
    val itemsSummary: String = "",
    val grandTotalPaise: Int = 0,
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val etaMinutes: Int? = null
)

@Serializable
data class OrdersResponse(val orders: List<OrderSummary> = emptyList())

@Serializable
data class OrderAddon(val name: String = "", val pricePaise: Int = 0)

@Serializable
data class OrderItemDto(
    val name: String = "",
    val variant: String? = null,
    val addons: List<OrderAddon> = emptyList(),
    val quantity: Int = 1,
    val unitPricePaise: Int = 0,
    val totalPaise: Int = 0
)

@Serializable
data class OrderBill(
    val itemsTotalPaise: Int = 0,
    val discountPaise: Int = 0,
    val packagingPaise: Int = 0,
    val deliveryFeePaise: Int = 0,
    val platformFeePaise: Int = 0,
    val taxPaise: Int = 0,
    val tipPaise: Int = 0,
    val grandTotalPaise: Int = 0
)

@Serializable
data class OrderAddress(
    val label: String = "",
    val receiverName: String = "",
    val receiverMobile: String = "",
    val flat: String = "",
    val building: String? = null,
    val landmark: String? = null,
    val area: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val instructions: String? = null
) {
    fun summaryLine(): String =
        listOfNotNull(
            flat.ifBlank { null }, building?.ifBlank { null },
            landmark?.ifBlank { null }, area.ifBlank { null },
            city.ifBlank { null }, pinCode.ifBlank { null }
        ).joinToString(", ")
}

@Serializable
data class OrderCustomer(val name: String? = null, val mobile: String? = null)

@Serializable
data class OrderRider(
    val id: String = "",
    val name: String? = null,
    val mobile: String? = null,
    val vehicleType: String? = null,
    val vehicleNumber: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationUpdatedAt: String? = null
)

@Serializable
data class OrderEvent(
    val toStatus: String = "",
    val note: String? = null,
    val createdAt: String = ""
)

@Serializable
data class OrderReview(
    val foodRating: Int = 0,
    val deliveryRating: Int? = null,
    val text: String? = null
)

@Serializable
data class OrderDetail(
    val id: String,
    val orderNumber: String = "",
    val status: String = "",
    val placedAt: String = "",
    val deliveredAt: String? = null,
    val restaurant: OrderRestaurant = OrderRestaurant(),
    val itemsCount: Int = 0,
    val itemsSummary: String = "",
    val grandTotalPaise: Int = 0,
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val etaMinutes: Int? = null,
    val items: List<OrderItemDto> = emptyList(),
    val bill: OrderBill = OrderBill(),
    val couponCode: String? = null,
    val instructions: String? = null,
    val address: OrderAddress? = null,
    val customer: OrderCustomer? = null,
    val rider: OrderRider? = null,
    val events: List<OrderEvent> = emptyList(),
    val review: OrderReview? = null,
    val codAmountPaise: Int = 0
)

@Serializable
data class OrderDetailResponse(val order: OrderDetail)

@Serializable
data class CheckoutAddressBody(
    val label: String,
    val receiverName: String,
    val receiverMobile: String,
    val flat: String,
    val building: String? = null,
    val landmark: String? = null,
    val area: String,
    val city: String,
    val state: String,
    val pinCode: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val instructions: String? = null,
    val isDefault: Boolean = false,
    val save: Boolean = false
)

@Serializable
data class PlaceOrderBody(
    val addressId: String? = null,
    val address: CheckoutAddressBody? = null,
    val paymentMethod: String = "COD",
    val couponCode: String? = null,
    val tipPaise: Int? = null,
    val instructions: String? = null,
    val idempotencyKey: String
)

@Serializable
data class CancelOrderBody(val reason: String? = null)

@Serializable
data class ReorderResponse(
    val addedCount: Int = 0,
    val unavailable: List<String> = emptyList()
)

@Serializable
data class ReviewBody(
    val foodRating: Int,
    val deliveryRating: Int? = null,
    val text: String? = null
)

// ---- Notifications ----

@Serializable
data class NotificationDto(
    val id: String,
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val data: JsonElement? = null,
    val readAt: String? = null,
    val createdAt: String = ""
) {
    val isRead: Boolean get() = readAt != null
}

@Serializable
data class NotificationsResponse(
    val notifications: List<NotificationDto> = emptyList(),
    val unreadCount: Int = 0
)

// ---- Partner ----

@Serializable
data class PartnerRestaurant(
    val id: String,
    val name: String = "",
    val slug: String = "",
    val isOpen: Boolean = false,
    val area: String = "",
    val city: String = "",
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val isDemo: Boolean = false
)

@Serializable
data class PartnerRestaurantsResponse(
    val restaurants: List<PartnerRestaurant> = emptyList()
)

@Serializable
data class PartnerOrderDto(
    val id: String,
    val orderNumber: String = "",
    val status: String = "",
    val placedAt: String = "",
    val deliveredAt: String? = null,
    val restaurant: OrderRestaurant = OrderRestaurant(),
    val itemsCount: Int = 0,
    val itemsSummary: String = "",
    val grandTotalPaise: Int = 0,
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val etaMinutes: Int? = null,
    val customer: OrderCustomer? = null,
    val address: OrderAddress? = null
)

@Serializable
data class PartnerOrdersResponse(val orders: List<PartnerOrderDto> = emptyList())

@Serializable
data class PartnerAcceptBody(val prepMinutes: Int? = null)

@Serializable
data class PartnerRejectBody(val reason: String)

@Serializable
data class PartnerMenuItem(
    val id: String,
    val name: String = "",
    val pricePaise: Int = 0,
    val isAvailable: Boolean = true,
    val vegType: String = "VEG",
    val imageUrl: String? = null
)

@Serializable
data class PartnerMenuCategory(
    val id: String,
    val name: String = "",
    val items: List<PartnerMenuItem> = emptyList()
)

@Serializable
data class PartnerMenuResponse(val categories: List<PartnerMenuCategory> = emptyList())

@Serializable
data class PatchMenuItemBody(
    val isAvailable: Boolean? = null,
    val pricePaise: Int? = null
)

@Serializable
data class PatchPartnerRestaurantBody(val isOpen: Boolean)

@Serializable
data class PartnerStats(
    val todayOrders: Int = 0,
    val todayRevenuePaise: Int = 0,
    val activeOrders: Int = 0,
    val totalOrders: Int = 0
)

// ---- Rider ----

@Serializable
data class RiderMe(
    val id: String = "",
    val name: String? = null,
    val mobile: String? = null,
    val vehicleType: String? = null,
    val vehicleNumber: String? = null,
    val isOnline: Boolean = false,
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val ratingAvg: Double = 0.0,
    val earningsPaise: Int = 0
)

@Serializable
data class RiderMeResponse(val rider: RiderMe)

@Serializable
data class RiderOnlineBody(val isOnline: Boolean)

@Serializable
data class RiderDeliveryDto(
    val id: String,
    val orderNumber: String = "",
    val status: String = "",
    val placedAt: String = "",
    val deliveredAt: String? = null,
    val restaurant: OrderRestaurant = OrderRestaurant(),
    val itemsCount: Int = 0,
    val itemsSummary: String = "",
    val grandTotalPaise: Int = 0,
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val etaMinutes: Int? = null,
    val address: OrderAddress? = null,
    val codAmountPaise: Int = 0
)

@Serializable
data class RiderDeliveriesResponse(val deliveries: List<RiderDeliveryDto> = emptyList())

@Serializable
data class RiderActiveResponse(val delivery: OrderDetail? = null)

@Serializable
data class RiderDeliveredBody(val codCollectedPaise: Int)

@Serializable
data class RiderLocationBody(
    val lat: Double,
    val lng: Double,
    val orderId: String? = null
)

@Serializable
data class RiderEarning(
    val orderId: String = "",
    val orderNumber: String = "",
    val amountPaise: Int = 0,
    val deliveredAt: String? = null
)

@Serializable
data class RiderEarnings(
    val earningsPaise: Int = 0,
    val deliveredCount: Int = 0,
    val todayEarningsPaise: Int = 0,
    val recent: List<RiderEarning> = emptyList()
)

/** Backend label enum is uppercase (HOME/WORK/OTHER); display title-case. */
fun addressLabelDisplay(label: String): String = when (label.trim().uppercase()) {
    "HOME" -> "Home"
    "WORK" -> "Work"
    "OTHER" -> "Other"
    else -> label
}
