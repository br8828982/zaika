import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { handle } from "@/lib/errors";
import { requireUser } from "@/lib/auth";
import { addressInput, addressData, addressDto } from "@/lib/address";
export const dynamic = "force-dynamic";

export async function GET(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const addresses = await db.address.findMany({
      where: { userId: user.id }, orderBy: [{ isDefault: "desc" }, { createdAt: "asc" }],
    });
    return NextResponse.json({ addresses: addresses.map(addressDto) });
  });
}

export async function POST(req: Request) {
  return handle(async () => {
    const user = await requireUser(req);
    const input = addressInput.parse(await req.json());
    const count = await db.address.count({ where: { userId: user.id } });
    const makeDefault = input.isDefault === true || count === 0;
    const address = await db.$transaction(async (tx) => {
      if (makeDefault) await tx.address.updateMany({ where: { userId: user.id }, data: { isDefault: false } });
      return tx.address.create({ data: { userId: user.id, ...addressData(input), isDefault: makeDefault } });
    });
    return NextResponse.json({ address: addressDto(address) }, { status: 201 });
  });
}
