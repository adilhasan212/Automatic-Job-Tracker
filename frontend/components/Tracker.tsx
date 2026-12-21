"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import GmailPanel from "@/components/GmailPanel";
import { relativeTime } from "@/lib/format";
import { sampleApplications } from "@/lib/sample";
import { STATUSES, STATUS_BY_KEY, type Application, type ApplicationStatus } from "@/lib/types";

type Source = "loading" | "live" | "demo" | "error";
type Filter = "ALL" | ApplicationStatus;
type Sort = "recent" | "company";

export default function Tracker() {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();
  const demo = params.has("demo");

  const [apps, setApps] = useState<Application[]>([]);
  const [source, setSource] = useState<Source>("loading");
  const [busy, setBusy] = useState(false);
  const [filter, setFilter] = useState<Filter>("ALL");
  const [sort, setSort] = useState<Sort>("recent");

  const load = useCallback(async () => {
    setBusy(true);
    try {
      if (demo) {
        await new Promise((r) => setTimeout(r, 350));
        setApps(sampleApplications());
        setSource("demo");
      } else {
        const res = await fetch("/api/applications", { headers: { Accept: "application/json" }, cache: "no-store" });
        if (!res.ok) throw new Error(String(res.status));
        setApps((await res.json()) as Application[]);
        setSource("live");
      }
    } catch {
      setApps([]);
      setSource("error");
    } finally {
      setBusy(false);
    }
  }, [demo]);

  useEffect(() => {
    load();
  }, [load]);

  const toggleDemo = () => {
    setFilter("ALL");
    router.replace(demo ? pathname : `${pathname}?demo=1`, { scroll: false });
  };

  const counts = useMemo(() => {
    const c = Object.fromEntries(STATUSES.map((s) => [s.key, 0])) as Record<ApplicationStatus, number>;
    for (const a of apps) if (a.status in c) c[a.status]++;
    return c;
  }, [apps]);

  const rows = useMemo(() => {
    const filtered = apps.filter((a) => filter === "ALL" || a.status === filter);
    return filtered.sort((a, b) =>
      sort === "company"
        ? a.company.localeCompare(b.company)
        : new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime(),
    );
  }, [apps, filter, sort]);

  const total = apps.length;
  const active = counts.APPLIED + counts.INTERVIEW + counts.UNKNOWN;
  const progressed = counts.INTERVIEW + counts.OFFER;
  const pct = total ? Math.round((progressed / total) * 100) : 0;

  const headline =
    total === 0
      ? "One step at a time."
      : counts.OFFER > 0
        ? "Something good is here."
        : counts.INTERVIEW > 0
          ? "You're getting noticed."
          : "Keep going. It adds up.";

  const subline = total
    ? [
        `${total} tracked`,
        active && `${active} in motion`,
        counts.INTERVIEW && `${counts.INTERVIEW} interviewing`,
        counts.OFFER && `${counts.OFFER} ${counts.OFFER === 1 ? "offer" : "offers"}`,
      ]
        .filter(Boolean)
        .join("  ·  ")
    : "Nothing tracked yet";

  const sourceLabel = { loading: "Connecting", live: "Live", demo: "Sample data", error: "Can't reach server" }[source];

  return (
    <>
      <main className="shell">
        <div
          className="rail"
          title={total ? `${progressed} of ${total} applications reached interview or offer` : undefined}
        >
          <div className="rail-fill" style={{ height: `${pct}%` }} />
          <span className="rail-label top">{total ? `${pct}%` : ""}</span>
          <span className="rail-label bottom">{total ? `${progressed} of ${total}` : ""}</span>
        </div>

        <span className={`tag ${source === "loading" ? "" : source}`}>
          <span className="pulse" />
          <span>{sourceLabel}</span>
        </span>

        <h1>{headline}</h1>
        <p className="sub">{subline}</p>

        <section className="controls">
          <div className="pill pipeline" aria-label="Pipeline breakdown">
            <span className="label">Pipeline</span>
            <div className="bar">
              {total === 0 ? (
                <div className="bar-empty">
                  {Array.from({ length: 9 }, (_, i) => (
                    <i key={i} />
                  ))}
                </div>
              ) : (
                STATUSES.filter((s) => counts[s.key] > 0).map((s) => (
                  <span
                    key={s.key}
                    className="seg"
                    title={`${s.label}: ${counts[s.key]}`}
                    style={{
                      background: s.color,
                      flexGrow: counts[s.key],
                      opacity: filter === "ALL" || filter === s.key ? 1 : 0.25,
                    }}
                  />
                ))
              )}
            </div>
            <span className="total">{total}</span>
          </div>

          {!demo && <GmailPanel />}

          <div className="pill filters" role="group" aria-label="Filter by status">
            {[{ key: "ALL" as const, label: "All", color: undefined }, ...STATUSES].map((s) => (
              <button
                key={s.key}
                type="button"
                className="filter"
                aria-pressed={filter === s.key}
                onClick={() => setFilter(s.key)}
              >
                {s.color && <span className="dot" style={{ background: s.color }} />}
                <span>{s.label}</span>
                <span className="count">{s.key === "ALL" ? total : counts[s.key]}</span>
              </button>
            ))}
          </div>
        </section>

        <section className="list" aria-live="polite">
          <ListBody source={source} total={total} rows={rows} filter={filter} onPreview={toggleDemo} />
        </section>
      </main>

      <nav className="dock" aria-label="Actions">
        <button
          type="button"
          className="btn"
          aria-label="Sort"
          onClick={() => setSort(sort === "recent" ? "company" : "recent")}
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round">
            <path d="M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3" />
          </svg>
          <span className="tip">{sort === "recent" ? "Sort: recent" : "Sort: company A–Z"}</span>
        </button>
        <button type="button" className={`btn primary${busy ? " spinning" : ""}`} aria-label="Refresh" onClick={load}>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
            <path d="M20 12a8 8 0 1 1-2.34-5.66" />
            <path d="M20 4v5h-5" />
          </svg>
          <span className="tip">Refresh</span>
        </button>
        <button type="button" className="btn" aria-label="Sample data" aria-pressed={demo} onClick={toggleDemo}>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round">
            <path d="M9 3h6M10 3v6L4.5 18.5A1.6 1.6 0 0 0 5.9 21h12.2a1.6 1.6 0 0 0 1.4-2.5L14 9V3" />
            <path d="M7.5 15h9" />
          </svg>
          <span className="tip">{demo ? "Back to live data" : "Show sample data"}</span>
        </button>
      </nav>
    </>
  );
}

function ListBody({
  source,
  total,
  rows,
  filter,
  onPreview,
}: {
  source: Source;
  total: number;
  rows: Application[];
  filter: Filter;
  onPreview: () => void;
}) {
  if (source === "loading") return null;

  if (source === "error") {
    return (
      <div className="empty">
        <strong>The server isn&apos;t answering</strong>
        Check that the Spring Boot app and Postgres are running, then refresh.
      </div>
    );
  }

  if (source === "live" && total === 0) {
    return (
      <div className="empty">
        <strong>No applications yet</strong>
        Once Gmail sync is connected, applications will appear here on their own.
        <br />
        <button type="button" className="link" onClick={onPreview}>
          Preview with sample data
        </button>
      </div>
    );
  }

  if (rows.length === 0) {
    const label = filter === "ALL" ? "selected" : STATUS_BY_KEY[filter].label.toLowerCase();
    return (
      <div className="empty">
        <strong>Nothing here</strong>
        No applications with status {label}.
      </div>
    );
  }

  return (
    <>
      {rows.map((a, i) => {
        const s = STATUS_BY_KEY[a.status] ?? STATUS_BY_KEY.UNKNOWN;
        return (
          <article
            key={a.id}
            className={`row ${a.status.toLowerCase()}`}
            style={{ animationDelay: `${Math.min(i, 10) * 40}ms` }}
          >
            <div>
              <div className="company">{a.company}</div>
              <div className={a.role ? "role" : "role none"}>{a.role ?? "Role not found"}</div>
            </div>
            <div className="meta">
              <span className="status" style={{ color: s.color }}>
                <span className="dot" style={{ background: s.color }} />
                <span>{s.label}</span>
              </span>
              <span className="when" title={new Date(a.updatedAt).toLocaleString()}>
                Updated {relativeTime(a.updatedAt)}
              </span>
            </div>
          </article>
        );
      })}
    </>
  );
}
