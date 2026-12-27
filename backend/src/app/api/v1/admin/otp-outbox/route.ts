import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
export const dynamic = "force-dynamic";
// Admin-only: plaintext codes for manual delivery until SMS provider exists.
export async function GET(req: Request) {
  return handle(async () => {
    await requireAdmin(req);
    const entries = await db.otpOutbox.findMany({
      where: { status: "pending", expiresAt: { gt: new Date() } },
      orderBy: { createdAt: "desc" }, take: 50,
    });
    return NextResponse.json({ entries });
  });
}
