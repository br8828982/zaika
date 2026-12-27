import { NextResponse } from "next/server";
import { z } from "zod";
import bcrypt from "bcryptjs";
import { db } from "@/lib/db";
import { handle, unauthorized } from "@/lib/errors";
import { issueSession, publicUser } from "@/lib/auth";
const body = z.object({ email: z.string().email(), password: z.string().min(1) });
export async function POST(req: Request) {
  return handle(async () => {
    const { email, password } = body.parse(await req.json());
    const user = await db.user.findUnique({ where: { email: email.toLowerCase() } });
    if (!user || user.role !== "ADMIN" || !user.passwordHash || user.isBlocked ||
        !(await bcrypt.compare(password, user.passwordHash)))
      throw unauthorized("Invalid email or password");
    const { accessToken, refreshToken } = await issueSession(user, "admin-web");
    const res = NextResponse.json({ accessToken, user: publicUser(user) });
    res.cookies.set("zaika_admin", refreshToken, {
      httpOnly: true, sameSite: "lax", path: "/", maxAge: 30 * 24 * 3600,
      secure: process.env.NODE_ENV === "production",
    });
    return res;
  });
}
