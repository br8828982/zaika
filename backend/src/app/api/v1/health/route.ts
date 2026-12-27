import { NextResponse } from "next/server";
import { db } from "@/lib/db";
export const dynamic = "force-dynamic";
export async function GET() {
  let database = "ok";
  try { await db.$queryRaw`SELECT 1`; } catch { database = "down"; }
  return NextResponse.json({ status: database === "ok" ? "ok" : "degraded", service: "zaika-backend", database, time: new Date().toISOString() }, { status: database === "ok" ? 200 : 503 });
}
