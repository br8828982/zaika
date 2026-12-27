"use client";
import { useState } from "react";
import { useRouter } from "next/navigation";
export default function AdminLogin() {
  const router = useRouter();
  const [email, setEmail] = useState(""), [password, setPassword] = useState(""), [error, setError] = useState("");
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setError("");
    const res = await fetch("/api/v1/admin/login", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ email, password }) });
    if (!res.ok) { setError((await res.json()).message ?? "Login failed"); return; }
    router.push("/admin"); router.refresh();
  }
  return (
    <div className="mx-auto mt-16 max-w-sm rounded-2xl border border-stone-200 bg-white p-8 shadow-sm">
      <h1 className="text-2xl font-bold text-[#7f1d2d]">Admin login</h1>
      <form onSubmit={submit} className="mt-6 space-y-4">
        <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email"
          className="w-full rounded-xl border border-stone-300 px-4 py-3 outline-none focus:border-[#7f1d2d]" />
        <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password"
          className="w-full rounded-xl border border-stone-300 px-4 py-3 outline-none focus:border-[#7f1d2d]" />
        {error && <p className="text-sm text-red-600">{error}</p>}
        <button className="w-full rounded-xl bg-[#7f1d2d] py-3 font-medium text-white hover:bg-[#5f1421]">Login</button>
      </form>
    </div>
  );
}
