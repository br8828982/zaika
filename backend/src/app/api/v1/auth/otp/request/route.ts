import { NextResponse } from "next/server";
import { z } from "zod";
import { handle } from "@/lib/errors";
import { requestOtp } from "@/lib/otp";
const body = z.object({ mobile: z.string().regex(/^\+91[6-9]\d{9}$/, "Enter a valid +91 mobile number") });
export async function POST(req: Request) {
  return handle(async () => {
    const { mobile } = body.parse(await req.json());
    await requestOtp(mobile);
    return NextResponse.json({
      sent: true, expiresInSeconds: 600, resendAfterSeconds: 30,
      delivery: "manual_outbox",
      message: "SMS provider awaiting credentials — code is in the admin OTP outbox for manual delivery.",
    });
  });
}
