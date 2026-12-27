import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { restaurantCard, offerTextByRestaurant, etaMinutes } from "@/lib/discovery";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const q = new URL(req.url).searchParams;
    const search = q.get("search")?.trim(), cuisine = q.get("cuisine")?.trim();
    const vegOnly = q.get("vegOnly") === "true", sort = q.get("sort") ?? "rating";
    const rows = await db.restaurant.findMany({
      where: {
        status: "APPROVED",
        ...(vegOnly ? { isPureVeg: true } : {}),
        ...(cuisine ? { cuisines: { has: cuisine } } : {}),
        ...(search ? { OR: [
          { name: { contains: search, mode: "insensitive" } },
          { cuisines: { has: search } },
          { items: { some: { name: { contains: search, mode: "insensitive" }, isAvailable: true } } },
        ]} : {}),
      },
    });
    const { map, global } = await offerTextByRestaurant();
    const cards = rows.map((r) => restaurantCard(r, map.get(r.id) ?? global));
    const by: Record<string, (a: typeof cards[0], b: typeof cards[0]) => number> = {
      rating: (a, b) => b.ratingAvg - a.ratingAvg,
      deliveryTime: (a, b) => a.etaMinutes - b.etaMinutes,
      costLow: (a, b) => a.costForTwoPaise - b.costForTwoPaise,
      costHigh: (a, b) => b.costForTwoPaise - a.costForTwoPaise,
    };
    cards.sort(by[sort] ?? by.rating);
    // Open restaurants first within the chosen sort.
    cards.sort((a, b) => Number(b.isOpen) - Number(a.isOpen));
    return NextResponse.json({ restaurants: cards, count: cards.length });
  });
}
