import { db } from "./db";
import { bad, notFound } from "./errors";
import { pricingSettings } from "./settings";

export const cartInclude = {
  restaurant: { select: { id: true, name: true, slug: true, imageUrl: true, isOpen: true, minOrderPaise: true, deliveryFeePaise: true } },
  items: { include: { item: { select: { id: true, name: true, imageUrl: true, vegType: true, isAvailable: true } },
                      variant: { select: { id: true, name: true } } }, orderBy: { createdAt: "asc" as const } },
};
export async function getCart(userId: string) {
  const cart = await db.cart.findFirst({ where: { userId }, include: cartInclude, orderBy: { updatedAt: "desc" } });
  if (!cart) return null;
  return { ...cart, itemsTotalPaise: cart.items.reduce((s, i) => s + i.unitPricePaise * i.quantity, 0),
           itemCount: cart.items.reduce((s, i) => s + i.quantity, 0) };
}
// Server-side quote: prices revalidated from the menu, never trusted from client.
export async function quoteCart(userId: string, couponCode?: string, tipPaise = 0) {
  const cart = await db.cart.findFirst({ where: { userId }, include: { restaurant: true, items: { include: { item: true } } }, orderBy: { updatedAt: "desc" } });
  if (!cart || cart.items.length === 0) throw bad("CART_EMPTY", "Your cart is empty");
  if (!cart.restaurant.isOpen) throw bad("RESTAURANT_CLOSED", "Restaurant is closed right now");
  let itemsTotalPaise = 0;
  for (const line of cart.items) {
    if (!line.item.isAvailable) throw bad("ITEM_UNAVAILABLE", `${line.item.name} is unavailable`);
    itemsTotalPaise += line.unitPricePaise * line.quantity;
  }
  if (itemsTotalPaise < cart.restaurant.minOrderPaise)
    throw bad("MIN_ORDER", `Minimum order is ₹${cart.restaurant.minOrderPaise / 100}`);
  const s = await pricingSettings();
  let discountPaise = 0, deliveryFeePaise = cart.restaurant.deliveryFeePaise, coupon = null;
  if (couponCode) {
    coupon = await db.coupon.findUnique({ where: { code: couponCode.toUpperCase() } });
    const now = new Date();
    if (!coupon || !coupon.isActive || coupon.startsAt > now || coupon.endsAt < now)
      throw bad("COUPON_INVALID", "This coupon is not valid");
    if (coupon.restaurantId && coupon.restaurantId !== cart.restaurantId)
      throw bad("COUPON_INVALID", "This coupon does not apply to this restaurant");
    if (itemsTotalPaise < coupon.minOrderPaise)
      throw bad("COUPON_MIN_ORDER", `Coupon needs a minimum order of ₹${coupon.minOrderPaise / 100}`);
    const used = await db.couponRedemption.count({ where: { couponId: coupon.id, userId } });
    if (used >= coupon.perUserLimit) throw bad("COUPON_USED", "You have already used this coupon");
    if (coupon.usageLimit != null) {
      const totalUsed = await db.couponRedemption.count({ where: { couponId: coupon.id } });
      if (totalUsed >= coupon.usageLimit) throw bad("COUPON_EXHAUSTED", "This coupon has reached its usage limit");
    }
    if (coupon.type === "PERCENT") discountPaise = Math.min(Math.floor(itemsTotalPaise * coupon.value / 100), coupon.maxDiscountPaise ?? Infinity);
    else if (coupon.type === "FLAT") discountPaise = Math.min(coupon.value, itemsTotalPaise);
    else if (coupon.type === "FREE_DELIVERY") deliveryFeePaise = 0;
  }
  const taxPaise = Math.round((itemsTotalPaise - discountPaise) * s.gstPercent / 100);
  const grandTotalPaise = itemsTotalPaise - discountPaise + s.packagingPaise + deliveryFeePaise + s.platformFeePaise + taxPaise + tipPaise;
  return {
    cartId: cart.id, restaurantId: cart.restaurantId, itemsTotalPaise, discountPaise,
    packagingPaise: s.packagingPaise, deliveryFeePaise, platformFeePaise: s.platformFeePaise,
    taxPaise, gstPercent: s.gstPercent, tipPaise, grandTotalPaise,
    coupon: coupon ? { code: coupon.code, title: coupon.title } : null,
    expiresAt: new Date(Date.now() + 5 * 60 * 1000).toISOString(),
  };
}
export { notFound };
