"use client";
import { useCallback, useEffect, useState } from "react";
type Entry = { id: string; identifier: string; code: string | null; purpose: string; expiresAt: string; createdAt: string };
export default function OtpOutbox() {
  const [entries, setEntries] = useState<Entry[]>([]), [now, setNow] = useState(Date.now()), [error, setError] = useState("");
  const load = useCallback(async () => {
    const res = await fetch("/api/v1/admin/otp-outbox");
    if (!res.ok) { setError("Admin login required"); return; }
    setEntries((await res.json()).entries);
  }, []);
  useEffect(() => { load(); const t = setInterval(() => { setNow(Date.now()); load(); }, 5000); return () => clearInterval(t); }, [load]);
  async function markSent(id: string) {
    await fetch(`/api/v1/admin/otp-outbox/${id}/sent`, { method: "POST" }); load();
  }
  return (
    <div>
      <h1 className="text-2xl font-bold">OTP Outbox</h1>
      <p className="mt-1 text-sm text-stone-500">SMS provider awaiting credentials. Text the code to the customer manually, then mark sent. Codes expire in 10 minutes and are cleared after sending.</p>
      {error && <p className="mt-4 text-red-600">{error}</p>}
      <div className="mt-6 space-y-3">
        {entries.length === 0 && <p className="rounded-2xl border border-stone-200 bg-white p-6 text-stone-500">No pending codes.</p>}
        {entries.map((e) => {
          const secs = Math.max(0, Math.floor((new Date(e.expiresAt).getTime() - now) / 1000));
          return (
            <div key={e.id} className="flex items-center justify-between rounded-2xl border border-stone-200 bg-white p-5 shadow-sm">
              <div>
                <div className="font-medium">{e.identifier} <span className="text-sm text-stone-500">({e.purpose})</span></div>
                <div className="text-sm text-stone-500">Expires in {Math.floor(secs / 60)}:{String(secs % 60).padStart(2, "0")}</div>
              </div>
              <div className="flex items-center gap-4">
                <span className="rounded-lg bg-amber-100 px-3 py-1 font-mono text-xl font-bold tracking-widest text-[#7f1d2d]">{e.code}</span>
                <button onClick={() => markSent(e.id)} className="rounded-xl bg-[#7f1d2d] px-4 py-2 text-sm font-medium text-white hover:bg-[#5f1421]">Mark sent</button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
