import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { getOrderOr404, orderDetail, transition, invalidTransition } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function POST(req: Request, { params }: { params: Promise<{ orderId: string }> }) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const order = await getOrderOr404((await params).orderId);
    if (order.riderId !== user.id) throw notFound("Delivery");
    if (order.status !== "RIDER_ASSIGNED") throw invalidTransition(order, "mark picked up");
    await db.$transaction(async (tx) => {
      await transition(tx, order, "PICKED_UP", {
        actorId: user.id, notifyUserIds: [order.customerId], note: "Rider picked up the order",
      });
      await tx.delivery.updateMany({ where: { orderId: order.id },
        data: { status: "PICKED_UP", pickedUpAt: new Date() } });
    });
    return NextResponse.json({ delivery: orderDetail(await getOrderOr404(order.id)) });
  });
}
