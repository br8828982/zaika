import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, bad } from "@/lib/errors";
import { requireAdmin } from "@/lib/auth";
import { orderInclude, orderSummary, orderDetail, ACTIVE_STATUSES, TERMINAL_STATUSES } from "@/lib/orders";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    await requireAdmin(req);
    const status = new URL(req.url).searchParams.get("status");
    const valid = [...ACTIVE_STATUSES, ...TERMINAL_STATUSES] as string[];
    if (status && !valid.includes(status)) throw bad("VALIDATION", `Unknown order status ${status}`);
    const orders = await db.order.findMany({
      where: status ? { status: status as never } : {},
      include: orderInclude, orderBy: { placedAt: "desc" }, take: 200,
    });
    return NextResponse.json({ orders: orders.map((o) => {
      const d = orderDetail(o);
      return { ...orderSummary(o), customer: d.customer, address: d.address, rider: d.rider };
    }) });
  });
}
