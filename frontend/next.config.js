/** @type {import("next").NextConfig} */
const nextConfig = {
  // Produces .next/standalone, which infrastructure/docker/Dockerfile.frontend runs with `node server.js`.
  output: "standalone",
  // Visitor analytics (services/analytics.ts) is sent through our own domain so ad blockers do not drop it.
  async rewrites() {
    return [
      { source: "/ingest/static/:path*", destination: "https://us-assets.i.posthog.com/static/:path*" },
      { source: "/ingest/array/:path*", destination: "https://us-assets.i.posthog.com/array/:path*" },
      { source: "/ingest/:path*", destination: "https://us.i.posthog.com/:path*" },
    ];
  },
  // Logos and brand files change rarely: let browsers keep them for 30 days (PageSpeed flagged the 4 h default).
  async headers() {
    const cache = [{ key: "Cache-Control", value: "public, max-age=2592000, stale-while-revalidate=86400" }];
    return [
      { source: "/brand/:path*", headers: cache },
      { source: "/logos/:path*", headers: cache },
    ];
  },
  skipTrailingSlashRedirect: true,
};

module.exports = nextConfig;
