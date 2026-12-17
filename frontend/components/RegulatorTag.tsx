// The issuing regulator as a small tag on list rows: "BB", "BSEC" (NBR later). A number such as
// "BSEC/CMRRCD/..." or a bare "Directive" doesn't say who issued it the way "BRPD-1" does.

const NAMES: Record<string, string> = {
  BB: "Bangladesh Bank",
  BSEC: "Bangladesh Securities and Exchange Commission",
  NBR: "National Board of Revenue",
};

// Owner's colours (17 Dec 2026), each regulator its own, none shared with a status badge (NBR's amber looked like
// "Replaced by"). The fill is the owner's hex; the text is a dark shade of the same hue so it reads in light and dark.
// Owner's colours (17 Dec): solid fill, dark text of the same hue. NBR #DCD6F7 and BSEC #BCE784 as given. BB's #43ADB1
// is a mid tone that no text read well on, so BB uses a lighter shade of it, as light as the BSEC green.
const LOOK: Record<string, { bg: string; fg: string }> = {
  BB: { bg: "#9ED9DB", fg: "#0A4A4D" },
  NBR: { bg: "#DCD6F7", fg: "#3B2A86" },
  BSEC: { bg: "#BCE784", fg: "#24470A" },
};

export function regulatorName(code?: string | null): string {
  return (code && NAMES[code]) || code || "Bangladesh Bank";
}

export default function RegulatorTag({ code }: { code?: string | null }) {
  const c = code || "BB";
  return (
    <span
      title={regulatorName(c)}
      style={{
        backgroundColor: (LOOK[c] || LOOK.BB).bg,
        color: (LOOK[c] || LOOK.BB).fg,
      }}
      className="inline-flex shrink-0 items-center rounded px-1.5 py-px text-[11px] font-bold tracking-wide"
    >
      {c}
    </span>
  );
}
