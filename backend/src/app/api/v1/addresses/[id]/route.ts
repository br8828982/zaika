import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle, notFound } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { addressInput, addressDto } from "@/lib/address";
export const dynamic = "force-dynamic";

async function ownAddress(userId: string, id: string) {
  const a = await db.address.findFirst({ where: { id, userId } });
  if (!a) throw notFound("Address");
  return a;
}

export async function PATCH(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const { id } = await params;
    await ownAddress(user.id, id);
    const input = addressInput.partial().parse(await req.json());
    const { isDefault, ...rest } = input;
    const data: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(rest)) if (v !== undefined) data[k] = v;
    const address = await db.$transaction(async (tx) => {
      if (isDefault === true) {
        await tx.address.updateMany({ where: { userId: user.id }, data: { isDefault: false } });
        data.isDefault = true;
      } else if (isDefault === false) data.isDefault = false;
      return tx.address.update({ where: { id }, data });
    });
    return NextResponse.json({ address: addressDto(address) });
  });
}

export async function DELETE(req: Request, { params }: { params: Promise<{ id: string }> }) {
  return handle(async () => {
    const user = await requireUser(req);
    const { id } = await params;
    const existing = await ownAddress(user.id, id);
    await db.$transaction(async (tx) => {
      await tx.address.delete({ where: { id } });
      if (existing.isDefault) {
        const next = await tx.address.findFirst({ where: { userId: user.id }, orderBy: { createdAt: "asc" } });
        if (next) await tx.address.update({ where: { id: next.id }, data: { isDefault: true } });
      }
    });
    return NextResponse.json({ ok: true });
  });
}
