import { PrismaClient } from "@/generated/prisma/client";
import { PrismaPg } from "@prisma/adapter-pg";
// Local VM: embedded PostgreSQL on 5436 (scripts/pg.mjs). Prod: DATABASE_URL.
const adapter = new PrismaPg({ connectionString: process.env.DATABASE_URL ?? "postgresql://zaika:zaika_local_pw@127.0.0.1:5436/zaika" });
const g = globalThis as unknown as { prisma?: PrismaClient };
export const db = g.prisma ?? new PrismaClient({ adapter });
if (process.env.NODE_ENV !== "production") g.prisma = db;
