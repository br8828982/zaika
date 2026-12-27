import { db } from "./db";
import type { Restaurant } from "@/generated/prisma/client";
// ETA estimate until real distance/routing exists: prep + fixed rider leg.
export const etaMinutes = (r: Pick<Restaurant, "avgPrepMinutes">) => r.avgPrepMinutes + 20;
export async function offerTextByRestaurant() {
  const now = new Date();
  const coupons = await db.coupon.findMany({ where: { isActive: true, startsAt: { lte: now }, endsAt: { gt: now } } });
  const global = coupons.find((c) => !c.restaurantId);
  const map = new Map<string, string>();
  for (const c of coupons) if (c.restaurantId) map.set(c.restaurantId, c.title);
  return { map, global: global?.title ?? null };
}
export function restaurantCard(r: Restaurant, offer: string | null) {
  return {
    id: r.id, name: r.name, slug: r.slug, description: r.description, cuisines: r.cuisines,
    imageUrl: r.imageUrl, ratingAvg: r.ratingAvg, ratingCount: r.ratingCount,
    costForTwoPaise: r.costForTwoPaise, minOrderPaise: r.minOrderPaise,
    deliveryFeePaise: r.deliveryFeePaise, etaMinutes: etaMinutes(r), area: r.area, city: r.city,
    isPureVeg: r.isPureVeg, isOpen: r.isOpen, isDemo: r.isDemo, offerText: offer,
  };
}
