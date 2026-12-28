import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, notFound, bad } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getOrderOr404 } from "@/lib/orders";
export const dynamic = "force-dynamic";

// Re-add a past order's items at today's prices. Anything gone/unavailable is
// reported by name — never silently substituted.
export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const order = await getOrderOr404((await params).id);
    if (order.customerId !== user.id) throw notFound("Order");
    const restaurant = await db.restaurant.findUnique({ where: { id: order.restaurantId } });
    if (!restaurant || restaurant.status !== "APPROVED")
      throw bad("RESTAURANT_UNAVAILABLE", "This restaurant is not accepting orders");

    const unavailable: string[] = [];
    type Line = { itemId: string; variantId: string | null; addonIds: string[]; quantity: number; unitPricePaise: number };
    const lines: Line[] = [];
    for (const oi of order.items) {
      const item = oi.itemId ? await db.menuItem.findUnique({
        where: { id: oi.itemId },
        include: { variants: true, addonGroups: { include: { addons: true } } },
      }) : null;
      if (!item || !item.isAvailable || item.restaurantId !== order.restaurantId) {
        unavailable.push(oi.nameSnapshot); continue;
      }
      let unitPricePaise = item.pricePaise;
      let variantId: string | null = null;
      if (oi.variantSnapshot) {
        const v = item.variants.find((x) => x.name === oi.variantSnapshot);
        if (!v) { unavailable.push(`${oi.nameSnapshot} (${oi.variantSnapshot})`); continue; }
        variantId = v.id; unitPricePaise += v.priceDeltaPaise;
      } else if (item.variants.length > 0) {
        variantId = item.variants[0].id; unitPricePaise += item.variants[0].priceDeltaPaise;
      }
      const addonIds: string[] = [];
      const allAddons = item.addonGroups.flatMap((g) => g.addons);
      for (const a of (Array.isArray(oi.addonsSnapshot) ? oi.addonsSnapshot : []) as { name: string }[]) {
        const found = allAddons.find((x) => x.name === a.name);
        if (found) { addonIds.push(found.id); unitPricePaise += found.pricePaise; }
        else unavailable.push(`${oi.nameSnapshot} — add-on ${a.name}`);
      }
      lines.push({ itemId: item.id, variantId, addonIds, quantity: oi.quantity, unitPricePaise });
    }
    if (lines.length === 0)
      return NextResponse.json({ addedCount: 0, unavailable, cartRestaurantId: null, replacedCart: false });

    let replacedCart = false;
    const addedCount = await db.$transaction(async (tx) => {
      const others = await tx.cart.findMany({ where: { userId: user.id, restaurantId: { not: order.restaurantId } }, include: { items: true } });
      for (const c of others) if (c.items.length > 0) { replacedCart = true; await tx.cart.delete({ where: { id: c.id } }); }
      const cart = await tx.cart.upsert({
        where: { userId_restaurantId: { userId: user.id, restaurantId: order.restaurantId } },
        create: { userId: user.id, restaurantId: order.restaurantId }, update: {},
      });
      let added = 0;
      for (const l of lines) {
        const same = await tx.cartItem.findFirst({ where: { cartId: cart.id, itemId: l.itemId, variantId: l.variantId } });
        if (same && [...same.addonIds].sort().join() === [...l.addonIds].sort().join()) {
          await tx.cartItem.update({ where: { id: same.id },
            data: { quantity: Math.min(20, same.quantity + l.quantity), unitPricePaise: l.unitPricePaise } });
        } else {
          await tx.cartItem.create({ data: { cartId: cart.id, ...l } });
        }
        added += l.quantity;
      }
      return added;
    });
    return NextResponse.json({ addedCount, unavailable, cartRestaurantId: order.restaurantId, replacedCart });
  });
}
