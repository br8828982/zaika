import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ensureRiderProfile, getOrderOr404, orderDetail, notify, invalidTransition } from "@/lib/orders";
export const dynamic = "force-dynamic";
const body = z.object({ codCollectedPaise: z.number().int().min(0).max(10000000).nullish() });

export async function POST(req: Request, { params }: { params: Promise<{ orderId: string }> }) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const input = body.parse(await req.json().catch(() => ({})));
    const order = await getOrderOr404((await params).orderId);
    if (order.riderId !== user.id) throw notFound("Delivery");
    if (!["PICKED_UP", "ON_THE_WAY", "NEARBY"].includes(order.status))
      throw invalidTransition(order, "mark delivered");
    const profile = await ensureRiderProfile(user.id);
    const codCollectedPaise = input.codCollectedPaise ?? order.grandTotalPaise;
    const collected = order.paymentMethod === "COD" && codCollectedPaise >= order.grandTotalPaise;
    const earningPaise = order.deliveryFeePaise + order.tipPaise;
    await db.$transaction(async (tx) => {
      // Guarded update so earnings can never be credited twice.
      const r = await tx.order.updateMany({
        where: { id: order.id, riderId: user.id, status: { in: ["PICKED_UP", "ON_THE_WAY", "NEARBY"] } },
        data: {
          status: "DELIVERED", deliveredAt: new Date(),
          paymentStatus: collected ? "COD_COLLECTED" : order.paymentStatus,
        },
      });
      if (r.count === 0) throw invalidTransition(order, "mark delivered");
      await tx.orderStatusEvent.create({ data: {
        orderId: order.id, fromStatus: order.status, toStatus: "DELIVERED", actorId: user.id,
        note: collected
          ? `Delivered. COD collected ₹${(codCollectedPaise / 100).toFixed(0)}.`
          : `Delivered. COD short: collected ₹${(codCollectedPaise / 100).toFixed(0)} of ₹${(order.grandTotalPaise / 100).toFixed(0)} — payment still pending.`,
      } });
      if (collected) await tx.payment.updateMany({
        where: { orderId: order.id, method: "COD" }, data: { status: "COD_COLLECTED" },
      });
      await tx.delivery.upsert({
        where: { orderId: order.id },
        create: { orderId: order.id, riderId: profile.id, status: "DELIVERED", deliveredAt: new Date(), codCollectedPaise },
        update: { status: "DELIVERED", deliveredAt: new Date(), codCollectedPaise },
      });
      await tx.riderProfile.update({ where: { id: profile.id },
        data: { earningsPaise: { increment: earningPaise } } });
      await notify(tx, order.customerId, `Delivered · ${order.orderNumber}`,
        "Your order was delivered. Enjoy your meal!", order.id, "DELIVERED");
    });
    return NextResponse.json({
      delivery: orderDetail(await getOrderOr404(order.id)), earningPaise,
    });
  });
}
