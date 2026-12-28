import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    await requireAdmin(req);
    const riders = await db.user.findMany({
      where: { role: "RIDER" }, include: { riderProfile: true }, orderBy: { createdAt: "asc" },
    });
    return NextResponse.json({ riders: riders.map((r) => ({
      userId: r.id, name: r.name, mobile: r.mobile,
      isOnline: r.riderProfile?.isOnline ?? false,
      vehicleType: r.riderProfile?.vehicleType ?? "bike",
      vehicleNumber: r.riderProfile?.vehicleNumber ?? null,
      earningsPaise: r.riderProfile?.earningsPaise ?? 0, isDemo: r.isDemo,
    })) });
  });
}
