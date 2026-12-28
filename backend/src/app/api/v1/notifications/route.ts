import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
export const dynamic = "force-dynamic";

// In-app notifications (push/FCM awaiting credentials).
export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const [notifications, unreadCount] = await Promise.all([
      db.notification.findMany({ where: { userId: user.id }, orderBy: { createdAt: "desc" }, take: 100 }),
      db.notification.count({ where: { userId: user.id, readAt: null } }),
    ]);
    return NextResponse.json({
      notifications: notifications.map((n) => ({
        id: n.id, type: n.type, title: n.title, body: n.body,
        data: n.data, readAt: n.readAt, createdAt: n.createdAt,
      })),
      unreadCount,
    });
  });
}
