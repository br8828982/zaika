import { db } from "@/lib/db";
import { requireAdminPage } from "@/lib/admin-page";
import { Store, Users, Receipt, KeyRound, Bike, Flame } from "lucide-react";
export const dynamic = "force-dynamic";
export default async function AdminDashboard() {
  const admin = await requireAdminPage();
  const [restaurants, users, orders, pendingOtps, activeOrders, ridersOnline] = await Promise.all([
    db.restaurant.count(), db.user.count(), db.order.count(),
    db.otpOutbox.count({ where: { status: "pending", expiresAt: { gt: new Date() } } }),
    db.order.count({ where: { status: { in: ["PLACED", "RESTAURANT_ACCEPTED", "PREPARING", "READY_FOR_PICKUP", "RIDER_ASSIGNED", "PICKED_UP", "ON_THE_WAY", "NEARBY"] } } }),
    db.riderProfile.count({ where: { isOnline: true } }),
  ]);
  const cards = [
    { label: "Restaurants", value: restaurants, Icon: Store },
    { label: "Users", value: users, Icon: Users },
    { label: "Orders", value: orders, Icon: Receipt },
    { label: "Pending OTPs", value: pendingOtps, Icon: KeyRound },
    { label: "Active orders", value: activeOrders, Icon: Flame },
    { label: "Riders online", value: ridersOnline, Icon: Bike },
  ];
  return (
    <div>
      <h1 className="text-2xl font-bold">Dashboard</h1>
      <p className="mt-1 text-sm text-stone-500">Signed in as {admin.email}. SMS provider awaiting credentials — OTPs are delivered manually from the outbox.</p>
      <div className="mt-6 grid grid-cols-2 gap-4 md:grid-cols-3">
        {cards.map(({ label, value, Icon }) => (
          <div key={label} className="rounded-2xl border border-stone-200 bg-white p-5 shadow-sm">
            <Icon className="text-[#7f1d2d]" />
            <div className="mt-3 text-3xl font-bold">{value}</div>
            <div className="text-sm text-stone-500">{label}</div>
          </div>
        ))}
      </div>
    </div>
  );
}
