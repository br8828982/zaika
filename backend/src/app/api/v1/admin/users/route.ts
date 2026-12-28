import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    await requireAdmin(req);
    const users = await db.user.findMany({ orderBy: { createdAt: "asc" }, take: 500 });
    return NextResponse.json({ users: users.map((u) => ({
      id: u.id, name: u.name, mobile: u.mobile, email: u.email,
      role: u.role, isDemo: u.isDemo, createdAt: u.createdAt,
    })) });
  });
}
