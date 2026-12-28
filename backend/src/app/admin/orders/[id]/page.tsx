import Link from "next/link";
import { notFound } from "next/navigation";
import { revalidatePath } from "next/cache";
import { db } from "@/lib/db";
import { requireAdminPage } from "@/lib/admin-page";
import { rupees } from "@/lib/money";
import { getOrderOr404, orderDetail, assignRider } from "@/lib/orders";
export const dynamic = "force-dynamic";

export default async function AdminOrderDetail({ params }: { params: Promise<{ id: string }> }) {
  const admin = await requireAdminPage();
  const { id } = await params;
  const order = await getOrderOr404(id).catch(() => null);
  if (!order) notFound();
  const d = orderDetail(order);
  const riders = await db.user.findMany({
    where: { role: "RIDER" }, include: { riderProfile: true }, orderBy: { createdAt: "asc" },
  });
  async function assign(formData: FormData) {
    "use server";
    const riderId = String(formData.get("riderId") ?? "");
    if (riderId) await assignRider(id, riderId, admin.id);
    revalidatePath(`/admin/orders/${id}`);
    revalidatePath("/admin/orders");
  }
  const billRows: [string, number][] = [
    ["Items total", d.bill.itemsTotalPaise], ["Discount", -d.bill.discountPaise],
    ["Packaging", d.bill.packagingPaise], ["Delivery fee", d.bill.deliveryFeePaise],
    ["Platform fee", d.bill.platformFeePaise], ["Tax (GST)", d.bill.taxPaise],
    ["Tip", d.bill.tipPaise], ["Grand total", d.bill.grandTotalPaise],
  ];
  return (
    <div>
      <Link href="/admin/orders" className="text-sm text-[#7f1d2d] hover:underline">← All orders</Link>
      <h1 className="mt-2 text-2xl font-bold">Order {d.orderNumber}</h1>
      <p className="mt-1 text-sm text-stone-500">
        {d.restaurant.name} · <span className="font-semibold text-amber-800">{d.status.replaceAll("_", " ")}</span>
        {" "}· {d.paymentMethod} / {d.paymentStatus} · placed {new Date(d.placedAt).toLocaleString("en-IN", { timeZone: "Asia/Kolkata" })}
      </p>
      <div className="mt-6 grid gap-4 md:grid-cols-2">
        <section className="rounded-2xl border border-stone-200 bg-white p-5 shadow-sm">
          <h2 className="font-bold">Items</h2>
          <ul className="mt-3 space-y-2 text-sm">
            {d.items.map((i: { name: string; variant: string | null; quantity: number; totalPaise: number; addons: { name: string }[] }, idx: number) => (
              <li key={idx} className="flex justify-between">
                <span>{i.quantity} x {i.name}{i.variant ? ` (${i.variant})` : ""}
                  {i.addons.length > 0 && <span className="block text-xs text-stone-500">+ {i.addons.map((a) => a.name).join(", ")}</span>}</span>
                <span className="font-medium">{rupees(i.totalPaise)}</span>
              </li>
            ))}
          </ul>
          <dl className="mt-4 space-y-1 border-t border-stone-100 pt-3 text-sm">
            {billRows.map(([label, v]) => (
              <div key={label} className={`flex justify-between ${label === "Grand total" ? "font-bold" : "text-stone-600"}`}>
                <dt>{label}</dt><dd>{v < 0 ? `−${rupees(-v)}` : rupees(v)}</dd>
              </div>
            ))}
          </dl>
          {d.couponCode && <p className="mt-2 text-xs text-stone-500">Coupon: {d.couponCode}</p>}
          {d.instructions && <p className="mt-2 text-sm text-stone-600">Instructions: {d.instructions}</p>}
        </section>
        <div className="space-y-4">
          <section className="rounded-2xl border border-stone-200 bg-white p-5 shadow-sm text-sm">
            <h2 className="font-bold">Customer & delivery</h2>
            <p className="mt-2">{d.customer.name} · {d.customer.mobile}</p>
            <p className="mt-1 text-stone-600">
              {d.address.receiverName} ({d.address.receiverMobile})<br />
              {d.address.flat}{d.address.building ? `, ${d.address.building}` : ""}, {d.address.area}, {d.address.city} — {d.address.pinCode}
              {d.address.landmark ? <><br />Landmark: {d.address.landmark}</> : null}
            </p>
            <p className="mt-2">Rider: {d.rider ? `${d.rider.name} · ${d.rider.mobile} · ${d.rider.vehicleType} ${d.rider.vehicleNumber ?? ""}` : "Not assigned"}</p>
            <form action={assign} className="mt-3 flex gap-2">
              <select name="riderId" className="flex-1 rounded-xl border border-stone-300 px-3 py-2" defaultValue="">
                <option value="" disabled>Assign rider…</option>
                {riders.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.name || r.mobile} ({r.mobile}) — {r.riderProfile?.isOnline ? "online" : "offline"}
                  </option>
                ))}
              </select>
              <button className="rounded-xl bg-[#7f1d2d] px-4 py-2 font-medium text-white hover:bg-[#5f1421]">Assign</button>
            </form>
          </section>
          <section className="rounded-2xl border border-stone-200 bg-white p-5 shadow-sm text-sm">
            <h2 className="font-bold">Timeline</h2>
            <ol className="mt-3 space-y-2">
              {d.events.map((e: { toStatus: string; note: string | null; createdAt: string }, idx: number) => (
                <li key={idx} className="flex justify-between gap-4">
                  <span><span className="font-medium">{e.toStatus.replaceAll("_", " ")}</span>
                    {e.note && <span className="block text-xs text-stone-500">{e.note}</span>}</span>
                  <span className="text-xs text-stone-500">{new Date(e.createdAt).toLocaleString("en-IN", { timeZone: "Asia/Kolkata" })}</span>
                </li>
              ))}
            </ol>
            {d.review && <p className="mt-3 border-t border-stone-100 pt-3">Review: food {d.review.foodRating}/5
              {d.review.deliveryRating ? `, delivery ${d.review.deliveryRating}/5` : ""} — {d.review.text}</p>}
          </section>
        </div>
      </div>
    </div>
  );
}
