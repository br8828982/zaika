import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ownedRestaurants } from "@/lib/partner";
import { ACTIVE_STATUSES, istDayStart } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RESTAURANT");
    const ids = (await ownedRestaurants(user.id)).map((r) => r.id);
    const today = istDayStart();
    const [todayOrders, revenue, activeOrders, totalOrders] = await Promise.all([
      db.order.count({ where: { restaurantId: { in: ids }, placedAt: { gte: today } } }),
      db.order.aggregate({
        where: { restaurantId: { in: ids }, status: { in: ["DELIVERED", "COMPLETED"] }, deliveredAt: { gte: today } },
        _sum: { grandTotalPaise: true },
      }),
      db.order.count({ where: { restaurantId: { in: ids }, status: { in: [...ACTIVE_STATUSES] } } }),
      db.order.count({ where: { restaurantId: { in: ids } } }),
    ]);
    return NextResponse.json({
      todayOrders, todayRevenuePaise: revenue._sum.grandTotalPaise ?? 0, activeOrders, totalOrders,
    });
  });
}
