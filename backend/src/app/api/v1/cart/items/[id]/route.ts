import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getCart } from "@/lib/cart";
const body = z.object({ quantity: z.number().int().min(0).max(20) });
async function ownedLine(userId: string, id: string) {
  const line = await db.cartItem.findUnique({ where: { id }, include: { cart: true } });
  if (!line || line.cart.userId !== userId) throw notFound("Cart item");
  return line;
}
export async function PATCH(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const { quantity } = body.parse(await req.json());
    const line = await ownedLine(user.id, (await params).id);
    if (quantity === 0) await db.cartItem.delete({ where: { id: line.id } });
    else await db.cartItem.update({ where: { id: line.id }, data: { quantity } });
    return NextResponse.json({ cart: await getCart(user.id) });
  });
}
export async function DELETE(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const line = await ownedLine(user.id, (await params).id);
    await db.cartItem.delete({ where: { id: line.id } });
    return NextResponse.json({ cart: await getCart(user.id) });
  });
}
