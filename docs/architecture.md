# Zaika architecture

## System shape

One native Android app with **server-role-gated modes**
(customer / restaurant partner / delivery partner) + **admin web panel**.
One APK, one CI pipeline, one signing identity. Stage 1 ships the
customer shell; partner modes land in Stage 3 on the same app.

```
┌────────────────────────────┐      ┌──────────────────────────────┐
│ Android app (Kotlin/       │      │ Backend (Next.js 15)         │
│ Jetpack Compose, M3)       │─────▶│  /api/v1  REST, Bearer JWT   │
│  Delivery/Search/Orders/   │      │  /admin   web panel (cookie) │
│  Profile, cart, OTP login  │      │  Prisma 7 ──▶ PostgreSQL     │
└────────────────────────────┘      └──────────────────────────────┘
```

## Android

- Kotlin + Jetpack Compose + Material 3, single Activity, Navigation Compose
- Pinned stable trio: AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01,
  Gradle 8.13; minSdk 26, compile/target SDK 35
- MVVM/UDF: one `AppViewModel` exposing a single `StateFlow<UiState>`;
  manual dependency wiring (no DI framework needed at this size)
- Retrofit + OkHttp + kotlinx.serialization; Coil for images;
  DataStore for settings/session/recent searches
- Design system: deep maroon `#7F1D2D` + amber `#F59E0B` (matches admin),
  dark theme first-class + cream light theme, colour/type/spacing/radius
  tokens in `ui/theme/Theme.kt`, reusable components in
  `ui/components/Components.kt` (restaurant cards, veg mark, rating pill,
  ADD/stepper, chips, shimmer skeletons, empty/error states)
- Server URL is configurable in Profile (tunnel testing); production will
  hardcode the HTTPS domain. Cleartext is allowed in the manifest only so
  debug builds can reach local/tunnel backends.

## Backend

- Next.js 15 + React 19 + TypeScript, Prisma 7, PostgreSQL
  (embedded PostgreSQL for local dev: app :3600, DB :5436,
  restart `cd backend && npm run start:all`)
- Money is integer paise everywhere; totals are always server-priced
- Auth: +91 OTP (manual admin outbox until SMS credentials), JWT access
  (15 min) + rotating refresh, device sessions
- Full 4-role schema from day one (users, restaurants, menus, variants,
  add-ons, carts, orders + status events, payments, coupons, reviews,
  riders, deliveries, notifications, banners, audit log, settings)
- Real-time plan: lifecycle-aware polling first (status 5s, rider 10s),
  SSE for partner/admin alerts; WebSocket only if scale proves it

## CI / APK

GitHub Actions (`.github/workflows/android.yml`): JDK 17 + Android SDK 35,
generates the Gradle wrapper in CI (the wrapper jar is binary and cannot
travel through the text-only snapshot push), runs `testDebugUnitTest`,
`lintDebug`, `assembleDebug`, uploads the debug APK artifact.
Stable debug signing via the optional `DEBUG_KEYSTORE_BASE64` secret —
see the root README.
