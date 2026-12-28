import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "./db";
import { handle, notFound } from "./errors";
import { requireRole } from "./auth";
import { getOrderOr404, orderDetail, transition, invalidTransition } from "./orders";

const body = z.object({
  prepMinutes: z.number().int().min(1).max(180).nullish(),
  reason: z.string().trim().max(300).nullish(),
});

// Partner order actions. If a rider was assigned early by admin, preparing /
// ready keep status RIDER_ASSIGNED (event still recorded) so pickup can proceed.
export function partnerOrderAction(action: "accept" | "reject" | "preparing" | "ready") {
  return async (req: Request, { params }: { params: Promise<{ id: string }> }) =>
    handle(async () => {
      const user = await requireRole(req, "RESTAURANT");
      const input = body.parse(await req.json().catch(() => ({})));
      const order = await getOrderOr404((await params).id);
      if (order.restaurant.ownerId !== user.id) throw notFound("Order");
      const notifyIds = [order.customerId, ...(order.riderId ? [order.riderId] : [])];
      await db.$transaction(async (tx) => {
        if (action === "accept") {
          if (order.status !== "PLACED") throw invalidTransition(order, "accept");
          await transition(tx, order, "RESTAURANT_ACCEPTED", {
            actorId: user.id, notifyUserIds: notifyIds,
            note: input.prepMinutes ? `Preparation time about ${input.prepMinutes} minutes.` : undefined,
          });
        } else if (action === "reject") {
          if (order.status !== "PLACED") throw invalidTransition(order, "reject");
          await transition(tx, order, "RESTAURANT_REJECTED", {
            actorId: user.id, notifyUserIds: notifyIds,
            note: input.reason ?? "Rejected by restaurant",
          });
        } else if (action === "preparing") {
          if (!["RESTAURANT_ACCEPTED", "RIDER_ASSIGNED"].includes(order.status))
            throw invalidTransition(order, "start preparing");
          const to = order.status === "RIDER_ASSIGNED" ? "RIDER_ASSIGNED" : "PREPARING";
          await transition(tx, order, to, { actorId: user.id, notifyUserIds: notifyIds, note: "Kitchen started preparing" });
        } else {
          if (!["PREPARING", "RESTAURANT_ACCEPTED", "RIDER_ASSIGNED"].includes(order.status))
            throw invalidTransition(order, "mark ready");
          const to = order.status === "RIDER_ASSIGNED" ? "RIDER_ASSIGNED" : "READY_FOR_PICKUP";
          await transition(tx, order, to, { actorId: user.id, notifyUserIds: notifyIds, note: "Food is ready for pickup" });
        }
      });
      return NextResponse.json({ order: orderDetail(await getOrderOr404(order.id)) });
    });
}
