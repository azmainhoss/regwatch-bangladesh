// The issuing regulator as a small tag on list rows: "BB", "BSEC" (NBR later). A number such as
// "BSEC/CMRRCD/..." or a bare "Directive" doesn't say who issued it the way "BRPD-1" does.
import { TONE_CLASS, type Tone } from "@/components/StatusBadge";

const NAMES: Record<string, string> = {
  BB: "Bangladesh Bank",
  BSEC: "Bangladesh Securities and Exchange Commission",
  NBR: "National Board of Revenue",
};

const TONES: Record<string, Tone> = { BB: "accent", BSEC: "info", NBR: "warn" };

export function regulatorName(code?: string | null): string {
  return (code && NAMES[code]) || code || "Bangladesh Bank";
}

export default function RegulatorTag({ code }: { code?: string | null }) {
  const c = code || "BB";
  return (
    <span
      title={regulatorName(c)}
      className={`inline-flex shrink-0 items-center rounded px-1.5 py-px text-[11px] font-bold tracking-wide ring-1 ring-inset ${TONE_CLASS[TONES[c] || "muted"]}`}
    >
      {c}
    </span>
  );
}
