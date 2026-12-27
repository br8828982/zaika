import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const admin = await requireAdmin(req);
    const { id } = await params;
    const entry = await db.otpOutbox.findUnique({ where: { id } });
    if (!entry) throw notFound("Outbox entry");
    const now = new Date();
    await db.otpOutbox.update({ where: { id }, data: { status: "sent", sentAt: now, code: null } });
    await db.otpCode.update({ where: { id: entry.otpCodeId }, data: { sentAt: now } });
    await db.auditLog.create({ data: { actorId: admin.id, action: "otp.sent", entity: "OtpOutbox", entityId: id } });
    return NextResponse.json({ ok: true });
  });
}
