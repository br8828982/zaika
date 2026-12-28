import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
export const dynamic = "force-dynamic";
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const { id } = await params;
    const r = await db.notification.updateMany({
      where: { id, userId: user.id, readAt: null }, data: { readAt: new Date() },
    });
    if (r.count === 0) {
      const exists = await db.notification.findFirst({ where: { id, userId: user.id } });
      if (!exists) throw notFound("Notification");
    }
    return NextResponse.json({ ok: true });
  });
}
