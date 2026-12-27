# Zaika — Food Delivery, Full System

Zaika is an original native-Android food-delivery platform being built in
stages: **customer + restaurant partner + delivery partner + admin**.
Own brand (deep maroon + amber), own code, own copy — standard
food-delivery UX patterns, no other company's assets or branding.

> Working name: a final distinct brand name is still to be confirmed before
> launch (Play Store name availability check pending).

## Repository layout

```
android/    Native app — Kotlin + Jetpack Compose + Material 3 (com.zaika.app)
backend/    Next.js 15 + Prisma 7 + PostgreSQL API + admin web
docs/       Architecture, API contract summary, roadmap
.github/    CI: unit tests + lint + debug APK on every Android change
```

## Stage 1 status (foundation)

- **Backend (built + verified):** full 4-role database schema, OTP auth
  (admin outbox until an SMS provider is connected), discovery / search /
  cart / server-priced quote APIs, admin web (login, dashboard counters,
  OTP outbox, restaurants), clearly labelled demo seed
  (8 demo restaurants, 72 dishes, coupons `ZAIKA50` / `FREEDEL`).
- **Android (this stage):** splash, floating-pill bottom navigation
  (Delivery / Search / Orders / Profile), home wired to the real API
  (location header, rotating search hint, VEG mode, offer banner carousel,
  category tiles, filter/sort chips, recommended restaurant grid),
  grouped search with recent searches, restaurant page with menu sections
  and dish customisation sheet, cart with coupon + rider tip + server
  quote, OTP login, dark theme (first-class) + light theme, in-app
  Server URL setting for phone testing.
- **Not yet (honest):** placing orders / checkout, partner modes, live
  tracking — Stage 2/3. Nothing is faked in the UI; screens say so plainly.

## Run the backend

```bash
cd backend
npm install
cp .env.example .env        # set DATABASE_URL + a long random JWT_SECRET
npm run build
npm run start:all           # embedded PostgreSQL :5436 + app :3600
npm run db:push             # first time: create tables
npm run seed                # labelled demo data (idempotent)
```

Admin: http://127.0.0.1:3600/admin · API: http://127.0.0.1:3600/api/v1

### Demo accounts (labelled demo — delete before launch)

| Role | Login | Password |
|---|---|---|
| Admin | admin@zaika.demo | `zaika-admin-demo` |
| Customer | +919999900001 (OTP via admin outbox) | — |
| Restaurant owner | +919999900002 / owner@zaika.demo | `zaika-owner-demo` |
| Rider | +919999900003 (OTP via admin outbox) | — |

## Get the APK (GitHub Actions)

Local Gradle builds are blocked on the build VM (network permission), so
the APK builds in CI:

1. Push to `main` (or run **Actions → Android APK → Run workflow**).
2. Open the finished run → **Artifacts → zaika-debug-apk** → download and
   install `app-debug.apk` on the phone.
3. In the app, go to **Profile → Server** and paste the backend tunnel URL
   (the default `10.0.2.2:3600` only works in an emulator), then
   **Test connection** → **Save & reload**.

### Stable debug signing (one-time, recommended)

Each CI runner otherwise creates a fresh debug keystore, and Android
refuses to upgrade-install an APK signed with a different key. Fix once:

```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
  -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
base64 -w0 debug.keystore   # copy the output
```

Save it in the repo under **Settings → Secrets and variables → Actions**
as `DEBUG_KEYSTORE_BASE64`. The workflow restores it automatically.
Never commit any keystore. A release keystore (Stage 6) follows the same
pattern with its own secrets, and must be backed up by the owner.

### If the workflow file cannot be pushed by the GitHub App

The Muse GitHub App may lack the **workflows** permission, in which case
pushing `.github/workflows/android.yml` returns 403 while every other file
pushes fine. Fallback (2 minutes, one time):

1. On github.com open the repo → **Add file → Create new file**.
2. Name it exactly `.github/workflows/android.yml`.
3. Paste the contents of that file from this repo and **Commit**.
4. **Actions** tab → **Android APK** → **Run workflow**.

## Awaiting credentials (labelled, never faked)

- **Payments:** UPI / cards via Razorpay — schema-ready, not integrated.
  COD is the intended day-1 method when ordering lands.
- **SMS OTP:** no provider yet; codes go to the admin OTP outbox for
  manual delivery during testing.
- **Maps / Places / routing:** ETA is an estimate (prep + rider leg).
- **Push notifications (FCM):** not integrated yet.

## Roadmap

1. **Foundation** — monorepo, backend schema/auth/seed, Android shell +
   design system, CI APK proven on the phone. *(current)*
2. **Customer core** — addresses, checkout (COD), orders + tracking,
   notifications inbox, reviews.
3. **Partner modes** — restaurant queue/menu/earnings, rider
   assignment/pickup/drop/earnings, admin live board + approvals.
4. **Depth** — multi-cart, scheduled orders, membership, wallet,
   favourites, Hindi/Bengali localisation, invoices, refund tracker.
5. **Credentials-gated** — Razorpay/UPI, SMS OTP, Maps, FCM, each wired
   and live-tested when credentials arrive.
6. **Launch prep** — release signing/AAB, hosting + domain + HTTPS,
   Play listing, privacy/terms, FSSAI/tax compliance.

See `docs/` for architecture and the API contract summary, and
`backend/README.md` for backend details.
