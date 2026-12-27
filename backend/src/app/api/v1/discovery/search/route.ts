import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, bad } from "@/lib/errors";
import { restaurantCard, offerTextByRestaurant } from "@/lib/discovery";
export const dynamic = "force-dynamic";
// Transliteration synonyms so Hindi/Bengali spellings still find dishes.
const SYNONYMS: Record<string, string[]> = {
  biriyani: ["biryani"], biryani: ["biriyani"], momo: ["momos"], momos: ["momo"],
  chowmein: ["noodles"], noodles: ["chowmein"], paratha: ["parotta"], dosa: ["dosai"],
};
export async function GET(req: Request) {
  return handle(async () => {
    const raw = new URL(req.url).searchParams.get("q")?.trim().toLowerCase();
    if (!raw) throw bad("QUERY_REQUIRED", "Search query is required");
    const terms = [raw, ...(SYNONYMS[raw] ?? [])];
    const [restaurants, dishes] = await Promise.all([
      db.restaurant.findMany({ where: { status: "APPROVED", OR: terms.flatMap((t) => [
        { name: { contains: t, mode: "insensitive" as const } }, { cuisines: { has: t } },
      ])}, take: 20 }),
      db.menuItem.findMany({ where: { isAvailable: true, restaurant: { status: "APPROVED" },
        OR: terms.map((t) => ({ name: { contains: t, mode: "insensitive" as const } })) },
        include: { restaurant: { select: { id: true, name: true, slug: true, isOpen: true } } },
        orderBy: { ratingAvg: "desc" }, take: 30 }),
    ]);
    const { map, global } = await offerTextByRestaurant();
    return NextResponse.json({
      query: raw,
      restaurants: restaurants.map((r) => restaurantCard(r, map.get(r.id) ?? global)),
      dishes,
    });
  });
}
