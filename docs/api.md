# Zaika API contract — Stage 1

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

## Admin (cookie session or admin Bearer)

- `POST admin/login` · `GET admin/stats` · `GET admin/otp-outbox` ·
  `POST admin/otp-outbox/{id}/sent`

Orders, partner and rider APIs are schema-complete and land in
Stages 2–3; payments/maps/push are awaiting credentials.
