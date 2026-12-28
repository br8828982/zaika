import { z } from "zod";

// Shared address input (saved addresses + inline checkout address).
export const addressInput = z.object({
  label: z.preprocess(
    (v) => (typeof v === "string" ? v.trim().toUpperCase() : v),
    z.enum(["HOME", "WORK", "OTHER"]).default("HOME"),
  ),
  receiverName: z.string().trim().min(1).max(80),
  receiverMobile: z.string().regex(/^\+91[6-9]\d{9}$/, "Enter a valid +91 mobile number"),
  flat: z.string().trim().min(1).max(120),
  building: z.string().trim().max(120).nullish(),
  landmark: z.string().trim().max(120).nullish(),
  area: z.string().trim().min(1).max(80),
  city: z.string().trim().min(1).max(80),
  state: z.string().trim().min(1).max(80),
  pinCode: z.string().regex(/^\d{6}$/, "Enter a 6-digit PIN code"),
  latitude: z.number().min(-90).max(90).nullish(),
  longitude: z.number().min(-180).max(180).nullish(),
  instructions: z.string().trim().max(300).nullish(),
  isDefault: z.boolean().optional(),
});
export type AddressInput = z.infer<typeof addressInput>;

export const addressData = (a: AddressInput) => ({
  label: a.label, receiverName: a.receiverName, receiverMobile: a.receiverMobile,
  flat: a.flat, building: a.building ?? null, landmark: a.landmark ?? null,
  area: a.area, city: a.city, state: a.state, pinCode: a.pinCode,
  latitude: a.latitude ?? null, longitude: a.longitude ?? null,
  instructions: a.instructions ?? null,
});

export const addressDto = (a: Record<string, any>) => ({ // eslint-disable-line @typescript-eslint/no-explicit-any
  id: a.id, label: a.label, receiverName: a.receiverName, receiverMobile: a.receiverMobile,
  flat: a.flat, building: a.building, landmark: a.landmark, area: a.area, city: a.city,
  state: a.state, pinCode: a.pinCode, latitude: a.latitude, longitude: a.longitude,
  instructions: a.instructions, isDefault: a.isDefault,
});
