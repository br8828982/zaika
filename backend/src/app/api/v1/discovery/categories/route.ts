import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
export const dynamic = "force-dynamic";
// Server-driven home tiles, derived from live approved restaurants' cuisines.
export async function GET() {
  return handle(async () => {
    const rows = await db.restaurant.findMany({ where: { status: "APPROVED" }, select: { cuisines: true } });
    const counts = new Map<string, number>();
    for (const r of rows) for (const c of r.cuisines) counts.set(c, (counts.get(c) ?? 0) + 1);
    const categories = [...counts.entries()].map(([name, restaurantCount]) => ({ name, restaurantCount }))
      .sort((a, b) => b.restaurantCount - a.restaurantCount || a.name.localeCompare(b.name));
    return NextResponse.json({ categories });
  });
}
