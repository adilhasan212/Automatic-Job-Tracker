"use client";

import { useCallback, useEffect, useState } from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";

type GmailStatus = "NOT_CONFIGURED" | "NOT_CONNECTED" | "CONNECTED";
type Note = { tone: "ok" | "warn"; text: string } | null;

const OUTCOMES: Record<string, Note> = {
  connected: { tone: "ok", text: "Gmail connected. Read-only: this app can't send, change or delete email." },
  denied: { tone: "warn", text: "Sign-in was cancelled. Nothing was connected." },
  error: { tone: "warn", text: "Sign-in didn't finish. Try connecting again." },
  "not-configured": { tone: "warn", text: "Add credentials.json to the project folder first, then restart the backend." },
};

export default function GmailPanel() {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();

  const [status, setStatus] = useState<GmailStatus | "loading" | "unavailable">("loading");
  const [lookbackDays, setLookbackDays] = useState(30);
  const [reading, setReading] = useState(false);
  const [note, setNote] = useState<Note>(null);

  const refresh = useCallback(async () => {
    try {
      const res = await fetch("/api/gmail/status", { cache: "no-store" });
      if (!res.ok) throw new Error(String(res.status));
      const body = (await res.json()) as { status: GmailStatus; lookbackDays: number };
      setStatus(body.status);
      setLookbackDays(body.lookbackDays);
    } catch {
      setStatus("unavailable");
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  // Google sends you back with ?gmail=connected (or denied/error). Show it once, then tidy the URL.
  useEffect(() => {
    const outcome = params.get("gmail");
    if (!outcome) return;
    setNote(OUTCOMES[outcome] ?? null);
    const next = new URLSearchParams(params.toString());
    next.delete("gmail");
    const qs = next.toString();
    router.replace(qs ? `${pathname}?${qs}` : pathname, { scroll: false });
  }, [params, pathname, router]);

  const testRead = async () => {
    setReading(true);
    setNote(null);
    try {
      const res = await fetch("/api/gmail/test-fetch", { method: "POST" });
      const body = await res.json().catch(() => ({}));
      if (!res.ok) {
        setNote({ tone: "warn", text: body.error ?? "Couldn't read Gmail." });
        refresh();
        return;
      }
      const n = body.fetched as number;
      setNote({
        tone: "ok",
        text:
          `Read ${n.toLocaleString()} ${n === 1 ? "email" : "emails"} from the last ${body.lookbackDays} days` +
          (body.capped ? " (stopped at the limit)" : "") +
          ". Nothing saved yet: sorting and saving job emails is the next phase.",
      });
    } catch {
      setNote({ tone: "warn", text: "The server isn't answering." });
    } finally {
      setReading(false);
    }
  };

  const disconnect = async () => {
    await fetch("/api/gmail/disconnect", { method: "POST" }).catch(() => undefined);
    setNote({ tone: "ok", text: "Gmail disconnected. The saved sign-in was removed from this computer." });
    refresh();
  };

  if (status === "unavailable") return null;

  const label = {
    loading: "Checking…",
    NOT_CONFIGURED: "Not set up",
    NOT_CONNECTED: "Not connected",
    CONNECTED: "Connected",
  }[status];

  return (
    <div className="gmail">
      <div className="pill gmail-pill">
        <span className="label">Gmail</span>
        <span className={`gmail-state ${status === "CONNECTED" ? "on" : ""}`}>
          <span className="dot" />
          {label}
        </span>
        <span className="gmail-actions">
          {status === "NOT_CONFIGURED" && <span className="gmail-hint">Needs credentials.json</span>}
          {status === "NOT_CONNECTED" && (
            // A full-page navigation, not fetch: Google's sign-in page has to open in the browser.
            <a className="chip primary" href="/api/gmail/connect">
              Connect
            </a>
          )}
          {status === "CONNECTED" && (
            <>
              <button type="button" className="chip ghost" onClick={disconnect} disabled={reading}>
                Disconnect
              </button>
              <button type="button" className="chip primary" onClick={testRead} disabled={reading}>
                {reading ? "Reading…" : `Test read · ${lookbackDays}d`}
              </button>
            </>
          )}
        </span>
      </div>
      {note && <p className={`gmail-note ${note.tone}`}>{note.text}</p>}
    </div>
  );
}
