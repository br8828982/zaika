import { NextResponse } from "next/server";
import { z } from "zod";
import { handle } from "@/lib/errors";
import { revokeSession } from "@/lib/auth";
const body = z.object({ refreshToken: z.string().min(10) });
export async function POST(req: Request) {
  return handle(async () => {
    const { refreshToken } = body.parse(await req.json());
    await revokeSession(refreshToken);
    return NextResponse.json({ ok: true });
  });
}
