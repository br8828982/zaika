import crypto from "node:crypto";
import { db } from "./db";
import { unauthorized, forbidden } from "./errors";
import type { User } from "@/generated/prisma/client";

// HS256 JWT implemented with node:crypto (no jose in the shared dependency set).
const secret = () => {
  const s = process.env.JWT_SECRET;
  if (!s && process.env.NODE_ENV === "production") throw new Error("JWT_SECRET is not set");
  return s ?? "zaika-dev-only-secret";
};
const b64url = (b: Buffer | string) => Buffer.from(b).toString("base64url");
export function signAccessToken(user: Pick<User, "id" | "role">): string {
  const now = Math.floor(Date.now() / 1000);
  const head = b64url(JSON.stringify({ alg: "HS256", typ: "JWT" }));
  const body = b64url(JSON.stringify({ sub: user.id, role: user.role, iat: now, exp: now + 15 * 60 }));
  const sig = crypto.createHmac("sha256", secret()).update(`${head}.${body}`).digest("base64url");
  return `${head}.${body}.${sig}`;
}
export function verifyAccessToken(token: string): { sub: string; role: string } | null {
  const parts = token.split(".");
  if (parts.length !== 3) return null;
  const expected = crypto.createHmac("sha256", secret()).update(`${parts[0]}.${parts[1]}`).digest();
  const got = Buffer.from(parts[2], "base64url");
  if (got.length !== expected.length || !crypto.timingSafeEqual(got, expected)) return null;
  try {
    const payload = JSON.parse(Buffer.from(parts[1], "base64url").toString());
    if (!payload.sub || payload.exp < Math.floor(Date.now() / 1000)) return null;
    return payload;
  } catch { return null; }
}
export const sha256 = (s: string) => crypto.createHash("sha256").update(s).digest("hex");

export async function issueSession(user: User, deviceName?: string) {
  const refreshToken = crypto.randomBytes(32).toString("base64url");
  await db.session.create({ data: {
    userId: user.id, refreshTokenHash: sha256(refreshToken), deviceName,
    expiresAt: new Date(Date.now() + 30 * 24 * 3600 * 1000),
  }});
  return { accessToken: signAccessToken(user), refreshToken };
}
export async function rotateSession(refreshToken: string) {
  const session = await db.session.findUnique({ where: { refreshTokenHash: sha256(refreshToken) }, include: { user: true } });
  if (!session || session.revokedAt || session.expiresAt < new Date() || session.user.isBlocked)
    throw unauthorized("Session expired, please login again");
  await db.session.update({ where: { id: session.id }, data: { revokedAt: new Date() } });
  return { user: session.user, ...(await issueSession(session.user, session.deviceName ?? undefined)) };
}
export async function revokeSession(refreshToken: string) {
  await db.session.updateMany({ where: { refreshTokenHash: sha256(refreshToken), revokedAt: null }, data: { revokedAt: new Date() } });
}
export async function requireUser(req: Request): Promise<User> {
  const auth = req.headers.get("authorization") ?? "";
  if (auth.startsWith("Bearer ")) {
    const payload = verifyAccessToken(auth.slice(7));
    if (payload) {
      const user = await db.user.findUnique({ where: { id: payload.sub } });
      if (user && !user.isBlocked) return user;
    }
  }
  throw unauthorized();
}
// Admin: Bearer JWT (API clients) or the httpOnly cookie holding an opaque
// session token whose hash is in Session (admin web panel).
export async function requireAdmin(req: Request): Promise<User> {
  const auth = req.headers.get("authorization") ?? "";
  if (auth.startsWith("Bearer ")) {
    const user = await requireUser(req);
    if (user.role !== "ADMIN") throw forbidden("Admin only");
    return user;
  }
  const cookie = (req.headers.get("cookie") ?? "").split(";").map((c) => c.trim())
    .find((c) => c.startsWith("zaika_admin="))?.slice("zaika_admin=".length);
  if (cookie) {
    const session = await db.session.findUnique({ where: { refreshTokenHash: sha256(decodeURIComponent(cookie)) }, include: { user: true } });
    if (session && !session.revokedAt && session.expiresAt > new Date() && session.user.role === "ADMIN" && !session.user.isBlocked)
      return session.user;
  }
  throw unauthorized("Admin login required");
}
export async function requireRole(req: Request, ...roles: string[]): Promise<User> {
  const user = await requireUser(req);
  if (!roles.includes(user.role)) throw forbidden(`This needs a ${roles.join(" or ")} account`);
  return user;
}
export const publicUser = (u: User) => ({ id: u.id, role: u.role, name: u.name, email: u.email, mobile: u.mobile, isDemo: u.isDemo });
