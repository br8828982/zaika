import { NextResponse } from "next/server";
import { z } from "zod";
import { handle } from "@/lib/errors";
import { rotateSession, publicUser } from "@/lib/auth";
const body = z.object({ refreshToken: z.string().min(10) });
export async function POST(req: Request) {
  return handle(async () => {
    const { refreshToken } = body.parse(await req.json());
    const { user, accessToken, refreshToken: next } = await rotateSession(refreshToken);
    return NextResponse.json({ accessToken, refreshToken: next, user: publicUser(user) });
  });
}
