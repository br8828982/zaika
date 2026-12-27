# Zaika Backend — Stage 1 Foundation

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
south indian, desserts), 72 items with veg/non-veg/egg marks, variants +
add-on groups on headline dishes, coupons `ZAIKA50` / `FREEDEL`, 3 demo
banners, pricing settings (platform fee ₹5, GST 5%, packaging ₹10).
All demo rows carry `isDemo` / "Demo" labels.

## API (Stage 1)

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
- Admin: `POST admin/login` (bcrypt + httpOnly cookie session), `GET admin/stats`,
  `GET admin/otp-outbox`, `POST admin/otp-outbox/[id]/sent`

## Honest status / awaiting credentials

- **SMS OTP**: no provider yet. Codes are stored hashed (salted SHA-256);
  the plaintext lives briefly in a separate admin-only outbox table so an
  admin can text it manually from `/admin/otp`. It is cleared on
  send/consume and expires in 10 minutes. The OTP request response says
  this plainly (`delivery: "manual_outbox"`). Wire a real SMS provider
  before launch and drop the outbox.
- **Payments** (UPI/card/Razorpay), **maps/routing**, **push (FCM)**:
  schema-ready, not integrated — awaiting credentials. COD is the
  intended day-1 method. ETA is an estimate (prep + 20 min) until routing exists.
- Orders/partner/rider flows are schema-complete but their APIs land in
  later stages; Stage 1 ships auth, discovery, cart/quote and admin basics.

## Layout

- `prisma/schema.prisma` — full-system schema · `prisma/seed.mjs` — demo seed
- `src/lib/` — db, auth (JWT/sessions), otp, cart/quote, discovery, errors, money, settings
- `src/app/api/v1/` — API routes · `src/app/admin/` — admin pages
- `scripts/pg.mjs` / `scripts/start-all.sh` — embedded PostgreSQL + app startup
- `scripts/cleanup-test.mjs` — wipe test carts/sessions/OTPs back to seed state
