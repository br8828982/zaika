import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, ApiError } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ensureRiderProfile, orderInclude, orderSummary, orderDetail } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const profile = await ensureRiderProfile(user.id);
    if (!profile.isOnline)
      throw new ApiError(409, "RIDER_OFFLINE", "Go online to see available deliveries");
    const orders = await db.order.findMany({
      where: { status: "READY_FOR_PICKUP", riderId: null },
      include: orderInclude, orderBy: { placedAt: "asc" }, take: 50,
    });
    return NextResponse.json({ deliveries: orders.map((o) => {
      const d = orderDetail(o);
      return {
        ...orderSummary(o),
        restaurant: { ...orderSummary(o).restaurant, addressLine: o.restaurant.addressLine },
        address: d.address, customer: d.customer, items: d.items, bill: d.bill,
        codAmountPaise: d.codAmountPaise,
      };
    }) });
  });
}
