import type { Metadata } from "next";

// The search screen covers every regulator, so its tab names neither one; results are not indexed.
export const metadata: Metadata = {
  title: "Search circulars and directives | Amar Circular",
  robots: { index: false, follow: true },
  alternates: { canonical: "/search" },
};

export default function SearchLayout({ children }: { children: React.ReactNode }) {
  return children;
}
