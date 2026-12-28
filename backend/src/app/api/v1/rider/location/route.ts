import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ensureRiderProfile, getOrderOr404, transition } from "@/lib/orders";
import { riderDto } from "@/lib/rider";
export const dynamic = "force-dynamic";
const body = z.object({
  lat: z.number().min(-90).max(90).optional(),
  lng: z.number().min(-180).max(180).optional(),
  latitude: z.number().min(-90).max(90).optional(),
  longitude: z.number().min(-180).max(180).optional(),
  orderId: z.string().min(1).nullish(),
}).refine((b) => (b.lat ?? b.latitude) !== undefined && (b.lng ?? b.longitude) !== undefined,
  { message: "lat and lng are required" });

export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const input = body.parse(await req.json());
    const lat = (input.lat ?? input.latitude)!, lng = (input.lng ?? input.longitude)!;
    const profile = await ensureRiderProfile(user.id);
    let orderStatus: string | null = null;
    await db.$transaction(async (tx) => {
      await tx.riderProfile.update({ where: { id: profile.id }, data: { currentLat: lat, currentLng: lng } });
      await tx.riderLocationPing.create({ data: { riderId: profile.id, orderId: input.orderId ?? null, lat, lng } });
    });
    if (input.orderId) {
      const order = await getOrderOr404(input.orderId).catch(() => null);
      if (order && order.riderId === user.id) {
        orderStatus = order.status;
        if (order.status === "PICKED_UP") {
          await db.$transaction(async (tx) => {
            await transition(tx, order, "ON_THE_WAY", {
              actorId: user.id, notifyUserIds: [order.customerId], note: "Rider is on the way",
            });
            await tx.delivery.updateMany({ where: { orderId: order.id }, data: { status: "ON_THE_WAY" } });
          });
          orderStatus = "ON_THE_WAY";
        }
      }
    }
    return NextResponse.json({ ok: true, rider: await riderDto(user), orderStatus });
  });
}
