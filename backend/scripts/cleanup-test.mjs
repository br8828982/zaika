// Remove test data back to the labelled demo seed state, then re-run seed
// (`npm run seed`) to restore demo address / ratings / rider profile.
// Deletes: orders (items/events/payments/reviews/deliveries/redemptions
// cascade), notifications, rider pings, addresses, carts, sessions, OTPs.
// Users and restaurants are kept. Run only when no real orders exist yet.
import { PrismaClient } from "../src/generated/prisma/client.ts";
import { PrismaPg } from "@prisma/adapter-pg";
const db = new PrismaClient({ adapter: new PrismaPg({ connectionString: process.env.DATABASE_URL ?? "postgresql://zaika:zaika_local_pw@127.0.0.1:5436/zaika" }) });
console.log(
  "orders", (await db.order.deleteMany()).count,
  "notifications", (await db.notification.deleteMany()).count,
  "riderPings", (await db.riderLocationPing.deleteMany()).count,
  "addresses", (await db.address.deleteMany()).count,
  "carts", (await db.cart.deleteMany()).count,
  "sessions", (await db.session.deleteMany()).count,
  "otpCodes", (await db.otpCode.deleteMany()).count,
  "auditLogs", (await db.auditLog.deleteMany()).count,
);
await db.riderProfile.updateMany({ data: { isOnline: false, currentLat: null, currentLng: null, earningsPaise: 0 } });
console.log("users", await db.user.count(), "restaurants", await db.restaurant.count(), "items", await db.menuItem.count());
await db.$disconnect();
