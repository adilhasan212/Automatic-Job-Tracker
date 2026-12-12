export type ApplicationStatus = "APPLIED" | "INTERVIEW" | "OFFER" | "REJECTED" | "UNKNOWN";

/** Mirrors ApplicationResponse from the Spring Boot API. */
export interface Application {
  id: number;
  company: string;
  role: string | null;
  status: ApplicationStatus;
  createdAt: string;
  updatedAt: string;
}

export const STATUSES: { key: ApplicationStatus; label: string; color: string }[] = [
  { key: "APPLIED", label: "Applied", color: "var(--applied)" },
  { key: "INTERVIEW", label: "Interview", color: "var(--interview)" },
  { key: "OFFER", label: "Offer", color: "var(--offer)" },
  { key: "REJECTED", label: "Rejected", color: "var(--rejected)" },
  { key: "UNKNOWN", label: "Unknown", color: "var(--unknown)" },
];

export const STATUS_BY_KEY = Object.fromEntries(STATUSES.map((s) => [s.key, s])) as Record<
  ApplicationStatus,
  (typeof STATUSES)[number]
>;
