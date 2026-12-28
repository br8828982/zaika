import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
export const dynamic = "force-dynamic";
const body = z.object({ isOpen: z.boolean() });
export async function PATCH(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    await requireAdmin(req);
    const { isOpen } = body.parse(await req.json());
    const rest = await db.restaurant.findUnique({ where: { id: (await params).id } });
    if (!rest) throw notFound("Restaurant");
    const updated = await db.restaurant.update({ where: { id: rest.id }, data: { isOpen } });
    return NextResponse.json({ restaurant: { id: updated.id, name: updated.name, isOpen: updated.isOpen } });
  });
}
