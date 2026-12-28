import { NextResponse } from "next/server";
import { handle } from "@/lib/errors";
import { requireRole } from "@/lib/auth";
import { riderDto } from "@/lib/rider";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => NextResponse.json({ rider: await riderDto(await requireRole(req, "RIDER")) }));
}
