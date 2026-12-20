import type { MetadataRoute } from "next";
import { indexable, sitio } from "@/lib/seo";

// Permite rastrear los noindex y los assets; el bloqueo de indexación se expresa en metadata. /admin (además autenticado
// y noindex) y los endpoints técnicos de /api/ quedan fuera del rastreo. Dos sitemaps: el general y el de las landings de
// carreras (las búsquedas libres de /carreras/buscar no se bloquean: su noindex debe poder leerse).
export default function robots(): MetadataRoute.Robots {
  return { rules: { userAgent: "*", allow: "/", disallow: ["/admin", "/api/"] }, sitemap: indexable ? [new URL("/sitemap.xml", sitio).href, new URL("/carreras/sitemap.xml", sitio).href] : undefined };
}
