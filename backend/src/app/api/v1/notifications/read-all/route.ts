import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
export const dynamic = "force-dynamic";
export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const r = await db.notification.updateMany({
      where: { userId: user.id, readAt: null }, data: { readAt: new Date() },
    });
    return NextResponse.json({ ok: true, markedRead: r.count });
  });
}
