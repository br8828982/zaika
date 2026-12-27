import crypto from "node:crypto";
import { db } from "./db";
import { sha256 } from "./auth";
import { bad, ApiError } from "./errors";

export const OTP_TTL_MS = 10 * 60 * 1000;
export const OTP_COOLDOWN_MS = 30 * 1000;
export const OTP_MAX_ATTEMPTS = 5;
// No SMS provider configured yet: codes go to the admin OTP outbox for manual
// delivery. The challenge row stores only a salted hash; the plaintext lives
// briefly in OtpOutbox (admin-only, cleared on send/consume, expires in 10m).
export async function requestOtp(mobile: string) {
  const last = await db.otpCode.findFirst({ where: { identifier: mobile }, orderBy: { createdAt: "desc" } });
  if (last && Date.now() - last.createdAt.getTime() < OTP_COOLDOWN_MS)
    throw new ApiError(429, "OTP_COOLDOWN", "Please wait 30 seconds before requesting another code");
  let user = await db.user.findUnique({ where: { mobile } });
  if (!user) user = await db.user.create({ data: { mobile, role: "CUSTOMER", name: "" } });
  if (user.isBlocked) throw new ApiError(403, "BLOCKED", "This account is blocked");
  const code = String(crypto.randomInt(0, 1_000_000)).padStart(6, "0");
  const salt = crypto.randomBytes(8).toString("hex");
  const expiresAt = new Date(Date.now() + OTP_TTL_MS);
  const otp = await db.otpCode.create({ data: {
    userId: user.id, identifier: mobile, salt, codeHash: sha256(`${salt}:${mobile}:${code}`), expiresAt,
  }});
  await db.otpOutbox.create({ data: { otpCodeId: otp.id, identifier: mobile, code, expiresAt } });
  return user;
}
export async function verifyOtp(mobile: string, code: string) {
  const otp = await db.otpCode.findFirst({
    where: { identifier: mobile, consumedAt: null }, orderBy: { createdAt: "desc" },
  });
  if (!otp || otp.expiresAt < new Date()) throw bad("OTP_EXPIRED", "Code expired, request a new one");
  if (otp.attempts >= OTP_MAX_ATTEMPTS) throw bad("OTP_LOCKED", "Too many wrong attempts, request a new code");
  const ok = crypto.timingSafeEqual(
    Buffer.from(sha256(`${otp.salt}:${mobile}:${code}`)), Buffer.from(otp.codeHash));
  if (!ok) {
    await db.otpCode.update({ where: { id: otp.id }, data: { attempts: { increment: 1 } } });
    throw bad("OTP_INVALID", "Wrong code");
  }
  await db.otpCode.update({ where: { id: otp.id }, data: { consumedAt: new Date() } });
  await db.otpOutbox.updateMany({ where: { otpCodeId: otp.id }, data: { code: null, status: "sent" } });
  const user = await db.user.findUnique({ where: { mobile } });
  if (!user || user.isBlocked) throw bad("OTP_INVALID", "Account unavailable");
  return user;
}
