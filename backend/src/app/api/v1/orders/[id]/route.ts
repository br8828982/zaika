import { NextResponse } from "next/server";
import { handle, notFound } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getOrderOr404, orderDetail } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const order = await getOrderOr404((await params).id);
    const allowed = order.customerId === user.id || order.riderId === user.id
      || order.restaurant.ownerId === user.id || user.role === "ADMIN";
    if (!allowed) throw notFound("Order");
    return NextResponse.json({ order: orderDetail(order) });
  });
}
