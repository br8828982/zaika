import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, notFound, ApiError } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getOrderOr404, transition, invalidTransition } from "@/lib/orders";
export const dynamic = "force-dynamic";
const body = z.object({
  foodRating: z.number().int().min(1).max(5),
  deliveryRating: z.number().int().min(1).max(5).nullish(),
  text: z.string().trim().max(1000).nullish(),
});

// Reviews are approved immediately so the rating updates visibly; admin
// moderation tooling is still pending (schema has isApproved for it).
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const input = body.parse(await req.json());
    const order = await getOrderOr404((await params).id);
    if (order.customerId !== user.id) throw notFound("Order");
    if (!["DELIVERED", "COMPLETED"].includes(order.status)) throw invalidTransition(order, "review");
    if (order.review) throw new ApiError(409, "REVIEW_EXISTS", "You already reviewed this order");

    const review = await db.$transaction(async (tx) => {
      const created = await tx.review.create({ data: {
        orderId: order.id, customerId: user.id, restaurantId: order.restaurantId,
        foodRating: input.foodRating, deliveryRating: input.deliveryRating ?? null,
        text: input.text ?? "", isApproved: true,
      } });
      const rest = await tx.restaurant.findUniqueOrThrow({ where: { id: order.restaurantId } });
      const newCount = rest.ratingCount + 1;
      await tx.restaurant.update({ where: { id: rest.id }, data: {
        ratingCount: newCount,
        ratingAvg: Math.round(((rest.ratingAvg * rest.ratingCount + input.foodRating) / newCount) * 100) / 100,
      } });
      if (input.deliveryRating && order.riderId) {
        const profile = await tx.riderProfile.findUnique({ where: { userId: order.riderId } });
        if (profile) {
          const rc = profile.ratingCount + 1;
          await tx.riderProfile.update({ where: { id: profile.id }, data: {
            ratingCount: rc,
            ratingAvg: Math.round(((profile.ratingAvg * profile.ratingCount + input.deliveryRating) / rc) * 100) / 100,
          } });
        }
      }
      if (order.status !== "COMPLETED")
        await transition(tx, order, "COMPLETED", { actorId: user.id, note: "Customer reviewed the order" });
      return created;
    });
    return NextResponse.json({ review: {
      id: review.id, orderId: review.orderId, foodRating: review.foodRating,
      deliveryRating: review.deliveryRating, text: review.text, createdAt: review.createdAt,
    } }, { status: 201 });
  });
}
