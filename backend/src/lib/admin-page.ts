import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { db } from "./db";
import { sha256 } from "./auth";
export async function requireAdminPage() {
  const token = (await cookies()).get("zaika_admin")?.value;
  if (token) {
    const s = await db.session.findUnique({ where: { refreshTokenHash: sha256(token) }, include: { user: true } });
    if (s && !s.revokedAt && s.expiresAt > new Date() && s.user.role === "ADMIN") return s.user;
  }
  redirect("/admin/login");
}
