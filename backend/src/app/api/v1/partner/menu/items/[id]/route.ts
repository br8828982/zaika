import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, notFound, bad } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
export const dynamic = "force-dynamic";
const body = z.object({
  isAvailable: z.boolean().optional(),
  pricePaise: z.number().int().min(0).max(10000000).optional(),
});
export async function PATCH(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireRole(req, "RESTAURANT");
    const input = body.parse(await req.json());
    if (input.isAvailable === undefined && input.pricePaise === undefined)
      throw bad("VALIDATION", "Nothing to update");
    const item = await db.menuItem.findUnique({
      where: { id: (await params).id }, include: { restaurant: { select: { ownerId: true } } },
    });
    if (!item || item.restaurant.ownerId !== user.id) throw notFound("Dish");
    const updated = await db.menuItem.update({ where: { id: item.id }, data: input });
    return NextResponse.json({ item: {
      id: updated.id, name: updated.name, pricePaise: updated.pricePaise,
      isAvailable: updated.isAvailable, vegType: updated.vegType, imageUrl: updated.imageUrl,
    } });
  });
}
