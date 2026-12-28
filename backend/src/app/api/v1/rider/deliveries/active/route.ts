import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { orderInclude, orderDetail } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const order = await db.order.findFirst({
      where: { riderId: user.id, status: { in: ["RIDER_ASSIGNED", "PICKED_UP", "ON_THE_WAY", "NEARBY"] } },
      include: orderInclude, orderBy: { placedAt: "desc" },
    });
    return NextResponse.json({ delivery: order ? orderDetail(order) : null });
  });
}
