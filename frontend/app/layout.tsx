import type { Metadata } from "next";
import { Inter } from "next/font/google";
import "./globals.css";

// Downloaded at build time and served by Next.js itself, not from Google at runtime.
const inter = Inter({ subsets: ["latin"], weight: ["300", "400", "500"], display: "swap" });

export const metadata: Metadata = {
  title: "Job Tracker",
  description: "Your job applications, grouped by company",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body className={inter.className}>
        <div className="backdrop" aria-hidden="true" />
        {children}
      </body>
    </html>
  );
}
