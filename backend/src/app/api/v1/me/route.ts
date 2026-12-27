import { NextResponse } from "next/server";
import { handle } from "@/lib/errors";
import { requireUser, publicUser } from "@/lib/auth";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => NextResponse.json({ user: publicUser(await requireUser(req)) }));
}
