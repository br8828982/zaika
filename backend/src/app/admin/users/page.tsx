import { db } from "@/lib/db";
import { requireAdminPage } from "@/lib/admin-page";
export const dynamic = "force-dynamic";
export default async function AdminUsers() {
  await requireAdminPage();
  const users = await db.user.findMany({
    orderBy: { createdAt: "asc" }, take: 500,
    include: { _count: { select: { orders: true, restaurants: true } } },
  });
  return (
    <div>
      <h1 className="text-2xl font-bold">Users</h1>
      <div className="mt-6 overflow-x-auto rounded-2xl border border-stone-200 bg-white shadow-sm">
        <table className="w-full text-left text-sm">
          <thead className="bg-stone-50 text-stone-500"><tr>
            <th className="px-5 py-3 font-medium">Name</th><th className="px-5 py-3 font-medium">Mobile</th>
            <th className="px-5 py-3 font-medium">Email</th><th className="px-5 py-3 font-medium">Role</th>
            <th className="px-5 py-3 font-medium">Orders</th><th className="px-5 py-3 font-medium">Joined</th>
          </tr></thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id} className="border-t border-stone-100">
                <td className="px-5 py-3 font-medium">{u.name || "—"}
                  {u.isDemo && <span className="ml-2 rounded bg-amber-100 px-1.5 py-0.5 text-xs font-semibold text-amber-800">DEMO</span>}</td>
                <td className="px-5 py-3">{u.mobile ?? "—"}</td>
                <td className="px-5 py-3">{u.email ?? "—"}</td>
                <td className="px-5 py-3"><span className="rounded-full bg-stone-100 px-2 py-0.5 text-xs font-semibold text-stone-700">{u.role}</span></td>
                <td className="px-5 py-3">{u._count.orders}</td>
                <td className="px-5 py-3 text-stone-500">{u.createdAt.toLocaleDateString("en-IN", { timeZone: "Asia/Kolkata" })}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
