"use client";

import { motion } from "framer-motion";
import { useEffect, useState } from "react";

// The first page a visitor opens is shown at once (no fade), so the server-rendered text paints
// immediately and PageSpeed's LCP does not wait for JavaScript. Later route changes still fade.
// The server always renders the visible version, and the browser's first render matches it.
let firstPageShown = false;

/** Route change: a short fade and lift, so moving between screens never jumps. */
export default function Template({ children }: { children: React.ReactNode }) {
  const [skipFade] = useState(() => typeof window === "undefined" || !firstPageShown);
  useEffect(() => {
    firstPageShown = true;
  }, []);
  return (
    <motion.div
      initial={skipFade ? false : { opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
    >
      {children}
    </motion.div>
  );
}
