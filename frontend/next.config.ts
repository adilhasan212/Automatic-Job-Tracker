import type { NextConfig } from "next";

// Where the Spring Boot API runs. Override with BACKEND_URL if it's elsewhere.
const backend = process.env.BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  // The browser calls /api/... on the Next.js server, which forwards to Spring Boot.
  // Same origin for the browser, so no CORS setup is needed on the backend.
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${backend}/api/:path*` }];
  },
};

export default nextConfig;
