import Link from "next/link";
import { UtensilsCrossed, ShieldCheck, HeartPulse } from "lucide-react";
export default function Home() {
  return (
    <main className="mx-auto flex min-h-screen max-w-2xl flex-col items-center justify-center gap-6 px-6 text-center">
      <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-[#7f1d2d] text-amber-400">
        <UtensilsCrossed size={32} />
      </div>
      <div>
        <h1 className="text-4xl font-bold text-[#7f1d2d]">Zaika</h1>
        <p className="mt-2 text-stone-600">Food delivery backend — customer, restaurant, rider and admin. API at <code className="rounded bg-stone-200 px-1">/api/v1</code>.</p>
      </div>
      <div className="flex gap-3">
        <Link href="/admin" className="flex items-center gap-2 rounded-xl bg-[#7f1d2d] px-5 py-3 font-medium text-white hover:bg-[#5f1421]">
          <ShieldCheck size={18} /> Admin panel
        </Link>
        <a href="/api/v1/health" className="flex items-center gap-2 rounded-xl border border-stone-300 bg-white px-5 py-3 font-medium hover:bg-stone-50">
          <HeartPulse size={18} /> Health check
        </a>
      </div>
      <p className="text-xs text-stone-500">Stage 1 foundation. SMS OTP, payments, maps and push are awaiting credentials; demo data is labelled.</p>
    </main>
  );
}
