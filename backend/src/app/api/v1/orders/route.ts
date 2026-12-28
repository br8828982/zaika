import { NextResponse } from "next/server";
import crypto from "node:crypto";
import { z } from "zod";
import { db } from "@/lib/db";
import { handle, bad, notFound, ApiError } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { quoteCart } from "@/lib/cart";
import { addressInput, addressData } from "@/lib/address";
import { orderInclude, orderSummary, orderDetail, scopeWhere, notify } from "@/lib/orders";
export const dynamic = "force-dynamic";

export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const scope = new URL(req.url).searchParams.get("scope") ?? "all";
    const orders = await db.order.findMany({
      where: { customerId: user.id, ...scopeWhere(scope) },
      include: orderInclude, orderBy: { placedAt: "desc" }, take: 100,
    });
    return NextResponse.json({ orders: orders.map(orderSummary) });
  });
}

const body = z.object({
  addressId: z.string().min(1).nullish(),
  address: addressInput.extend({ save: z.boolean().optional() }).nullish(),
  paymentMethod: z.enum(["COD", "UPI", "CARD", "NETBANKING", "WALLET"]).default("COD"),
  couponCode: z.string().trim().min(1).max(30).nullish(),
  tipPaise: z.number().int().min(0).max(100000).nullish(),
  instructions: z.string().trim().max(300).nullish(),
  idempotencyKey: z.string().trim().min(1).max(120).nullish(),
});

export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const input = body.parse(await req.json().catch(() => ({})));
    // COD is real today; online payments await Razorpay/UPI credentials.
    if (input.paymentMethod !== "COD")
      throw bad("PAYMENT_NOT_CONFIGURED",
        `${input.paymentMethod} payments are not configured yet (awaiting payment credentials). Please choose Cash on Delivery.`);
    const idempotencyKey = input.idempotencyKey ?? req.headers.get("idempotency-key")
      ?? `srv-${crypto.randomUUID()}`;

    const existing = await db.order.findUnique({ where: { idempotencyKey }, include: orderInclude });
    if (existing) {
      if (existing.customerId !== user.id)
        throw new ApiError(409, "IDEMPOTENCY_CONFLICT", "This idempotency key was already used");
      return NextResponse.json({ order: orderDetail(existing) }); // replay: 200, no duplicate
    }

    // Resolve delivery address: saved id, or inline (auto-saved unless save:false).
    let snapshot: Record<string, string | number | null>;
    let inlineToSave: ReturnType<typeof addressData> | null = null;
    if (input.addressId) {
      const a = await db.address.findFirst({ where: { id: input.addressId, userId: user.id } });
      if (!a) throw notFound("Address");
      snapshot = { ...addressData({ ...a, building: a.building, landmark: a.landmark, latitude: a.latitude, longitude: a.longitude, instructions: a.instructions }) };
    } else if (input.address) {
      snapshot = { ...addressData(input.address) };
      if (input.address.save !== false) inlineToSave = addressData(input.address);
    } else {
      throw bad("ADDRESS_REQUIRED", "Choose a delivery address");
    }

    const cart = await db.cart.findFirst({
      where: { userId: user.id }, orderBy: { updatedAt: "desc" },
      include: {
        restaurant: true,
        items: { include: { item: { include: { variants: true, addonGroups: { include: { addons: true } } } }, variant: true } },
      },
    });
    if (!cart || cart.items.length === 0) throw bad("CART_EMPTY", "Your cart is empty");
    if (cart.restaurant.status !== "APPROVED")
      throw bad("RESTAURANT_UNAVAILABLE", "This restaurant is not accepting orders");
    if (!cart.restaurant.isOpen) throw bad("RESTAURANT_CLOSED", "Restaurant is closed right now");

    // Revalidate availability + current prices against the cart snapshot.
    const priceChanges: unknown[] = [];
    const lines = cart.items.map((line) => {
      if (!line.item.isAvailable)
        throw new ApiError(409, "ITEM_UNAVAILABLE", `${line.item.name} is unavailable now. Please remove it from your cart.`);
      let current = line.item.pricePaise;
      let variantName: string | null = null;
      if (line.variantId) {
        const v = line.item.variants.find((x) => x.id === line.variantId);
        if (!v) throw new ApiError(409, "ITEM_UNAVAILABLE", `The selected variant of ${line.item.name} is unavailable now.`);
        current += v.priceDeltaPaise; variantName = v.name;
      }
      const allAddons = line.item.addonGroups.flatMap((g) => g.addons);
      const addons = line.addonIds.map((id) => {
        const a = allAddons.find((x) => x.id === id);
        if (!a) throw new ApiError(409, "ITEM_UNAVAILABLE", `A selected add-on for ${line.item.name} is unavailable now.`);
        current += a.pricePaise;
        return { name: a.name, pricePaise: a.pricePaise };
      });
      if (current !== line.unitPricePaise)
        priceChanges.push({
          itemId: line.itemId, name: line.item.name,
          snapshotUnitPricePaise: line.unitPricePaise, currentUnitPricePaise: current,
        });
      return { line, variantName, addons, unitPricePaise: current };
    });
    if (priceChanges.length > 0)
      throw new ApiError(409, "PRICE_CHANGED",
        "Prices changed since you added these items. Please review your cart.", priceChanges);

    // Server-priced bill (min order + coupon validity/per-user/usage limits inside).
    const quote = await quoteCart(user.id, input.couponCode ?? undefined, input.tipPaise ?? 0);
    const coupon = input.couponCode
      ? await db.coupon.findUnique({ where: { code: input.couponCode.toUpperCase() } }) : null;

    const orderNumber = `ZK${Date.now().toString(36).toUpperCase()}${crypto.randomInt(1000, 10000)}`;
    const order = await db.$transaction(async (tx) => {
      if (inlineToSave) {
        const count = await tx.address.count({ where: { userId: user.id } });
        const makeDefault = input.address?.isDefault === true || count === 0;
        if (makeDefault) await tx.address.updateMany({ where: { userId: user.id }, data: { isDefault: false } });
        await tx.address.create({ data: { userId: user.id, ...inlineToSave, isDefault: makeDefault } });
      }
      const created = await tx.order.create({
        data: {
          orderNumber, customerId: user.id, restaurantId: cart.restaurantId,
          status: "PLACED", addressSnapshot: snapshot,
          itemsTotalPaise: quote.itemsTotalPaise, discountPaise: quote.discountPaise,
          packagingPaise: quote.packagingPaise, deliveryFeePaise: quote.deliveryFeePaise,
          platformFeePaise: quote.platformFeePaise, taxPaise: quote.taxPaise,
          tipPaise: quote.tipPaise, grandTotalPaise: quote.grandTotalPaise,
          couponId: coupon?.id, paymentMethod: "COD", paymentStatus: "COD_PENDING",
          idempotencyKey, instructions: input.instructions ?? null,
          items: { create: lines.map(({ line, variantName, addons, unitPricePaise }) => ({
            itemId: line.itemId, nameSnapshot: line.item.name, variantSnapshot: variantName,
            addonsSnapshot: addons, quantity: line.quantity,
            unitPricePaise, totalPaise: unitPricePaise * line.quantity,
          })) },
        },
      });
      await tx.payment.create({ data: {
        orderId: created.id, method: "COD", status: "COD_PENDING", amountPaise: quote.grandTotalPaise,
      } });
      if (coupon) await tx.couponRedemption.create({
        data: { couponId: coupon.id, userId: user.id, orderId: created.id },
      });
      await tx.orderStatusEvent.create({
        data: { orderId: created.id, toStatus: "PLACED", actorId: user.id, note: "Order placed (COD)" },
      });
      await notify(tx, cart.restaurant.ownerId, `New order · ${orderNumber}`,
        `${user.name || "A customer"} placed a COD order of ₹${(quote.grandTotalPaise / 100).toFixed(0)}.`,
        created.id, "PLACED");
      await tx.cart.delete({ where: { id: cart.id } });
      return tx.order.findUniqueOrThrow({ where: { id: created.id }, include: orderInclude });
    });
    return NextResponse.json({ order: orderDetail(order) }, { status: 201 });
  });
}
