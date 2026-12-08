"use client";

import { useEffect } from "react";
import { getStoredUser } from "@/services/api";
import { NEWS, forReader, growthEvent, isNewInFeed, useGrowth, useTeam } from "@/services/growth";
import NewsArt from "./NewsArt";
import NewsCta, { NewsBullets } from "./NewsCta";

function ago(date: string) {
  const days = Math.max(0, Math.floor((Date.now() - new Date(`${date}T00:00:00+06:00`).getTime()) / 86400000));
  if (days === 0) return "Today";
  if (days === 1) return "Yesterday";
  if (days < 30) return `${days} days ago`;
  return new Date(date).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
}

/** "What's new" inside the bell: the newest item large with its picture, the rest as rows with a small picture. */
export default function WhatsNew({ onClose }: { onClose: () => void }) {
  useGrowth();
  const team = useTeam(!!getStoredUser());
  useEffect(() => growthEvent("shown", "feed", "bell"), []);
  const items = NEWS.filter((n) => forReader(n, team));
  return (
    <ul data-testid="whats-new">
      {items.map((n, i) => {
        const unread = isNewInFeed(n.id);
        const first = i === 0;
        return (
          <li key={n.id} className="border-b border-line px-4 py-4 last:border-0" data-testid="news-item">
            <div className={first ? "" : "flex gap-3"}>
              <div className="min-w-0 flex-1">
                {n.eyebrow && <p className="mb-1 text-[11.5px] font-bold uppercase tracking-[0.08em] text-accent">{n.eyebrow}</p>}
                <h3 className="flex items-start gap-2 text-[15px] font-semibold leading-snug text-ink">
                  {unread && <span aria-label="New" className="mt-[7px] h-2 w-2 shrink-0 rounded-full bg-bad" />}
                  {n.title}
                </h3>
                <p className="mt-1 text-[13.5px] leading-relaxed text-ink-2">{n.body}</p>
              </div>
              {!first && <NewsArt kind={n.art} size="sm" />}
            </div>
            {first && (
              <div className="mt-3">
                <NewsArt kind={n.art} label="Amar Circular" wide={!!n.bullets} />
              </div>
            )}
            {first && <NewsBullets items={n.bullets} className="mt-3" />}
            <div className="mt-3 flex items-center justify-between gap-3">
              <span className="text-[12.5px] text-ink-3">{ago(n.date)}</span>
              <NewsCta item={n} surface="feed" onDone={onClose} className="btn-secondary h-8 px-3 text-[13px]" />
            </div>
          </li>
        );
      })}
    </ul>
  );
}
