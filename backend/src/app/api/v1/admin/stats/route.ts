import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    await requireAdmin(req);
    const [restaurants, users, orders, pendingOtps, riders] = await Promise.all([
      db.restaurant.count(), db.user.count(), db.order.count(),
      db.otpOutbox.count({ where: { status: "pending", expiresAt: { gt: new Date() } } }),
      db.riderProfile.count(),
    ]);
    return NextResponse.json({ restaurants, users, orders, pendingOtps, riders });
  });
}
