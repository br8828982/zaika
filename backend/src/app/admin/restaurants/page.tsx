import { db } from "@/lib/db";
import { requireAdminPage } from "@/lib/admin-page";
import { rupees } from "@/lib/money";
import { revalidatePath } from "next/cache";
export const dynamic = "force-dynamic";
export default async function AdminRestaurants() {
  await requireAdminPage();
  const rows = await db.restaurant.findMany({ orderBy: { name: "asc" }, include: { _count: { select: { items: true, orders: true } } } });
  async function toggleOpen(formData: FormData) {
    "use server";
    await requireAdminPage();
    const id = String(formData.get("id") ?? "");
    const rest = await db.restaurant.findUnique({ where: { id } });
    if (rest) await db.restaurant.update({ where: { id }, data: { isOpen: !rest.isOpen } });
    revalidatePath("/admin/restaurants");
  }
  return (
    <div>
      <h1 className="text-2xl font-bold">Restaurants</h1>
      <div className="mt-6 overflow-x-auto rounded-2xl border border-stone-200 bg-white shadow-sm">
        <table className="w-full text-left text-sm">
          <thead className="bg-stone-50 text-stone-500"><tr>
            <th className="px-5 py-3 font-medium">Name</th><th className="px-5 py-3 font-medium">Cuisines</th>
            <th className="px-5 py-3 font-medium">Rating</th><th className="px-5 py-3 font-medium">Cost for two</th>
            <th className="px-5 py-3 font-medium">Items</th><th className="px-5 py-3 font-medium">Status</th><th className="px-5 py-3 font-medium">Open / Close</th>
          </tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.id} className="border-t border-stone-100">
                <td className="px-5 py-3 font-medium">{r.name}
                  {r.isDemo && <span className="ml-2 rounded bg-amber-100 px-1.5 py-0.5 text-xs font-semibold text-amber-800">DEMO</span>}
                  <div className="text-xs font-normal text-stone-500">{r.area}, {r.city}</div></td>
                <td className="px-5 py-3">{r.cuisines.join(", ")}</td>
                <td className="px-5 py-3">{r.ratingAvg.toFixed(1)} ({r.ratingCount})</td>
                <td className="px-5 py-3">{rupees(r.costForTwoPaise)}</td>
                <td className="px-5 py-3">{r._count.items}</td>
                <td className="px-5 py-3">
                  <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${r.status === "APPROVED" ? "bg-green-100 text-green-800" : "bg-stone-200 text-stone-600"}`}>{r.status}</span>
                  <span className={`ml-1 rounded-full px-2 py-0.5 text-xs font-semibold ${r.isOpen ? "bg-green-100 text-green-800" : "bg-red-100 text-red-700"}`}>{r.isOpen ? "OPEN" : "CLOSED"}</span>
                </td>
                <td className="px-5 py-3">
                  <form action={toggleOpen}>
                    <input type="hidden" name="id" value={r.id} />
                    <button className={`rounded-xl px-3 py-1.5 text-xs font-semibold text-white ${r.isOpen ? "bg-red-700 hover:bg-red-800" : "bg-green-700 hover:bg-green-800"}`}>
                      {r.isOpen ? "Close" : "Open"}
                    </button>
                  </form>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
