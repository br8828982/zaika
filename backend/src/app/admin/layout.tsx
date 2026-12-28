import Link from "next/link";
import { LayoutDashboard, KeyRound, Store, UtensilsCrossed, Receipt, Users } from "lucide-react";
export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="min-h-screen">
      <header className="bg-[#7f1d2d] text-white">
        <div className="mx-auto flex max-w-6xl items-center gap-6 px-6 py-4">
          <Link href="/admin" className="flex items-center gap-2 text-xl font-bold">
            <UtensilsCrossed className="text-amber-400" /> Zaika Admin
          </Link>
          <nav className="flex flex-wrap gap-5 text-sm">
            <Link href="/admin" className="flex items-center gap-1.5 hover:text-amber-300"><LayoutDashboard size={16} /> Dashboard</Link>
            <Link href="/admin/otp" className="flex items-center gap-1.5 hover:text-amber-300"><KeyRound size={16} /> OTP Outbox</Link>
            <Link href="/admin/orders" className="flex items-center gap-1.5 hover:text-amber-300"><Receipt size={16} /> Orders</Link>
            <Link href="/admin/restaurants" className="flex items-center gap-1.5 hover:text-amber-300"><Store size={16} /> Restaurants</Link>
            <Link href="/admin/users" className="flex items-center gap-1.5 hover:text-amber-300"><Users size={16} /> Users</Link>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-6 py-8">{children}</main>
    </div>
  );
}
