import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ownedRestaurant } from "@/lib/partner";
export const dynamic = "force-dynamic";
const body = z.object({ isOpen: z.boolean() });
export async function PATCH(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireRole(req, "RESTAURANT");
    const { isOpen } = body.parse(await req.json());
    const rest = await ownedRestaurant(user.id, (await params).id);
    const updated = await db.restaurant.update({ where: { id: rest.id }, data: { isOpen } });
    return NextResponse.json({ restaurant: { id: updated.id, name: updated.name, isOpen: updated.isOpen } });
  });
}
