package com.zaika.app.data

import kotlinx.serialization.Serializable

/** API models matching backend /api/v1 contracts. Money is integer paise. */

@Serializable
data class ApiErrorBody(val code: String = "ERROR", val message: String = "Something went wrong")

@Serializable
data class HealthResponse(
    val status: String,
    val service: String = "",
    val database: String = "",
    val time: String = ""
)

@Serializable
data class UserDto(
    val id: String,
    val role: String,
    val name: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val isDemo: Boolean = false
)

@Serializable
data class OtpRequestBody(val mobile: String)

@Serializable
data class OtpRequestResponse(
    val sent: Boolean = false,
    val expiresInSeconds: Int = 600,
    val resendAfterSeconds: Int = 30,
    val delivery: String = "",
    val message: String = ""
)

@Serializable
data class OtpVerifyBody(
    val mobile: String,
    val code: String,
    val name: String? = null,
    val deviceName: String? = null
)

@Serializable
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: UserDto
)

@Serializable
data class RefreshBody(val refreshToken: String)

@Serializable
data class MeResponse(val user: UserDto)

@Serializable
data class OkResponse(val ok: Boolean = true)

@Serializable
data class RestaurantCard(
    val id: String,
    val name: String,
    val slug: String,
    val description: String = "",
    val cuisines: List<String> = emptyList(),
    val imageUrl: String? = null,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val costForTwoPaise: Int = 0,
    val minOrderPaise: Int = 0,
    val deliveryFeePaise: Int = 0,
    val etaMinutes: Int = 0,
    val area: String = "",
    val city: String = "",
    val isPureVeg: Boolean = false,
    val isOpen: Boolean = true,
    val isDemo: Boolean = false,
    val offerText: String? = null
)

@Serializable
data class RestaurantsResponse(
    val restaurants: List<RestaurantCard> = emptyList(),
    val count: Int = 0
)

@Serializable
data class BannerRestaurant(val slug: String, val name: String)

@Serializable
data class BannerDto(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val imageUrl: String? = null,
    val placement: String = "HOME_TOP",
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val restaurantId: String? = null,
    val isDemo: Boolean = false,
    val restaurant: BannerRestaurant? = null
)

@Serializable
data class BannersResponse(val banners: List<BannerDto> = emptyList())

@Serializable
data class CategoryDto(val name: String, val restaurantCount: Int = 0)

@Serializable
data class CategoriesResponse(val categories: List<CategoryDto> = emptyList())

@Serializable
data class ItemVariantDto(
    val id: String,
    val itemId: String = "",
    val name: String,
    val priceDeltaPaise: Int = 0
)

@Serializable
data class AddonDto(
    val id: String,
    val groupId: String = "",
    val name: String,
    val pricePaise: Int = 0,
    val vegType: String = "VEG"
)

@Serializable
data class AddonGroupDto(
    val id: String,
    val itemId: String = "",
    val name: String,
    val minSelect: Int = 0,
    val maxSelect: Int = 1,
    val isRequired: Boolean = false,
    val addons: List<AddonDto> = emptyList()
)

@Serializable
data class DishRestaurant(
    val id: String,
    val name: String,
    val slug: String,
    val isOpen: Boolean = true
)

@Serializable
data class MenuItemDto(
    val id: String,
    val categoryId: String = "",
    val restaurantId: String = "",
    val name: String,
    val description: String = "",
    val pricePaise: Int = 0,
    val mrpPaise: Int? = null,
    val vegType: String = "VEG",
    val imageUrl: String? = null,
    val isAvailable: Boolean = true,
    val isBestseller: Boolean = false,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val tags: List<String> = emptyList(),
    val variants: List<ItemVariantDto> = emptyList(),
    val addonGroups: List<AddonGroupDto> = emptyList(),
    val restaurant: DishRestaurant? = null
) {
    val isCustomisable: Boolean get() = variants.isNotEmpty() || addonGroups.isNotEmpty()
}

@Serializable
data class MenuCategoryDto(
    val id: String,
    val restaurantId: String = "",
    val name: String,
    val sortOrder: Int = 0,
    val items: List<MenuItemDto> = emptyList()
)

@Serializable
data class RestaurantDetailDto(
    val id: String,
    val name: String,
    val slug: String,
    val description: String = "",
    val cuisines: List<String> = emptyList(),
    val imageUrl: String? = null,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val costForTwoPaise: Int = 0,
    val minOrderPaise: Int = 0,
    val deliveryFeePaise: Int = 0,
    val etaMinutes: Int = 0,
    val area: String = "",
    val city: String = "",
    val isPureVeg: Boolean = false,
    val isOpen: Boolean = true,
    val isDemo: Boolean = false,
    val offerText: String? = null,
    val addressLine: String = "",
    val state: String = "",
    val pinCode: String = "",
    val fssaiNumber: String? = null,
    val openingTime: String = "",
    val closingTime: String = ""
)

@Serializable
data class RestaurantDetailResponse(
    val restaurant: RestaurantDetailDto,
    val categories: List<MenuCategoryDto> = emptyList()
)

@Serializable
data class SearchResponse(
    val query: String = "",
    val restaurants: List<RestaurantCard> = emptyList(),
    val dishes: List<MenuItemDto> = emptyList()
)

@Serializable
data class CartRestaurant(
    val id: String,
    val name: String,
    val slug: String,
    val imageUrl: String? = null,
    val isOpen: Boolean = true,
    val minOrderPaise: Int = 0,
    val deliveryFeePaise: Int = 0
)

@Serializable
data class CartLineItemInfo(
    val id: String,
    val name: String,
    val imageUrl: String? = null,
    val vegType: String = "VEG",
    val isAvailable: Boolean = true
)

@Serializable
data class CartLineVariant(val id: String, val name: String)

@Serializable
data class CartLineDto(
    val id: String,
    val cartId: String = "",
    val itemId: String,
    val variantId: String? = null,
    val addonIds: List<String> = emptyList(),
    val quantity: Int = 1,
    val unitPricePaise: Int = 0,
    val instructions: String? = null,
    val item: CartLineItemInfo,
    val variant: CartLineVariant? = null
)

@Serializable
data class CartDto(
    val id: String,
    val userId: String = "",
    val restaurantId: String,
    val restaurant: CartRestaurant,
    val items: List<CartLineDto> = emptyList(),
    val itemsTotalPaise: Int = 0,
    val itemCount: Int = 0
)

@Serializable
data class CartResponse(val cart: CartDto? = null)

@Serializable
data class AddCartItemBody(
    val itemId: String,
    val variantId: String? = null,
    val addonIds: List<String> = emptyList(),
    val quantity: Int = 1,
    val instructions: String? = null,
    val replace: Boolean = false
)

@Serializable
data class PatchCartItemBody(val quantity: Int)

@Serializable
data class QuoteBody(
    val couponCode: String? = null,
    val tipPaise: Int = 0
)

@Serializable
data class QuoteCoupon(val code: String, val title: String)

@Serializable
data class QuoteDto(
    val cartId: String,
    val restaurantId: String,
    val itemsTotalPaise: Int,
    val discountPaise: Int = 0,
    val packagingPaise: Int = 0,
    val deliveryFeePaise: Int = 0,
    val platformFeePaise: Int = 0,
    val taxPaise: Int = 0,
    val gstPercent: Double = 0.0,
    val tipPaise: Int = 0,
    val grandTotalPaise: Int,
    val coupon: QuoteCoupon? = null,
    val expiresAt: String = ""
)

@Serializable
data class QuoteResponse(val quote: QuoteDto)

/** ₹ formatting from paise, Indian style without decimals for whole rupees. */
fun formatPaise(paise: Int): String {
    val rupees = paise / 100
    val rem = paise % 100
    return if (rem == 0) "₹$rupees" else "₹$rupees.${rem.toString().padStart(2, '0')}"
}
