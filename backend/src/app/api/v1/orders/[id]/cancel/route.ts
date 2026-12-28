import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getOrderOr404, orderDetail, notify, invalidTransition } from "@/lib/orders";
export const dynamic = "force-dynamic";
const body = z.object({ reason: z.string().trim().max(300).nullish() });
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const { reason } = body.parse(await req.json().catch(() => ({})));
    const order = await getOrderOr404((await params).id);
    if (order.customerId !== user.id) throw notFound("Order");
    if (!["PLACED", "RESTAURANT_ACCEPTED"].includes(order.status))
      throw invalidTransition(order, "cancel");
    await db.$transaction(async (tx) => {
      const r = await tx.order.updateMany({
        where: { id: order.id, status: { in: ["PLACED", "RESTAURANT_ACCEPTED"] } },
        data: { status: "CANCELLED_BY_CUSTOMER" },
      });
      if (r.count === 0) throw invalidTransition(order, "cancel");
      // Event + notifications recorded manually: the guarded updateMany above
      // already moved the status atomically.
      await tx.orderStatusEvent.create({ data: {
        orderId: order.id, fromStatus: order.status, toStatus: "CANCELLED_BY_CUSTOMER",
        actorId: user.id, note: reason ?? "Cancelled by customer",
      } });
      for (const uid of [order.restaurant.ownerId, order.riderId].filter(Boolean) as string[])
        await notify(tx, uid, `Order cancelled · ${order.orderNumber}`,
          reason ? `The customer cancelled the order: ${reason}` : "The customer cancelled the order.",
          order.id, "CANCELLED_BY_CUSTOMER");
    });
    return NextResponse.json({ order: orderDetail(await getOrderOr404(order.id)) });
  });
}
