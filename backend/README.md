# Zaika Backend — Stages 1–3 (full ordering loop)

Native Android food-delivery full system (customer + restaurant + rider + admin).
This is the backend only: Next.js 15 + React 19 + TypeScript + Prisma 7 +
embedded PostgreSQL 19, Tailwind v4, zod, bcryptjs, lucide-react.
Money is integer paise everywhere. Brand: maroon/amber. No third-party
food-delivery assets or copy.

## Run

```bash
npm install            # fresh clone
cp .env.example .env   # set DATABASE_URL + a long random JWT_SECRET
npm run build
npm run start:all      # embedded PostgreSQL :5436 + app :3600
npm run db:push        # first time: create tables
npm run seed           # labelled demo data (idempotent)
```

- App / admin: http://127.0.0.1:3600 (admin at `/admin`)
- API base: `http://127.0.0.1:3600/api/v1`, errors `{code, message}`
- Restart anytime with `npm run start:all` (starts PG if down, then the app).
- Local note: on this VM `node_modules` is a symlink to
  `../../ecommerce-modern/node_modules` for verification; it is gitignored
  and excluded from any push. A fresh clone runs `npm install` normally.
  If `prisma generate` cannot download the schema engine on this VM
  (proxy resets the download), point it at the existing binary:
  `PRISMA_SCHEMA_ENGINE_BINARY=~/workspace/ecommerce-modern/node_modules/@prisma/engines/schema-engine-debian-openssl-3.0.x npm run build`

## Demo accounts (labelled demo, delete before launch)

| Role | Login | Password |
|---|---|---|
| Admin | admin@zaika.demo | `zaika-admin-demo` |
| Customer | +919999900001 (OTP via admin outbox) | — |
| Restaurant owner | +919999900002 / owner@zaika.demo | `zaika-owner-demo` |
| Rider | +919999900003 (OTP via admin outbox) | — |

Seed: 8 demo restaurants (biryani, pizza, burger, momos, thali, rolls,
south indian, desserts) with real Kolkata-area coordinates, all owned by
the demo owner, 72 items with veg/non-veg/egg marks, variants + add-on
groups on headline dishes, coupons `ZAIKA50` / `FREEDEL`, 3 demo banners,
pricing settings (platform fee ₹5, GST 5%, packaging ₹10), demo rider
profile (bike, demo plate) and a labelled demo saved address for the demo
customer. All demo rows carry `isDemo` / "Demo" labels. Re-running the seed
resets demo ratings/rider earnings/open state to seed values.

## API (Stages 1–3)

- `GET health`
- `POST auth/otp/request {mobile}` · `POST auth/otp/verify {mobile, code, name?}`
  → JWT access token (HS256, 15 min) + rotating refresh token
- `POST auth/refresh` (rotates, old token revoked) · `POST auth/logout`
- `GET me` (Bearer)
- `GET discovery/restaurants?search=&vegOnly=&sort=rating|deliveryTime|costLow|costHigh&cuisine=`
- `GET discovery/restaurants/[slug]` (detail + categories + items + variants + addons)
- `GET discovery/search?q=` (grouped restaurants + dishes; biriyani/biryani, momo/momos synonyms)
- `GET discovery/banners` · `GET discovery/categories` (server-driven)
- `GET cart` · `POST cart/items` (single-restaurant enforced, `replace:true` to switch)
- `PATCH|DELETE cart/items/[id]` · `POST cart/quote {couponCode?, tipPaise?}`
  (server totals incl. packaging, delivery fee, platform fee, GST; 5-min quote expiry)
- Addresses: `GET|POST addresses`, `PATCH|DELETE addresses/[id]`
  (first/`isDefault` address becomes default, others unset)
- Orders: `POST orders` (COD; cart revalidated — restaurant open/approved,
  items available, snapshot vs current price → `409 PRICE_CHANGED` with
  `details`, min order, coupon per-user + usage limits; idempotency key in
  body or `Idempotency-Key` header replays the same order with 200; inline
  address auto-saved unless `save:false`; cart cleared),
  `GET orders?scope=active|past|all`, `GET orders/[id]`,
  `POST orders/[id]/cancel` (PLACED/RESTAURANT_ACCEPTED only),
  `POST orders/[id]/reorder` (reports unavailable by name),
  `POST orders/[id]/review` (DELIVERED/COMPLETED, once; approved
  immediately so ratings update — admin moderation UI still pending,
  `isApproved` flag exists; order → COMPLETED)
- Notifications: `GET notifications`, `POST notifications/[id]/read`,
  `POST notifications/read-all` (in-app only; push/FCM awaiting credentials)
- Partner (RESTAURANT role, own restaurants): `GET partner/restaurants`,
  `PATCH partner/restaurants/[id] {isOpen}`,
  `GET partner/orders?restaurantId=&scope=`,
  `POST partner/orders/[id]/accept|reject|preparing|ready`,
  `GET partner/menu?restaurantId=`, `PATCH partner/menu/items/[id]`,
  `GET partner/stats`
- Rider (RIDER role, profile auto-created): `GET rider/me`,
  `POST rider/online`, `GET rider/deliveries/available`
  (`409 RIDER_OFFLINE` when offline), `GET rider/deliveries/active`,
  `POST rider/deliveries/[orderId]/accept` (atomic claim),
  `.../picked-up`, `.../delivered {codCollectedPaise}` (earnings +=
  delivery fee + tip, credited once), `POST rider/location {lat,lng,orderId?}`
  (PICKED_UP → ON_THE_WAY), `GET rider/earnings`
- Admin: `POST admin/login` (bcrypt + httpOnly cookie session), `GET admin/stats`,
  `GET admin/otp-outbox`, `POST admin/otp-outbox/[id]/sent`,
  `GET admin/orders?status=`, `GET admin/orders/[id]`, `GET admin/riders`,
  `POST admin/orders/[id]/assign-rider {riderId}` (rider user id),
  `GET admin/users`, `PATCH admin/restaurants/[id] {isOpen}`
- Admin web: `/admin` dashboard (incl. active orders + riders online),
  `/admin/orders` live board (15s auto-refresh, status filters),
  `/admin/orders/[id]` detail + assign-rider form, `/admin/users`,
  `/admin/restaurants` open/close toggle, `/admin/otp`
- ETA is an honest estimate: remaining prep (`avgPrepMinutes`) + haversine
  travel at 25 km/h (restaurant→address, rider→address after pickup);
  20 min fallback when coordinates are missing. No routing provider yet.

## Honest status / awaiting credentials

- **SMS OTP**: no provider yet. Codes are stored hashed (salted SHA-256);
  the plaintext lives briefly in a separate admin-only outbox table so an
  admin can text it manually from `/admin/otp`. It is cleared on
  send/consume and expires in 10 minutes. The OTP request response says
  this plainly (`delivery: "manual_outbox"`). Wire a real SMS provider
  before launch and drop the outbox.
- **Payments**: COD is fully working (order → COD_PENDING → rider collects
  → COD_COLLECTED; short collection stays COD_PENDING with a note).
  UPI/card/Razorpay are **awaiting credentials** — placing a non-COD order
  is rejected with `400 PAYMENT_NOT_CONFIGURED`, never faked.
- **Maps/routing** and **push (FCM)**: not integrated, awaiting
  credentials. Rider location is real (profile + pings, shown to the
  customer); notifications are in-app rows only.
- **Review moderation**: reviews are approved immediately so restaurant /
  rider ratings update visibly; an admin moderation queue is still pending
  (the `isApproved` flag is in the schema for it).

## Layout

- `prisma/schema.prisma` — full-system schema · `prisma/seed.mjs` — demo seed
- `src/lib/` — db, auth (JWT/sessions/roles), otp, cart/quote, discovery,
  orders (DTOs/ETA/transitions/notifications), address, partner, rider,
  errors, money, settings
- `src/app/api/v1/` — API routes · `src/app/admin/` — admin pages
- `scripts/pg.mjs` / `scripts/start-all.sh` — embedded PostgreSQL + app startup
- `scripts/cleanup-test.mjs` — wipe test orders/notifications/pings/
  addresses/carts/sessions/OTPs back to seed state (then re-run `npm run seed`)
