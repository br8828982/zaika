import { db } from "./db";
import { ApiError, bad, notFound } from "./errors";

// Shared order logic: DTO mappers, ETA, status transitions + notifications.
// Money is integer paise; totals are always server-priced (see cart quote).

export const ACTIVE_STATUSES = [
  "PLACED", "RESTAURANT_ACCEPTED", "PREPARING", "READY_FOR_PICKUP",
  "RIDER_ASSIGNED", "PICKED_UP", "ON_THE_WAY", "NEARBY", "SCHEDULED", "PAYMENT_PENDING",
] as const;
export const TERMINAL_STATUSES = [
  "DELIVERED", "COMPLETED", "RESTAURANT_REJECTED", "CANCELLED_BY_CUSTOMER",
  "CANCELLED_BY_RESTAURANT", "CANCELLED_BY_PLATFORM", "DELIVERY_FAILED",
  "PAYMENT_FAILED", "REFUND_INITIATED", "REFUNDED", "DISPUTED",
] as const;

export function scopeWhere(scope: string | null) {
  if (scope === "active") return { status: { in: [...ACTIVE_STATUSES] } };
  if (scope === "past") return { status: { in: [...TERMINAL_STATUSES] } };
  return {};
}

// Start of today in Asia/Kolkata (fixed +05:30, no DST) as a UTC Date.
export function istDayStart(now = new Date()): Date {
  const ist = new Date(now.getTime() + 330 * 60 * 1000);
  ist.setUTCHours(0, 0, 0, 0);
  return new Date(ist.getTime() - 330 * 60 * 1000);
}

export function haversineKm(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const R = 6371, rad = (d: number) => (d * Math.PI) / 180;
  const dLat = rad(lat2 - lat1), dLng = rad(lng2 - lng1);
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(a));
}
const travelMinutes = (km: number) => Math.max(5, Math.round((km / 25) * 60)); // 25 km/h city average

type AnyOrder = Record<string, any>; // eslint-disable-line @typescript-eslint/no-explicit-any

export const orderInclude = {
  restaurant: { select: { id: true, name: true, slug: true, imageUrl: true, area: true, city: true, latitude: true, longitude: true, addressLine: true, avgPrepMinutes: true, ownerId: true, owner: { select: { mobile: true } } } },
  customer: { select: { id: true, name: true, mobile: true } },
  rider: { select: { id: true, name: true, mobile: true, riderProfile: { select: { vehicleType: true, vehicleNumber: true, currentLat: true, currentLng: true, updatedAt: true } } } },
  items: { orderBy: { id: "asc" as const } },
  statusEvents: { orderBy: { createdAt: "asc" as const } },
  coupon: { select: { code: true } },
  review: { select: { foodRating: true, deliveryRating: true, text: true, createdAt: true } },
  delivery: { select: { status: true, codCollectedPaise: true, assignedAt: true, pickedUpAt: true, deliveredAt: true } },
};

export async function getOrderOr404(id: string): Promise<AnyOrder> {
  const order = await db.order.findUnique({ where: { id }, include: orderInclude });
  if (!order) throw notFound("Order");
  return order as AnyOrder;
}

// Honest ETA estimate: remaining prep + haversine travel at 25 km/h.
// No routing provider yet (awaiting credentials), so this is an estimate.
export function etaMinutesFor(o: AnyOrder): number | null {
  if ((TERMINAL_STATUSES as readonly string[]).includes(o.status)) return null;
  const addr = (o.addressSnapshot ?? {}) as AnyOrder;
  const dest = addr.latitude != null && addr.longitude != null ? { lat: addr.latitude, lng: addr.longitude } : null;
  const riderLoc = o.rider?.riderProfile?.currentLat != null
    ? { lat: o.rider.riderProfile.currentLat, lng: o.rider.riderProfile.currentLng } : null;
  const restLoc = o.restaurant.latitude != null ? { lat: o.restaurant.latitude, lng: o.restaurant.longitude } : null;
  const travelFrom = (from: { lat: number; lng: number } | null) =>
    from && dest ? travelMinutes(haversineKm(from.lat, from.lng, dest.lat, dest.lng)) : 20;
  if (["PICKED_UP", "ON_THE_WAY", "NEARBY"].includes(o.status))
    return travelFrom(riderLoc ?? restLoc);
  const elapsedMin = (Date.now() - new Date(o.placedAt).getTime()) / 60000;
  const prepLeft = ["READY_FOR_PICKUP", "RIDER_ASSIGNED"].includes(o.status)
    ? 0 : Math.max(0, Math.round(o.restaurant.avgPrepMinutes - elapsedMin));
  return prepLeft + travelFrom(restLoc);
}

export function orderSummary(o: AnyOrder) {
  return {
    id: o.id, orderNumber: o.orderNumber, status: o.status,
    placedAt: o.placedAt, deliveredAt: o.deliveredAt,
    restaurant: {
      id: o.restaurant.id, name: o.restaurant.name, slug: o.restaurant.slug,
      imageUrl: o.restaurant.imageUrl, area: o.restaurant.area,
      latitude: o.restaurant.latitude, longitude: o.restaurant.longitude,
      addressLine: o.restaurant.addressLine ?? null, mobile: o.restaurant.owner?.mobile ?? null,
    },
    itemsCount: o.items.reduce((s: number, i: AnyOrder) => s + i.quantity, 0),
    itemsSummary: o.items.map((i: AnyOrder) => `${i.quantity} x ${i.nameSnapshot}`).join(", "),
    grandTotalPaise: o.grandTotalPaise,
    paymentMethod: o.paymentMethod, paymentStatus: o.paymentStatus,
    etaMinutes: etaMinutesFor(o),
  };
}

export function orderDetail(o: AnyOrder) {
  const addr = (o.addressSnapshot ?? {}) as AnyOrder;
  const rp = o.rider?.riderProfile;
  return {
    ...orderSummary(o),
    items: o.items.map((i: AnyOrder) => ({
      name: i.nameSnapshot, variant: i.variantSnapshot,
      addons: Array.isArray(i.addonsSnapshot) ? i.addonsSnapshot : [],
      quantity: i.quantity, unitPricePaise: i.unitPricePaise, totalPaise: i.totalPaise,
    })),
    bill: {
      itemsTotalPaise: o.itemsTotalPaise, discountPaise: o.discountPaise,
      packagingPaise: o.packagingPaise, deliveryFeePaise: o.deliveryFeePaise,
      platformFeePaise: o.platformFeePaise, taxPaise: o.taxPaise,
      tipPaise: o.tipPaise, grandTotalPaise: o.grandTotalPaise,
    },
    couponCode: o.coupon?.code ?? null,
    instructions: o.instructions,
    address: {
      label: addr.label ?? "HOME", receiverName: addr.receiverName ?? "",
      receiverMobile: addr.receiverMobile ?? "", flat: addr.flat ?? "",
      building: addr.building ?? null, landmark: addr.landmark ?? null,
      area: addr.area ?? "", city: addr.city ?? "", state: addr.state ?? "",
      pinCode: addr.pinCode ?? "", latitude: addr.latitude ?? null,
      longitude: addr.longitude ?? null, instructions: addr.instructions ?? null,
    },
    customer: { name: o.customer.name, mobile: o.customer.mobile },
    rider: o.rider ? {
      id: o.rider.id, name: o.rider.name, mobile: o.rider.mobile,
      vehicleType: rp?.vehicleType ?? "bike", vehicleNumber: rp?.vehicleNumber ?? null,
      latitude: rp?.currentLat ?? null, longitude: rp?.currentLng ?? null,
      locationUpdatedAt: rp?.updatedAt ?? null,
    } : null,
    events: o.statusEvents.map((e: AnyOrder) => ({ toStatus: e.toStatus, note: e.note, createdAt: e.createdAt })),
    review: o.review ? { foodRating: o.review.foodRating, deliveryRating: o.review.deliveryRating, text: o.review.text } : null,
    codAmountPaise: o.paymentMethod === "COD" && o.paymentStatus !== "COD_COLLECTED" ? o.grandTotalPaise : 0,
  };
}

// In-app notification row (push/FCM awaiting credentials — not claimed).
export async function notify(tx: AnyOrder, userId: string, title: string, body: string, orderId: string, status?: string) {
  await tx.notification.create({
    data: { userId, type: "ORDER", title, body, data: { orderId, ...(status ? { status } : {}) } },
  });
}

const STATUS_COPY: Record<string, [string, string]> = {
  PLACED: ["Order placed", "The restaurant has received your order."],
  RESTAURANT_ACCEPTED: ["Order accepted", "The restaurant accepted your order and will start preparing it."],
  PREPARING: ["Being prepared", "Your food is being prepared."],
  READY_FOR_PICKUP: ["Ready for pickup", "Your order is ready and waiting for a rider."],
  RIDER_ASSIGNED: ["Rider assigned", "A rider has been assigned to your order."],
  PICKED_UP: ["Order picked up", "The rider picked up your order."],
  ON_THE_WAY: ["On the way", "Your order is on the way."],
  NEARBY: ["Rider nearby", "Your rider is nearby."],
  DELIVERED: ["Delivered", "Your order was delivered. Enjoy your meal!"],
  COMPLETED: ["Order completed", "Thanks for ordering with Zaika."],
  RESTAURANT_REJECTED: ["Order rejected", "The restaurant could not accept your order."],
  CANCELLED_BY_CUSTOMER: ["Order cancelled", "The order was cancelled by the customer."],
};

// Transition an order: update status, append event, notify the given users.
// Caller validates the from-status inside the same transaction when racing matters.
export async function transition(
  tx: AnyOrder, order: AnyOrder, toStatus: string,
  opts: { actorId?: string; note?: string; notifyUserIds?: string[]; extraData?: AnyOrder } = {},
) {
  const updated = await tx.order.update({
    where: { id: order.id },
    data: { status: toStatus, ...(opts.extraData ?? {}) },
  });
  await tx.orderStatusEvent.create({
    data: { orderId: order.id, fromStatus: order.status, toStatus, actorId: opts.actorId, note: opts.note },
  });
  const [title, body] = STATUS_COPY[toStatus] ?? ["Order update", `Order ${order.orderNumber} is now ${toStatus}.`];
  for (const uid of [...new Set(opts.notifyUserIds ?? [])]) {
    if (uid) await notify(tx, uid, `${title} · ${order.orderNumber}`, opts.note ? `${body} ${opts.note}` : body, order.id, toStatus);
  }
  return updated;
}

export function invalidTransition(order: AnyOrder, action: string): ApiError {
  return new ApiError(409, "INVALID_STATUS", `Cannot ${action} an order in status ${order.status}`);
}

// Assign a rider (user id) to an order — shared by admin API + admin web.
// Returns the fresh order detail row.
export async function assignRider(orderId: string, riderUserId: string, actorId?: string) {
  const order = await getOrderOr404(orderId);
  if (!["PLACED", "RESTAURANT_ACCEPTED", "PREPARING", "READY_FOR_PICKUP", "RIDER_ASSIGNED"].includes(order.status))
    throw invalidTransition(order, "assign a rider to");
  const riderUser = await db.user.findUnique({ where: { id: riderUserId } });
  if (!riderUser || riderUser.role !== "RIDER") throw bad("RIDER_INVALID", "Selected user is not a rider");
  const profile = await db.riderProfile.upsert({
    where: { userId: riderUser.id }, create: { userId: riderUser.id }, update: {},
  });
  await db.$transaction(async (tx) => {
    await tx.delivery.upsert({
      where: { orderId },
      create: { orderId, riderId: profile.id, status: "ASSIGNED" },
      update: { riderId: profile.id, status: "ASSIGNED", assignedAt: new Date() },
    });
    await transition(tx, order, "RIDER_ASSIGNED", {
      actorId, note: `Rider ${riderUser.name || riderUser.mobile} assigned by admin`,
      notifyUserIds: [order.customerId, riderUser.id],
      extraData: { riderId: riderUser.id },
    });
  });
  return getOrderOr404(orderId);
}

export async function ensureRiderProfile(userId: string) {
  return db.riderProfile.upsert({ where: { userId }, create: { userId }, update: {} });
}
