import { ImageResponse } from "next/og";
import { ErrorApi, obtenerEvento } from "@/lib/api";
import { textoFechaEvento } from "@/lib/agenda";

const size = { width: 1200, height: 630 };
const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
// Solo texto latino y puntuación habitual: otros glifos (emojis…) harían que next/og los descargase de un CDN externo.
const limpiar = (texto: string, max: number) => texto.replace(/[^\p{Script=Latin}\p{N}\s.,;:¡!¿?()«»"'’\-–—·/&+%€ºª]/gu, "").replace(/\s+/g, " ").trim().slice(0, max);

export const dynamic = "force-dynamic";

// Tarjeta social propia de cada plan (/…/tarjeta.png): título, fecha, lugar y pueblo con los datos publicados, sin
// imágenes ni fuentes remotas. Si el plan no existe, tarjeta genérica cacheable; ante otro fallo de la API, genérica sin
// caché para no fijarla una hora.
export async function GET(_: Request, { params }: { params: Promise<{ municipioSlug: string; eventoSlug: string }> }) {
  const { municipioSlug, eventoSlug } = await params;
  let titulo = "Planes y eventos del norte de Madrid", fecha = "", lugar = "", cache = "public, max-age=3600";
  if (SLUG.test(municipioSlug) && SLUG.test(eventoSlug)) {
    try {
      const e = await obtenerEvento(municipioSlug, eventoSlug);
      titulo = limpiar(e.titulo, 110) || titulo; fecha = textoFechaEvento(e); lugar = limpiar([e.lugar, e.municipio.nombre].filter(Boolean).join(" · "), 90);
    } catch (error) { if (!(error instanceof ErrorApi && error.estado === 404)) cache = "no-store"; }
  }
  return new ImageResponse(<div style={{ display: "flex", flexDirection: "column", justifyContent: "space-between", width: "100%", height: "100%", padding: "64px 70px",
    background: "linear-gradient(135deg, #23493a, #4f7d5c)", color: "#fbfaf6" }}>
    <span style={{ fontSize: 36 }}>ProxiMolar.</span>
    <div style={{ display: "flex", flexDirection: "column", gap: 22 }}>
      {fecha && <span style={{ fontSize: 34, color: "#d5e6a2" }}>{fecha}</span>}
      <span style={{ fontSize: titulo.length > 60 ? 60 : 76, lineHeight: 1.08, fontWeight: 700 }}>{titulo}</span>
      {lugar && <span style={{ fontSize: 32 }}>{lugar}</span>}
    </div>
    <span style={{ fontSize: 26, color: "#e5ead9" }}>Planes y eventos del norte de Madrid</span>
  </div>, { ...size, headers: { "Cache-Control": cache } });
}
