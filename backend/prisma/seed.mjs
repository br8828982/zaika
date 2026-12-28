// Idempotent demo seed — everything here is clearly labelled demo data
// (isDemo flags / "Demo" in descriptions) and safe to delete before launch.
import { PrismaClient } from "../src/generated/prisma/client.ts";
import { PrismaPg } from "@prisma/adapter-pg";
import bcrypt from "bcryptjs";

const adapter = new PrismaPg({ connectionString: process.env.DATABASE_URL ?? "postgresql://zaika:zaika_local_pw@127.0.0.1:5436/zaika" });
const db = new PrismaClient({ adapter });
const img = (id) => `https://images.unsplash.com/${id}?w=800&q=80&auto=format&fit=crop`;
// Verified live (HTTP 200) Unsplash CDN photo IDs.
const IMG = {
  biryani: img("photo-1563379091339-03b21ab4a4f8"),
  pizza: img("photo-1513104890138-7c749659a591"),
  burger: img("photo-1568901346375-23c9450c58cd"),
  curry: img("photo-1585937421612-70a008356fbe"),
  rolls: img("photo-1626700051175-6818013e1d4f"),
  dosa: img("photo-1630383249896-424e482df921"),
  dessert: img("photo-1551024506-0bccd828d307"),
};

// [name, priceRupees, vegType, bestseller?]
const R = [
  { name: "Demo Biryani House", slug: "demo-biryani-house", cuisines: ["biryani", "mughlai"], image: IMG.biryani, rating: 4.5, ratingCount: 2314, cost: 600, min: 149, fee: 30, prep: 25, area: "Park Street", lat: 22.5535, lng: 88.352,
    cats: { "Biryani": [["Chicken Dum Biryani", 279, "NON_VEG", 1], ["Mutton Biryani", 349, "NON_VEG", 1], ["Egg Biryani", 199, "EGG"], ["Veg Biryani", 179, "VEG"]],
            "Kebabs": [["Chicken Tikka Kebab", 229, "NON_VEG"], ["Paneer Tikka", 219, "VEG"]],
            "Breads & Rice": [["Butter Naan", 49, "VEG"], ["Jeera Rice", 129, "VEG"]],
            "Desserts": [["Gulab Jamun (4 pc)", 99, "VEG"], ["Firni", 89, "VEG"]] } },
  { name: "Demo Pizza Corner", slug: "demo-pizza-corner", cuisines: ["pizza", "italian"], image: IMG.pizza, rating: 4.3, ratingCount: 1876, cost: 800, min: 199, fee: 40, prep: 20, area: "Salt Lake", lat: 22.5867, lng: 88.4172,
    cats: { "Pizzas": [["Margherita Pizza", 249, "VEG", 1], ["Pepperoni Pizza", 449, "NON_VEG", 1], ["Paneer Tikka Pizza", 349, "VEG"], ["BBQ Chicken Pizza", 399, "NON_VEG"]],
            "Sides": [["Garlic Breadsticks", 149, "VEG"], ["Chicken Wings", 249, "NON_VEG"]],
            "Pasta": [["Alfredo Pasta", 279, "VEG"], ["Arrabbiata Pasta", 259, "VEG"]],
            "Desserts": [["Choco Lava Cake", 109, "VEG"]] } },
  { name: "Demo Burger Barn", slug: "demo-burger-barn", cuisines: ["burger", "fast food"], image: IMG.burger, rating: 4.2, ratingCount: 3201, cost: 500, min: 99, fee: 25, prep: 15, area: "New Town", lat: 22.5804, lng: 88.4779,
    cats: { "Burgers": [["Classic Chicken Burger", 149, "NON_VEG", 1], ["Cheese Blast Burger", 199, "VEG", 1], ["Egg Crunch Burger", 119, "EGG"], ["Double Smash Burger", 279, "NON_VEG"]],
            "Fries & Sides": [["Peri Peri Fries", 109, "VEG"], ["Chicken Strips", 179, "NON_VEG"]],
            "Shakes": [["KitKat Shake", 149, "VEG"], ["Cold Coffee", 129, "VEG"]] } },
  { name: "Demo Momo Junction", slug: "demo-momo-junction", cuisines: ["momos", "chinese"], image: IMG.curry, rating: 4.4, ratingCount: 1543, cost: 400, min: 99, fee: 20, prep: 15, area: "Gariahat", lat: 22.5196, lng: 88.3659,
    cats: { "Momos": [["Chicken Steam Momos (8 pc)", 149, "NON_VEG", 1], ["Veg Steam Momos (8 pc)", 119, "VEG", 1], ["Chicken Fried Momos (8 pc)", 169, "NON_VEG"], ["Paneer Momos (8 pc)", 159, "VEG"]],
            "Noodles": [["Hakka Noodles", 169, "VEG"], ["Chicken Chowmein", 189, "NON_VEG"], ["Egg Chowmein", 159, "EGG"]],
            "Soups": [["Sweet Corn Soup", 109, "VEG"], ["Hot & Sour Chicken Soup", 129, "NON_VEG"]] } },
  { name: "Demo Thali Rasoi", slug: "demo-thali-rasoi", cuisines: ["thali", "north indian"], image: IMG.curry, rating: 4.6, ratingCount: 987, cost: 550, min: 149, fee: 0, prep: 20, area: "Behala", lat: 22.4989, lng: 88.3108, pureVeg: true,
    cats: { "Thalis": [["Special Veg Thali", 249, "VEG", 1], ["Deluxe Thali", 329, "VEG", 1], ["Mini Thali", 179, "VEG"]],
            "Main Course": [["Dal Tadka", 169, "VEG"], ["Paneer Butter Masala", 249, "VEG"], ["Mix Veg", 189, "VEG"]],
            "Breads": [["Tawa Roti (2 pc)", 39, "VEG"], ["Butter Naan", 49, "VEG"], ["Lachha Paratha", 59, "VEG"]],
            "Rice": [["Steamed Rice", 99, "VEG"], ["Veg Pulao", 149, "VEG"]] } },
  { name: "Demo Roll Adda", slug: "demo-roll-adda", cuisines: ["rolls", "kathi roll"], image: IMG.rolls, rating: 4.4, ratingCount: 2765, cost: 350, min: 79, fee: 20, prep: 12, area: "Esplanade", lat: 22.5645, lng: 88.3525,
    cats: { "Rolls": [["Chicken Kathi Roll", 129, "NON_VEG", 1], ["Egg Chicken Roll", 149, "EGG", 1], ["Paneer Roll", 119, "VEG"], ["Double Egg Roll", 99, "EGG"]],
            "Combos": [["Roll + Cold Drink Combo", 179, "NON_VEG"], ["2 Roll Combo", 229, "NON_VEG"]],
            "Sides": [["French Fries", 89, "VEG"], ["Chicken Pakora", 159, "NON_VEG"]] } },
  { name: "Demo Dosa Diner", slug: "demo-dosa-diner", cuisines: ["south indian", "dosa"], image: IMG.dosa, rating: 4.5, ratingCount: 1230, cost: 400, min: 99, fee: 25, prep: 18, area: "Lake Town", lat: 22.6019, lng: 88.4019, pureVeg: true,
    cats: { "Dosa": [["Masala Dosa", 149, "VEG", 1], ["Plain Dosa", 109, "VEG"], ["Mysore Masala Dosa", 169, "VEG", 1], ["Cheese Dosa", 189, "VEG"]],
            "Idli & Vada": [["Idli Sambar (4 pc)", 99, "VEG"], ["Medu Vada (2 pc)", 89, "VEG"]],
            "Uttapam": [["Onion Uttapam", 139, "VEG"], ["Tomato Uttapam", 139, "VEG"]],
            "Beverages": [["Filter Coffee", 59, "VEG"]] } },
  { name: "Demo Sweet Tooth", slug: "demo-sweet-tooth", cuisines: ["desserts", "bakery"], image: IMG.dessert, rating: 4.7, ratingCount: 864, cost: 450, min: 99, fee: 30, prep: 10, area: "Ballygunge", lat: 22.5297, lng: 88.3676, pureVeg: true,
    cats: { "Cakes": [["Chocolate Truffle Cake 500g", 549, "VEG", 1], ["Red Velvet Pastry", 129, "VEG", 1]],
            "Indian Sweets": [["Rosogolla (6 pc)", 149, "VEG"], ["Mishti Doi", 79, "VEG"], ["Sandesh (6 pc)", 169, "VEG"]],
            "Ice Cream": [["Kulfi Falooda", 149, "VEG"], ["Brownie with Ice Cream", 199, "VEG"]],
            "Beverages": [["Cold Coffee", 119, "VEG"]] } },
];

async function main() {
  const admin = await db.user.upsert({
    where: { email: "admin@zaika.demo" },
    create: { email: "admin@zaika.demo", name: "Demo Admin", role: "ADMIN", isDemo: true, passwordHash: await bcrypt.hash("zaika-admin-demo", 10) },
    update: { role: "ADMIN", isDemo: true },
  });
  const customer = await db.user.upsert({
    where: { mobile: "+919999900001" },
    create: { mobile: "+919999900001", name: "Demo Customer", role: "CUSTOMER", isDemo: true }, update: { role: "CUSTOMER", isDemo: true },
  });
  const owner = await db.user.upsert({
    where: { mobile: "+919999900002" },
    create: { mobile: "+919999900002", name: "Demo Restaurant Owner", role: "RESTAURANT", isDemo: true, email: "owner@zaika.demo", passwordHash: await bcrypt.hash("zaika-owner-demo", 10) }, update: { role: "RESTAURANT", isDemo: true },
  });
  const riderUser = await db.user.upsert({
    where: { mobile: "+919999900003" },
    create: { mobile: "+919999900003", name: "Demo Rider", role: "RIDER", isDemo: true }, update: { role: "RIDER", isDemo: true },
  });
  await db.riderProfile.upsert({
    where: { userId: riderUser.id },
    create: { userId: riderUser.id, vehicleType: "bike", vehicleNumber: "WB-DEMO-0001", ratingAvg: 4.8, ratingCount: 120 },
    update: { vehicleType: "bike", vehicleNumber: "WB-DEMO-0001", isOnline: false, currentLat: null, currentLng: null, ratingAvg: 4.8, ratingCount: 120, earningsPaise: 0 },
  });

  for (const r of R) {
    const rest = await db.restaurant.upsert({
      where: { slug: r.slug },
      create: {
        ownerId: owner.id, name: r.name, slug: r.slug,
        description: `Demo restaurant — ${r.cuisines.join(", ")} in ${r.area}, Kolkata. Labelled demo data, not a real business.`,
        cuisines: r.cuisines, imageUrl: r.image, ratingAvg: r.rating, ratingCount: r.ratingCount,
        costForTwoPaise: r.cost * 100, minOrderPaise: r.min * 100, deliveryFeePaise: r.fee * 100,
        avgPrepMinutes: r.prep, area: r.area, city: "Kolkata", state: "West Bengal", pinCode: "700001",
        addressLine: `Demo address, ${r.area}`, latitude: r.lat, longitude: r.lng,
        fssaiNumber: "DEMO-FSSAI-0000", isPureVeg: !!r.pureVeg, status: "APPROVED", isOpen: true, isDemo: true,
      },
      update: { ownerId: owner.id, ratingAvg: r.rating, ratingCount: r.ratingCount, status: "APPROVED", isOpen: true, isDemo: true, latitude: r.lat, longitude: r.lng, area: r.area },
    });
    let sort = 0;
    for (const [catName, items] of Object.entries(r.cats)) {
      const cat = await db.menuCategory.upsert({
        where: { restaurantId_name: { restaurantId: rest.id, name: catName } },
        create: { restaurantId: rest.id, name: catName, sortOrder: sort++ }, update: { sortOrder: sort++ },
      });
      for (const [name, price, vegType, best] of items) {
        const existing = await db.menuItem.findFirst({ where: { restaurantId: rest.id, name } });
        const data = {
          categoryId: cat.id, restaurantId: rest.id, name,
          description: `Demo dish from ${r.name}.`, pricePaise: price * 100,
          mrpPaise: Math.round(price * 1.2) * 100, vegType, imageUrl: r.image,
          isAvailable: true, isBestseller: !!best, ratingAvg: 4.0 + ((name.length % 9) / 10),
          ratingCount: 50 + (name.length * 7) % 400, tags: best ? ["bestseller"] : [],
        };
        const item = existing
          ? await db.menuItem.update({ where: { id: existing.id }, data })
          : await db.menuItem.create({ data });
        // Variants + addons on biryani/pizza headline dishes to exercise customisation.
        if (["Chicken Dum Biryani", "Margherita Pizza", "Pepperoni Pizza"].includes(name)) {
          if (!(await db.itemVariant.findFirst({ where: { itemId: item.id } }))) {
            await db.itemVariant.createMany({ data: [
              { itemId: item.id, name: "Regular", priceDeltaPaise: 0 },
              { itemId: item.id, name: name.includes("Pizza") ? "Large" : "Family Pack", priceDeltaPaise: name.includes("Pizza") ? 15000 : 20000 },
            ]});
          }
          if (!(await db.addonGroup.findFirst({ where: { itemId: item.id } }))) {
            const g = await db.addonGroup.create({ data: { itemId: item.id, name: "Add extras", minSelect: 0, maxSelect: 3, isRequired: false } });
            await db.addon.createMany({ data: [
              { groupId: g.id, name: "Extra raita", pricePaise: 3000, vegType: "VEG" },
              { groupId: g.id, name: "Extra cheese", pricePaise: 6000, vegType: "VEG" },
              { groupId: g.id, name: "Boiled egg", pricePaise: 2500, vegType: "EGG" },
            ]});
          }
        }
      }
    }
  }

  // Demo customer's saved address (labelled demo, Park Street Kolkata coords).
  const demoAddr = await db.address.findFirst({ where: { userId: customer.id, flat: "Demo Flat 1" } });
  if (!demoAddr) {
    await db.address.updateMany({ where: { userId: customer.id }, data: { isDefault: false } });
    await db.address.create({ data: {
      userId: customer.id, label: "HOME", receiverName: "Demo Customer", receiverMobile: "+919999900001",
      flat: "Demo Flat 1", building: "Demo Building", landmark: "Near Park Street Metro",
      area: "Park Street", city: "Kolkata", state: "West Bengal", pinCode: "700016",
      latitude: 22.5535, longitude: 88.3520,
      instructions: "Demo address — labelled demo data, not a real home.", isDefault: true,
    } });
  }

  const year = new Date(Date.now() + 365 * 24 * 3600 * 1000);
  await db.coupon.upsert({ where: { code: "ZAIKA50" },
    create: { code: "ZAIKA50", title: "₹50 off above ₹199 (demo)", type: "FLAT", value: 5000, minOrderPaise: 19900, endsAt: year, perUserLimit: 5, isDemo: true },
    update: { endsAt: year, isActive: true } });
  await db.coupon.upsert({ where: { code: "FREEDEL" },
    create: { code: "FREEDEL", title: "Free delivery above ₹149 (demo)", type: "FREE_DELIVERY", value: 0, minOrderPaise: 14900, endsAt: year, perUserLimit: 5, isDemo: true },
    update: { endsAt: year, isActive: true } });

  const banners = [
    ["Demo: ₹50 off with ZAIKA50", "On orders above ₹199", IMG.biryani],
    ["Demo: Free delivery with FREEDEL", "On orders above ₹149", IMG.pizza],
    ["Demo: Biryani fest", "Dum biryani from Demo Biryani House", IMG.burger],
  ];
  for (let i = 0; i < banners.length; i++) {
    const [title, subtitle, imageUrl] = banners[i];
    const existing = await db.banner.findFirst({ where: { title } });
    if (!existing) await db.banner.create({ data: { title, subtitle, imageUrl, placement: "HOME_TOP", sortOrder: i, isDemo: true } });
  }

  for (const [key, value] of Object.entries({ platformFeePaise: 500, gstPercent: 5, packagingPaise: 1000 }))
    await db.setting.upsert({ where: { key }, create: { key, value }, update: {} });

  console.log("Seed done:", {
    admin: admin.email, customer: customer.mobile,
    restaurants: await db.restaurant.count(), items: await db.menuItem.count(),
    coupons: await db.coupon.count(), banners: await db.banner.count(),
  });
}
main().finally(() => db.$disconnect());
