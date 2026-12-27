import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const placement = new URL(req.url).searchParams.get("placement");
    const banners = await db.banner.findMany({
      where: { isActive: true, ...(placement ? { placement: placement as never } : {}) },
      orderBy: [{ placement: "asc" }, { sortOrder: "asc" }],
      include: { restaurant: { select: { slug: true, name: true } } },
    });
    return NextResponse.json({ banners });
  });
}
