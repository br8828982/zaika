import { db } from "./db";
// Pricing knobs live in Setting so admin can change them without a deploy.
export const SETTING_DEFAULTS = { platformFeePaise: 500, gstPercent: 5, packagingPaise: 1000 };
export async function pricingSettings() {
  const rows = await db.setting.findMany({ where: { key: { in: Object.keys(SETTING_DEFAULTS) } } });
  const out = { ...SETTING_DEFAULTS };
  for (const r of rows) if (typeof r.value === "number") (out as Record<string, number>)[r.key] = r.value;
  return out;
}
