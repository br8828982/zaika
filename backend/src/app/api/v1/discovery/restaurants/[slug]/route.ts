import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { restaurantCard, offerTextByRestaurant } from "@/lib/discovery";
export const dynamic = "force-dynamic";
export async function GET(_req: Request, { params }: { params: Promise<{ slug: string }> }) {
  return handle(async () => {
    const { slug } = await params;
    const r = await db.restaurant.findUnique({
      where: { slug },
      include: { categories: { orderBy: { sortOrder: "asc" }, include: {
        items: { orderBy: [{ isBestseller: "desc" }, { ratingAvg: "desc" }],
                 include: { variants: true, addonGroups: { include: { addons: true } } } },
      }}},
    });
    if (!r || r.status !== "APPROVED") throw notFound("Restaurant");
    const { map, global } = await offerTextByRestaurant();
    return NextResponse.json({
      restaurant: { ...restaurantCard(r, map.get(r.id) ?? global),
        addressLine: r.addressLine, state: r.state, pinCode: r.pinCode,
        fssaiNumber: r.fssaiNumber, openingTime: r.openingTime, closingTime: r.closingTime },
      categories: r.categories,
    });
  });
}
