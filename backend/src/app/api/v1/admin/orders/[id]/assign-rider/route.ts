import { NextResponse } from "next/server";
import { z } from "zod";
import { handle } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
import { assignRider, orderDetail } from "@/lib/orders";
export const dynamic = "force-dynamic";
const body = z.object({ riderId: z.string().min(1) }); // rider USER id
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const admin = await requireAdmin(req);
    const { riderId } = body.parse(await req.json());
    const order = await assignRider((await params).id, riderId, admin.id);
    return NextResponse.json({ order: orderDetail(order) });
  });
}
