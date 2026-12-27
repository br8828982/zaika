import { NextResponse } from "next/server";
import { z } from "zod";
import { handle } from "@/lib/errors";
import { verifyOtp } from "@/lib/otp";
import { issueSession, publicUser } from "@/lib/auth";
import { db } from "@/lib/db";
const body = z.object({
  mobile: z.string().regex(/^\+91[6-9]\d{9}$/, "Enter a valid +91 mobile number"),
  code: z.string().regex(/^\d{6}$/, "Enter the 6-digit code"),
  name: z.string().trim().min(1).max(80).optional(),
  deviceName: z.string().max(80).optional(),
});
export async function POST(req: Request) {
  return handle(async () => {
    const { mobile, code, name, deviceName } = body.parse(await req.json());
    let user = await verifyOtp(mobile, code);
    if (name && !user.name) user = await db.user.update({ where: { id: user.id }, data: { name } });
    const tokens = await issueSession(user, deviceName);
    return NextResponse.json({ ...tokens, user: publicUser(user) });
  });
}
