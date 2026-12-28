import { db } from "./db";
import { forbidden } from "./errors";
// Partner = RESTAURANT role user who owns the restaurant(s).
export async function ownedRestaurants(ownerId: string) {
  return db.restaurant.findMany({ where: { ownerId }, orderBy: { name: "asc" } });
}
export async function ownedRestaurant(ownerId: string, restaurantId?: string | null) {
  const rows = await ownedRestaurants(ownerId);
  if (rows.length === 0) throw forbidden("No restaurant is linked to this account");
  if (!restaurantId) return rows[0];
  const found = rows.find((r) => r.id === restaurantId);
  if (!found) throw forbidden("This restaurant is not yours");
  return found;
}
