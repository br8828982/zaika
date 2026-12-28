import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ownedRestaurants } from "@/lib/partner";
import { orderInclude, orderSummary, orderDetail, scopeWhere } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RESTAURANT");
    const url = new URL(req.url);
    const restaurantId = url.searchParams.get("restaurantId");
    const scope = url.searchParams.get("scope") ?? "all";
    const owned = await ownedRestaurants(user.id);
    const ids = restaurantId ? owned.filter((r) => r.id === restaurantId).map((r) => r.id) : owned.map((r) => r.id);
    const orders = await db.order.findMany({
      where: { restaurantId: { in: ids }, ...scopeWhere(scope) },
      include: orderInclude, orderBy: { placedAt: "desc" }, take: 100,
    });
    return NextResponse.json({ orders: orders.map((o) => {
      const d = orderDetail(o);
      return { ...orderSummary(o), customer: d.customer, address: d.address, items: d.items, bill: d.bill, instructions: d.instructions };
    }) });
  });
}
