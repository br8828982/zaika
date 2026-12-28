# Zaika API contract — Stages 1–3

Base: `/api/v1` · Errors: `{ "code": "...", "message": "..." }` ·
Money: integer paise · Auth: `Authorization: Bearer <accessToken>`

## Health / auth

- `GET health` → `{status, service, database, time}`
- `POST auth/otp/request {mobile}` — `+91` + 10 digits. Response is honest
  about delivery: `delivery: "manual_outbox"` until an SMS provider exists.
- `POST auth/otp/verify {mobile, code, name?, deviceName?}` →
  `{accessToken, refreshToken, user}`
- `POST auth/refresh {refreshToken}` — rotates; old token revoked
- `POST auth/logout {refreshToken}`
- `GET me` (Bearer) → `{user}`

OTP rules: 10-minute expiry, 5 attempts, 30s resend cooldown, single-use,
code never returned in customer API responses.

## Discovery (public)

- `GET discovery/restaurants?search=&vegOnly=&sort=rating|deliveryTime|costLow|costHigh&cuisine=`
  → `{restaurants: [card], count}` — card: id, name, slug, description,
  cuisines, imageUrl, ratingAvg/Count, costForTwoPaise, minOrderPaise,
  deliveryFeePaise, etaMinutes, area, city, isPureVeg, isOpen, isDemo,
  offerText
- `GET discovery/restaurants/{slug}` → `{restaurant: card + address/FSSAI/
  hours, categories: [{id, name, sortOrder, items: [dish]}]}` — dish:
  price/mrp paise, vegType (VEG/NON_VEG/EGG), image, availability,
  bestseller, rating, tags, variants, addonGroups
- `GET discovery/search?q=` → `{query, restaurants: [card], dishes: [dish
  + restaurant]}` with Hindi/Bengali transliteration synonyms
  (biriyani↔biryani, momo↔momos, …)
- `GET discovery/banners?placement=HOME_TOP` → server-driven home banners
- `GET discovery/categories` → home tiles derived from live cuisines

## Cart / quote (Bearer)

- `GET cart` → `{cart | null}` with items, itemsTotalPaise, itemCount
- `POST cart/items {itemId, variantId?, addonIds, quantity, instructions?,
  replace}` — one restaurant per cart; conflict returns
  `409 CART_RESTAURANT_CONFLICT`, resend with `replace: true` to switch.
  Variant/add-on rules validated server-side; unit price snapshotted.
- `PATCH cart/items/{id} {quantity}` · `DELETE cart/items/{id}`
- `POST cart/quote {couponCode?, tipPaise?}` → server-priced bill
  (items, discount, packaging, delivery, platform fee, GST, tip, grand
  total) with 5-minute quote expiry

## Addresses (Bearer)

- `GET addresses` → `{addresses: [{id, label, receiverName, receiverMobile,
  flat, building, landmark, area, city, state, pinCode, latitude, longitude,
  instructions, isDefault}]}`
- `POST addresses` (same fields minus id; first address or `isDefault: true`
  becomes default, others unset) · `PATCH addresses/{id}` ·
  `DELETE addresses/{id}` (promotes next address to default)

## Orders (Bearer, customer)

- `POST orders {addressId? | address?{...fields, save?}, paymentMethod:
  "COD", couponCode?, tipPaise?, instructions?, idempotencyKey}` (key also
  accepted as `Idempotency-Key` header) → `201 {order: OrderDetail}`;
  replay with the same key → `200` same order. Cart is revalidated:
  restaurant open/approved, items available, snapshot vs current price
  (`409 PRICE_CHANGED` + `details`), min order, coupon validity + per-user
  + usage limits. Inline address auto-saved unless `save: false`. Cart
  cleared. Non-COD → `400 PAYMENT_NOT_CONFIGURED` (UPI/Razorpay awaiting
  credentials — never faked).
- `GET orders?scope=active|past|all` → `{orders: [OrderSummary]}`
- `GET orders/{id}` → `{order: OrderDetail}` (own order; also its rider /
  restaurant owner / admin)
- `POST orders/{id}/cancel {reason?}` — PLACED or RESTAURANT_ACCEPTED only,
  else `409 INVALID_STATUS`
- `POST orders/{id}/reorder` → `{addedCount, unavailable: [names],
  cartRestaurantId, replacedCart}` (today's prices; unavailable reported)
- `POST orders/{id}/review {foodRating 1-5, deliveryRating?, text?}` —
  DELIVERED/COMPLETED, once (`409 REVIEW_EXISTS`); approved immediately
  (admin moderation queue pending), restaurant + rider ratings updated,
  order → COMPLETED → `201 {review}`

OrderSummary: `{id, orderNumber, status, placedAt, deliveredAt, restaurant:
{id, name, slug, imageUrl, area, latitude, longitude}, itemsCount,
itemsSummary, grandTotalPaise, paymentMethod, paymentStatus, etaMinutes}`

OrderDetail: summary + `{items: [{name, variant, addons: [{name,
pricePaise}], quantity, unitPricePaise, totalPaise}], bill: {itemsTotalPaise,
discountPaise, packagingPaise, deliveryFeePaise, platformFeePaise, taxPaise,
tipPaise, grandTotalPaise}, couponCode, instructions, address, customer:
{name, mobile}, rider: null | {id, name, mobile, vehicleType, vehicleNumber,
latitude, longitude, locationUpdatedAt}, events: [{toStatus, note,
createdAt}], review: null | {foodRating, deliveryRating, text},
codAmountPaise}`

ETA: honest estimate — remaining prep + haversine travel at 25 km/h
(rider→address after pickup), 20 min fallback without coordinates, `null`
when delivered/cancelled. No routing provider yet.

## Notifications (Bearer)

- `GET notifications` → `{notifications: [{id, type, title, body, data,
  readAt, createdAt}], unreadCount}` (in-app only; FCM awaiting credentials)
- `POST notifications/{id}/read` · `POST notifications/read-all`

## Partner (Bearer, RESTAURANT role, own restaurants only)

- `GET partner/restaurants` → `{restaurants: [{id, name, slug, isOpen, area,
  city, ratingAvg, ratingCount, isDemo}]}`
- `GET partner/orders?restaurantId=&scope=active|past|all` →
  `{orders: [OrderSummary + customer + address + items + bill]}`
- `POST partner/orders/{id}/accept {prepMinutes?}` (PLACED →
  RESTAURANT_ACCEPTED) · `/reject {reason}` (→ RESTAURANT_REJECTED) ·
  `/preparing` (→ PREPARING) · `/ready` (→ READY_FOR_PICKUP); each records
  an event + notifies the customer. Wrong status → `409 INVALID_STATUS`.
- `GET partner/menu?restaurantId=` → `{categories: [{id, name, items: [{id,
  name, pricePaise, isAvailable, vegType, imageUrl}]}]}`
- `PATCH partner/menu/items/{id} {isAvailable?, pricePaise?}` ·
  `PATCH partner/restaurants/{id} {isOpen}`
- `GET partner/stats` → `{todayOrders, todayRevenuePaise, activeOrders,
  totalOrders}` (today = Asia/Kolkata; revenue = delivered/completed totals)

## Rider (Bearer, RIDER role; profile auto-created)

- `GET rider/me` → `{rider: {id, name, mobile, vehicleType, vehicleNumber,
  isOnline, currentLat, currentLng, ratingAvg, earningsPaise}}`
- `POST rider/online {isOnline}`
- `GET rider/deliveries/available` → `{deliveries: [OrderSummary +
  restaurant{..., addressLine} + address + customer + codAmountPaise]}`;
  offline → `409 RIDER_OFFLINE`
- `GET rider/deliveries/active` → `{delivery: OrderDetail | null}`
- `POST rider/deliveries/{orderId}/accept` — atomic claim of a
  READY_FOR_PICKUP unassigned order → RIDER_ASSIGNED; already taken →
  `409 RIDER_ALREADY_ASSIGNED`
- `POST rider/deliveries/{orderId}/picked-up` → PICKED_UP
- `POST rider/deliveries/{orderId}/delivered {codCollectedPaise}` →
  DELIVERED; COD_COLLECTED when collected ≥ grand total (else stays
  COD_PENDING with a note); earnings += delivery fee + tip (once)
- `POST rider/location {lat, lng, orderId?}` — updates profile + ping;
  PICKED_UP → ON_THE_WAY once
- `GET rider/earnings` → `{earningsPaise, deliveredCount,
  todayEarningsPaise, recent: [{orderId, orderNumber, amountPaise,
  deliveredAt}]}`

## Admin (cookie session or admin Bearer)

- `POST admin/login` · `GET admin/stats` (incl. `activeOrders`) ·
  `GET admin/otp-outbox` · `POST admin/otp-outbox/{id}/sent`
- `GET admin/orders?status=` → `{orders: [OrderSummary + customer + address
  + rider]}` · `GET admin/orders/{id}` → `{order: OrderDetail}`
- `GET admin/riders` → `{riders: [{userId, name, mobile, isOnline,
  vehicleType, ...}]}`
- `POST admin/orders/{id}/assign-rider {riderId}` (rider **user** id) →
  RIDER_ASSIGNED
- `GET admin/users` → `{users: [{id, name, mobile, email, role, isDemo,
  createdAt}]}`
- `PATCH admin/restaurants/{id} {isOpen}`

Admin web: `/admin` dashboard, `/admin/orders` live board (15s refresh,
status filters), `/admin/orders/{id}` detail + assign rider, `/admin/users`,
`/admin/restaurants` open/close toggle, `/admin/otp`.

Honest status: COD fully working. UPI/card/Razorpay, SMS, maps/routing and
FCM push are awaiting credentials and are labelled/rejected as such, never
faked. Review moderation queue pending (reviews approve immediately).
