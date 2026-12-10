import type { MetadataRoute } from "next";
import { indexable, sitio } from "@/lib/seo";

// Permite rastrear los noindex y los assets; el bloqueo de indexación se expresa en metadata. /admin (además autenticado
// y noindex) y los endpoints técnicos de /api/ quedan fuera del rastreo.
export default function robots(): MetadataRoute.Robots {
  return { rules: { userAgent: "*", allow: "/", disallow: ["/admin", "/api/"] }, sitemap: indexable ? new URL("/sitemap.xml", sitio).href : undefined };
}
