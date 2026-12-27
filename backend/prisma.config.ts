import { defineConfig } from "prisma/config";
export default defineConfig({
  schema: "prisma/schema.prisma",
  datasource: { url: process.env.DATABASE_URL ?? "postgresql://zaika:zaika_local_pw@127.0.0.1:5436/zaika" },
});
