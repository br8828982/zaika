import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, ApiError, notFound } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ensureRiderProfile, getOrderOr404, orderDetail, notify } from "@/lib/orders";
export const dynamic = "force-dynamic";

// Atomic claim: only one rider can win a READY_FOR_PICKUP, unassigned order.
export async function POST(req: Request, { params }: { params: Promise<{ orderId: string }> }) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const profile = await ensureRiderProfile(user.id);
    if (!profile.isOnline) throw new ApiError(409, "RIDER_OFFLINE", "Go online before accepting a delivery");
    const { orderId } = await params;
    const order = await getOrderOr404(orderId);
    await db.$transaction(async (tx) => {
      const claimed = await tx.order.updateMany({
        where: { id: orderId, riderId: null, status: "READY_FOR_PICKUP" },
        data: { riderId: user.id, status: "RIDER_ASSIGNED" },
      });
      if (claimed.count === 0) {
        const fresh = await tx.order.findUnique({ where: { id: orderId } });
        if (!fresh) throw notFound("Order");
        if (fresh.riderId && fresh.riderId !== user.id)
          throw new ApiError(409, "RIDER_ALREADY_ASSIGNED", "Another rider already accepted this delivery");
        throw new ApiError(409, "INVALID_STATUS", `Cannot accept a delivery in status ${fresh.status}`);
      }
      await tx.delivery.upsert({
        where: { orderId },
        create: { orderId, riderId: profile.id, status: "ACCEPTED" },
        update: { riderId: profile.id, status: "ACCEPTED", assignedAt: new Date() },
      });
      await tx.orderStatusEvent.create({ data: {
        orderId, fromStatus: "READY_FOR_PICKUP", toStatus: "RIDER_ASSIGNED",
        actorId: user.id, note: `Rider ${user.name || user.mobile} accepted the delivery`,
      } });
      for (const uid of [order.customerId, order.restaurant.ownerId])
        await notify(tx, uid, `Rider assigned · ${order.orderNumber}`,
          "A rider accepted your order and will pick it up shortly.", orderId, "RIDER_ASSIGNED");
    });
    return NextResponse.json({ delivery: orderDetail(await getOrderOr404(orderId)) });
  });
}
