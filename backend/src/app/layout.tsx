import "./globals.css";
import type { Metadata } from "next";
export const metadata: Metadata = { title: "Zaika — Admin", description: "Zaika food delivery backend and admin panel" };
export default function RootLayout({ children }: { children: React.ReactNode }) {
  return <html lang="en"><body>{children}</body></html>;
}
