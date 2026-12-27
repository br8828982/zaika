import { NextResponse } from "next/server";
import { handle } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getCart } from "@/lib/cart";
export const dynamic = "force-dynamic";
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    return NextResponse.json({ cart: await getCart(user.id) });
  });
}
