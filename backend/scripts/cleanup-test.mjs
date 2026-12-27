// Remove test carts/sessions/OTPs, leaving only the labelled demo seed.
import { PrismaClient } from "../src/generated/prisma/client.ts";
import { PrismaPg } from "@prisma/adapter-pg";
const db = new PrismaClient({ adapter: new PrismaPg({ connectionString: process.env.DATABASE_URL ?? "postgresql://zaika:zaika_local_pw@127.0.0.1:5436/zaika" }) });
console.log("carts", (await db.cart.deleteMany()).count,
  "sessions", (await db.session.deleteMany()).count,
  "otpCodes", (await db.otpCode.deleteMany()).count,
  "auditLogs", (await db.auditLog.deleteMany()).count);
console.log("users", await db.user.count(), "restaurants", await db.restaurant.count(), "items", await db.menuItem.count());
await db.$disconnect();
