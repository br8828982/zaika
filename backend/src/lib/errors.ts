import { NextResponse } from "next/server";
import { ZodError } from "zod";
export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string, public details?: unknown) { super(message); }
}
export const bad = (code: string, msg: string) => new ApiError(400, code, msg);
export const unauthorized = (msg = "Login required") => new ApiError(401, "UNAUTHORIZED", msg);
export const forbidden = (msg = "Not allowed") => new ApiError(403, "FORBIDDEN", msg);
export const notFound = (what = "Resource") => new ApiError(404, "NOT_FOUND", `${what} not found`);
export function handle(fn: () => Promise<NextResponse>): Promise<NextResponse> {
  return fn().catch((e) => {
    if (e instanceof ApiError) return NextResponse.json(
      { code: e.code, message: e.message, ...(e.details !== undefined ? { details: e.details } : {}) },
      { status: e.status });
    if (e instanceof ZodError) return NextResponse.json({ code: "VALIDATION", message: e.issues[0]?.message ?? "Invalid input" }, { status: 400 });
    console.error(e);
    return NextResponse.json({ code: "INTERNAL", message: "Something went wrong" }, { status: 500 });
  });
}
