import { NextResponse } from "next/server";
import { handle } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
import { getOrderOr404, orderDetail } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    await requireAdmin(req);
    return NextResponse.json({ order: orderDetail(await getOrderOr404((await params).id)) });
  });
}
