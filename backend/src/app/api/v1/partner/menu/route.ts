import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ownedRestaurant } from "@/lib/partner";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RESTAURANT");
    const rest = await ownedRestaurant(user.id, new URL(req.url).searchParams.get("restaurantId"));
    const categories = await db.menuCategory.findMany({
      where: { restaurantId: rest.id }, orderBy: { sortOrder: "asc" },
      include: { items: { orderBy: { name: "asc" } } },
    });
    return NextResponse.json({ categories: categories.map((c) => ({
      id: c.id, name: c.name,
      items: c.items.map((i) => ({
        id: i.id, name: i.name, pricePaise: i.pricePaise,
        isAvailable: i.isAvailable, vegType: i.vegType, imageUrl: i.imageUrl,
      })),
    })) });
  });
}
