import { ensureRiderProfile } from "./orders";
import type { User } from "@/generated/prisma/client";
export async function riderDto(user: User) {
  const p = await ensureRiderProfile(user.id);
  return {
    id: user.id, name: user.name, mobile: user.mobile,
    vehicleType: p.vehicleType, vehicleNumber: p.vehicleNumber,
    isOnline: p.isOnline, currentLat: p.currentLat, currentLng: p.currentLng,
    ratingAvg: p.ratingAvg, earningsPaise: p.earningsPaise,
  };
}
