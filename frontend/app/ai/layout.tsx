import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "Amar Circular AI (beta) | Ask the circulars",
  description: "Ask a question about Bangladesh Bank, BSEC and NBR circulars and get an answer with the page each point comes from.",
  robots: { index: false, follow: true },
  alternates: { canonical: "/ai" },
};

export default function AiLayout({ children }: { children: React.ReactNode }) {
  return children;
}
