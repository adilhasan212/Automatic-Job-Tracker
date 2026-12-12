import type { Application } from "./types";

/** Made-up applications for previewing the UI. Lives in the browser only. */
export function sampleApplications(): Application[] {
  const day = 86_400_000;
  const ago = (d: number) => new Date(Date.now() - d * day).toISOString();
  return [
    { id: 1, company: "Northwind", role: "Backend Engineer", status: "INTERVIEW", createdAt: ago(21), updatedAt: ago(1) },
    { id: 2, company: "Lumen Labs", role: "Platform Engineer", status: "APPLIED", createdAt: ago(3), updatedAt: ago(3) },
    { id: 3, company: "Halcyon Health", role: null, status: "UNKNOWN", createdAt: ago(6), updatedAt: ago(6) },
    { id: 4, company: "Fernway", role: "Software Engineer II", status: "OFFER", createdAt: ago(40), updatedAt: ago(2) },
    { id: 5, company: "Quarry & Co", role: "Java Developer", status: "REJECTED", createdAt: ago(30), updatedAt: ago(12) },
    { id: 6, company: "Orbital Freight", role: "Senior Backend Engineer", status: "APPLIED", createdAt: ago(9), updatedAt: ago(9) },
    { id: 7, company: "Brightline", role: "Full Stack Engineer", status: "INTERVIEW", createdAt: ago(14), updatedAt: ago(4) },
    { id: 8, company: "Cedar Analytics", role: "Data Platform Engineer", status: "APPLIED", createdAt: ago(1), updatedAt: ago(1) },
  ];
}
