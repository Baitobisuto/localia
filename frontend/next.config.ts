import type { NextConfig } from "next";

const proteccionesCsp = "base-uri 'self'; object-src 'none'; frame-ancestors 'self'; frame-src 'none'; form-action 'self'";
// Observa scripts de hidratación, JSON-LD y estilos inline sin romper páginas prerenderizadas.
// Cloudflare Web Analytics solo se autoriza si hay token: sin él no se carga ningún script de terceros.
const analitica = process.env.CLOUDFLARE_WEB_ANALYTICS_TOKEN ? { script: " https://static.cloudflareinsights.com", conexion: " https://cloudflareinsights.com" } : { script: "", conexion: "" };
// Google Analytics 4 solo se autoriza con un ID de medición; el script solo se carga tras el consentimiento expreso.
const ga = /^G-[A-Z0-9]{4,15}$/.test(process.env.NEXT_PUBLIC_GA_MEASUREMENT_ID ?? "") && process.env.ADMIN_HABILITADO !== "true"
  ? { script: " https://www.googletagmanager.com", conexion: " https://*.google-analytics.com https://*.analytics.google.com https://www.googletagmanager.com", imagen: " https://*.google-analytics.com https://www.googletagmanager.com" }
  : { script: "", conexion: "", imagen: "" };
// Las fotos subidas desde el panel se sirven desde el backend (MEDIA_URL_PUBLICA); solo se autoriza su origen.
const origenMedios = (() => { try { return process.env.MEDIA_URL_PUBLICA ? ` ${new URL(process.env.MEDIA_URL_PUBLICA).origin}` : ""; } catch { return ""; } })();
const cspObservacion = `${proteccionesCsp}; default-src 'self'; script-src 'self'${analitica.script}${ga.script}; style-src 'self'; img-src 'self'${origenMedios}${ga.imagen}; font-src 'self'; connect-src 'self'${analitica.conexion}${ga.conexion}`;

// Orígenes de red local autorizados a cargar los recursos de `next dev` (solo desarrollo; sin comodines).
// Se configuran con ORIGENES_DESARROLLO (lista separada por comas); por defecto, el equipo del homelab de vista previa.
const origenesDesarrollo = (process.env.ORIGENES_DESARROLLO ?? "192.168.1.10").split(",").map(o => o.trim())
  .filter(o => o && !o.includes("*"));

const nextConfig: NextConfig = {
  allowedDevOrigins: origenesDesarrollo,
  poweredByHeader: false,
  // Espera al HTML y metadata completos para servir canonical y errores antes de enviar cabeceras.
  htmlLimitedBots: /.*/,
  // Las imágenes autorizadas se sirven por su URL sin abrir un proxy remoto.
  images: { unoptimized: true },
  // Las fotos del panel llegan a la acción de servidor antes de reducirse (máx. 15 MB más los datos del formulario).
  // Solo la instancia con el panel lo necesita; la web pública conserva el límite por defecto de 1 MB.
  experimental: { serverActions: { bodySizeLimit: process.env.ADMIN_HABILITADO === "true" ? "16mb" : "1mb" } },
  // Centraliza las defensas HTTP (HSTS no cubre subdominios hasta resolver su TLS) y la caché de escenas y fotos locales.
  async headers() {
    return [{ source: "/:path*", headers: [
      { key: "X-Content-Type-Options", value: "nosniff" },
      { key: "X-Frame-Options", value: "SAMEORIGIN" },
      { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
      { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
      { key: "Content-Security-Policy", value: proteccionesCsp },
      ...(process.env.NODE_ENV === "production" ? [
        { key: "Strict-Transport-Security", value: "max-age=31536000" },
        { key: "Content-Security-Policy-Report-Only", value: cspObservacion },
      ] : []),
    ] },
    // Escenas ilustradas estáticas (nombre sin huella): un día en caché y revalidación en segundo plano.
    { source: "/escenas/:fichero*", headers: [{ key: "Cache-Control", value: "public, max-age=86400, stale-while-revalidate=604800" }] },
    { source: "/fotos/:ruta*", headers: [{ key: "Cache-Control", value: "public, max-age=86400, stale-while-revalidate=604800" }] }];
  },
  // Solo actúa cuando DNS y TLS de www ya entregan la petición a este servicio.
  async redirects() {
    return [{ source: "/:path*", has: [{ type: "host", value: "www.proximolar.es" }],
      destination: "https://proximolar.es/:path*", permanent: true }];
  },
};

export default nextConfig;
