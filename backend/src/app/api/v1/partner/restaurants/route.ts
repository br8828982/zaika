import { NextResponse } from "next/server";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ownedRestaurants } from "@/lib/partner";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RESTAURANT");
    const rows = await ownedRestaurants(user.id);
    return NextResponse.json({ restaurants: rows.map((r) => ({
      id: r.id, name: r.name, slug: r.slug, isOpen: r.isOpen, area: r.area, city: r.city,
      ratingAvg: r.ratingAvg, ratingCount: r.ratingCount, isDemo: r.isDemo,
    })) });
  });
}
