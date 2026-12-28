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

## Stage 2+3 status (full working loop)

- **Customer:** addresses (Home/Work/Other, default, GPS lat/lng), checkout
  with COD (UPI shown disabled — awaiting Razorpay credentials), idempotent
  order placement, orders list, live tracking screen with a real
  modern vector map (MapLibre + OpenFreeMap liberty/dark styles, no API
  key; OSRM route; bike-icon rider marker rotated by real GPS bearing;
  Google Maps can replace it when a key is provided), status timeline, rider card + call, cancel,
  reorder, rate/review, notifications inbox (push/FCM awaiting credentials).
- **Restaurant partner mode** (role RESTAURANT): live order queue
  (accept/reject/preparing/ready), menu availability + price edit,
  open/closed toggle, today stats.
- **Rider mode** (role RIDER): online toggle, available deliveries,
  accept/picked-up/delivered with COD collection, real device GPS
  (LocationManager, no Play Services) pinged to the backend while the
  rider screen is open — no background tracking, no simulated movement —
  earnings from real delivery fees + tips.
- **Admin web:** live orders board + order detail + manual rider
  assignment, users, restaurant open/close, OTP outbox, dashboard.
- Backend full loop verified live end-to-end (57/57 checks): OTP login →
  cart → quote → COD order → partner accept/preparing/ready → rider
  accept → GPS ping visible to customer → picked up → on the way →
  delivered/COD collected → review → earnings/notifications/admin board.
  Android compile proof is CI (local Gradle blocked on the build VM).

### Phone test script (see map + rider tracking)

Demo logins (OTP codes appear in Admin → OTP outbox, SMS awaiting
credentials): customer `+919999900001`, restaurant owner `+919999900002`,
rider `+919999900003`, admin `admin@zaika.demo` / `zaika-admin-demo`.

1. Install the new APK, set Profile → Server to the backend tunnel URL.
2. Login as customer, add items, Checkout → pick/add address (tap
   "Use current location" for real GPS coords) → Place Order (COD).
3. Logout, login as owner `+919999900002` → Profile → Partner mode →
   Accept → Start preparing → Mark ready.
4. Logout, login as rider `+919999900003` → Profile → Rider mode →
   allow location, go Online → Accept the delivery → Picked up.
   Keep the app open and walk/drive a little — your real GPS is pinged.
5. Logout, login as customer → Orders → Track: the map shows restaurant,
   your address and the moving rider marker with route + timeline.
   (One phone works by switching accounts; two phones show it live.)
6. As rider: Delivered → confirm COD amount. As customer: rate the order.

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
- **Maps:** MapLibre Android SDK + OpenFreeMap vector styles
  (liberty light / dark, matching app theme) + OSRM routing work now
  without a key or billing; Google Maps/Places can replace them later
  when the owner provides a Google API key.
  ETA is an honest estimate (prep + haversine travel).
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
