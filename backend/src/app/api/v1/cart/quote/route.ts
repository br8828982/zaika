import { NextResponse } from "next/server";
import { z } from "zod";
import { handle } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { quoteCart } from "@/lib/cart";
const body = z.object({
  couponCode: z.string().trim().min(1).max(30).optional(),
  tipPaise: z.number().int().min(0).max(100000).default(0),
});
export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const { couponCode, tipPaise } = body.parse(await req.json().catch(() => ({})));
    return NextResponse.json({ quote: await quoteCart(user.id, couponCode, tipPaise) });
  });
}
