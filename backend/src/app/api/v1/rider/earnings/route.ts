import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ensureRiderProfile, istDayStart } from "@/lib/orders";
export const dynamic = "force-dynamic";
// Rider earning per delivery = delivery fee + customer tip (credited on delivery).
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const profile = await ensureRiderProfile(user.id);
    const delivered = await db.order.findMany({
      where: { riderId: user.id, status: { in: ["DELIVERED", "COMPLETED"] }, deliveredAt: { not: null } },
      orderBy: { deliveredAt: "desc" }, take: 100,
      select: { id: true, orderNumber: true, deliveryFeePaise: true, tipPaise: true, deliveredAt: true },
    });
    const today = istDayStart();
    return NextResponse.json({
      earningsPaise: profile.earningsPaise,
      deliveredCount: delivered.length,
      todayEarningsPaise: delivered
        .filter((o) => o.deliveredAt && o.deliveredAt >= today)
        .reduce((s, o) => s + o.deliveryFeePaise + o.tipPaise, 0),
      recent: delivered.slice(0, 10).map((o) => ({
        orderId: o.id, orderNumber: o.orderNumber,
        amountPaise: o.deliveryFeePaise + o.tipPaise, deliveredAt: o.deliveredAt,
      })),
    });
  });
}
