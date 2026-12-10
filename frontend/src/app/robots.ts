import type { MetadataRoute } from "next";
import { indexable, sitio } from "@/lib/seo";

// Permite rastrear los noindex y los assets; el bloqueo de indexación se expresa en metadata. /admin además queda fuera del rastreo.
export default function robots(): MetadataRoute.Robots {
  return { rules: { userAgent: "*", allow: "/", disallow: ["/admin"] }, sitemap: indexable ? new URL("/sitemap.xml", sitio).href : undefined };
}
