import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { ensureRiderProfile } from "@/lib/orders";
import { riderDto } from "@/lib/rider";
export const dynamic = "force-dynamic";
const body = z.object({ isOnline: z.boolean() });
export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireRole(req, "RIDER");
    const { isOnline } = body.parse(await req.json());
    const p = await ensureRiderProfile(user.id);
    await db.riderProfile.update({ where: { id: p.id }, data: { isOnline } });
    return NextResponse.json({ rider: await riderDto(user) });
  });
}
