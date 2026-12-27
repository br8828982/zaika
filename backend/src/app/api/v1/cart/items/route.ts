import { NextResponse } from "next/server";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, bad, notFound, ApiError } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { getCart } from "@/lib/cart";
const body = z.object({
  itemId: z.string().min(1),
  variantId: z.string().optional(),
  addonIds: z.array(z.string()).default([]),
  quantity: z.number().int().min(1).max(20).default(1),
  instructions: z.string().max(200).optional(),
  replace: z.boolean().default(false),
});
export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const input = body.parse(await req.json());
    const item = await db.menuItem.findUnique({
      where: { id: input.itemId },
      include: { restaurant: true, variants: true, addonGroups: { include: { addons: true } } },
    });
    if (!item) throw notFound("Dish");
    if (!item.isAvailable || item.restaurant.status !== "APPROVED") throw bad("ITEM_UNAVAILABLE", "This dish is unavailable");
    let unitPricePaise = item.pricePaise;
    if (input.variantId) {
      const v = item.variants.find((x) => x.id === input.variantId);
      if (!v) throw bad("VARIANT_INVALID", "Selected variant is invalid");
      unitPricePaise += v.priceDeltaPaise;
    } else if (item.variants.length > 0) {
      throw bad("VARIANT_REQUIRED", "Please choose a variant");
    }
    const allAddons = item.addonGroups.flatMap((g) => g.addons.map((a) => ({ ...a, group: g })));
    for (const g of item.addonGroups) {
      const chosen = input.addonIds.filter((id) => g.addons.some((a) => a.id === id)).length;
      const min = g.isRequired ? Math.max(g.minSelect, 1) : g.minSelect;
      if (chosen < min || chosen > g.maxSelect)
        throw bad("ADDON_INVALID", `${g.name}: choose between ${min} and ${g.maxSelect}`);
    }
    for (const id of input.addonIds) {
      const a = allAddons.find((x) => x.id === id);
      if (!a) throw bad("ADDON_INVALID", "Selected add-on is invalid");
      unitPricePaise += a.pricePaise;
    }
    // One restaurant per cart.
    const other = await db.cart.findFirst({ where: { userId: user.id, restaurantId: { not: item.restaurantId } }, include: { restaurant: true, items: true } });
    if (other && other.items.length > 0) {
      if (!input.replace)
        throw new ApiError(409, "CART_RESTAURANT_CONFLICT",
          `Your cart has items from ${other.restaurant.name}. Replace them to add from ${item.restaurant.name}?`);
      await db.cart.delete({ where: { id: other.id } });
    }
    const cart = await db.cart.upsert({
      where: { userId_restaurantId: { userId: user.id, restaurantId: item.restaurantId } },
      create: { userId: user.id, restaurantId: item.restaurantId }, update: {},
    });
    const same = await db.cartItem.findFirst({ where: { cartId: cart.id, itemId: item.id, variantId: input.variantId ?? null } });
    const sameAddons = same && [...same.addonIds].sort().join() === [...input.addonIds].sort().join();
    if (same && sameAddons) {
      await db.cartItem.update({ where: { id: same.id }, data: { quantity: Math.min(20, same.quantity + input.quantity), unitPricePaise } });
    } else {
      await db.cartItem.create({ data: {
        cartId: cart.id, itemId: item.id, variantId: input.variantId ?? null,
        addonIds: input.addonIds, quantity: input.quantity, unitPricePaise, instructions: input.instructions,
      }});
    }
    return NextResponse.json({ cart: await getCart(user.id) }, { status: 201 });
  });
}
