import Link from "next/link";
import { db } from "@/lib/db";
import { requireAdminPage } from "@/lib/admin-page";
import { rupees } from "@/lib/money";
import { ACTIVE_STATUSES } from "@/lib/orders";
import AutoRefresh from "./auto-refresh";
export const dynamic = "force-dynamic";

const FILTERS = ["ALL", "ACTIVE", "PLACED", "PREPARING", "READY_FOR_PICKUP", "RIDER_ASSIGNED", "ON_THE_WAY", "DELIVERED", "COMPLETED", "CANCELLED_BY_CUSTOMER"];

export default async function AdminOrders({ searchParams }: { searchParams: Promise<{ status?: string }> }) {
  await requireAdminPage();
  const status = (await searchParams).status ?? "ACTIVE";
  const where = status === "ALL" ? {}
    : status === "ACTIVE" ? { status: { in: [...ACTIVE_STATUSES] } }
    : { status: status as never };
  const orders = await db.order.findMany({
    where, orderBy: { placedAt: "desc" }, take: 200,
    include: { restaurant: { select: { name: true } }, customer: { select: { name: true, mobile: true } },
               rider: { select: { name: true } } },
  });
  return (
    <div>
      <AutoRefresh seconds={15} />
      <h1 className="text-2xl font-bold">Orders</h1>
      <p className="mt-1 text-sm text-stone-500">Live board — refreshes every 15 seconds. COD only until payment credentials are configured.</p>
      <div className="mt-4 flex flex-wrap gap-2">
        {FILTERS.map((f) => (
          <Link key={f} href={`/admin/orders?status=${f}`}
            className={`rounded-full px-3 py-1 text-xs font-semibold ${status === f ? "bg-[#7f1d2d] text-white" : "bg-white text-stone-600 border border-stone-200 hover:border-[#7f1d2d]"}`}>
            {f.replaceAll("_", " ")}
          </Link>
        ))}
      </div>
      <div className="mt-6 overflow-x-auto rounded-2xl border border-stone-200 bg-white shadow-sm">
        <table className="w-full text-left text-sm">
          <thead className="bg-stone-50 text-stone-500"><tr>
            <th className="px-5 py-3 font-medium">Order</th><th className="px-5 py-3 font-medium">Restaurant</th>
            <th className="px-5 py-3 font-medium">Customer</th><th className="px-5 py-3 font-medium">Total</th>
            <th className="px-5 py-3 font-medium">Status</th><th className="px-5 py-3 font-medium">Rider</th>
            <th className="px-5 py-3 font-medium">Placed</th>
          </tr></thead>
          <tbody>
            {orders.length === 0 && <tr><td colSpan={7} className="px-5 py-8 text-center text-stone-500">No orders in this view.</td></tr>}
            {orders.map((o) => (
              <tr key={o.id} className="border-t border-stone-100">
                <td className="px-5 py-3 font-medium">
                  <Link href={`/admin/orders/${o.id}`} className="text-[#7f1d2d] hover:underline">{o.orderNumber}</Link>
                  <div className="text-xs font-normal text-stone-500">{o.paymentMethod} · {o.paymentStatus}</div></td>
                <td className="px-5 py-3">{o.restaurant.name}</td>
                <td className="px-5 py-3">{o.customer.name || "—"}<div className="text-xs text-stone-500">{o.customer.mobile}</div></td>
                <td className="px-5 py-3 font-medium">{rupees(o.grandTotalPaise)}</td>
                <td className="px-5 py-3"><span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">{o.status.replaceAll("_", " ")}</span></td>
                <td className="px-5 py-3">{o.rider?.name ?? "—"}</td>
                <td className="px-5 py-3 text-stone-500">{o.placedAt.toLocaleString("en-IN", { timeZone: "Asia/Kolkata" })}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
