import { buscarCarreras, obtenerIndiceCarreras } from "@/lib/api";
import { DISCIPLINAS, DISTANCIAS, UMBRAL_INDEXACION_CARRERAS, colisionesDeSlugs, consultaLanding, landingIndexable, resolverLanding, type Landing } from "@/lib/carreras";
import { indexable, sitio } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Rutas candidatas: cada ámbito o faceta cuyo recuento del índice alcanza el umbral, y sus combinaciones con facetas.
function candidatas(indice: Awaited<ReturnType<typeof obtenerIndiceCarreras>>): string[][] {
  const r: string[][] = [[]];
  const facetas = [...DISCIPLINAS.map(d => d.slug), ...DISTANCIAS.map(d => d.slug)];
  for (const c of indice.comunidades) {
    if (c.provincias.length > 1 && c.proximas >= UMBRAL_INDEXACION_CARRERAS) r.push([c.slug], ...facetas.map(f => [c.slug, f]));
    for (const p of c.provincias) {
      if (p.proximas < UMBRAL_INDEXACION_CARRERAS) continue;
      r.push([p.slug], ...facetas.map(f => [p.slug, f]));
      for (const m of p.municipios) if (m.proximas >= UMBRAL_INDEXACION_CARRERAS) r.push([p.slug, m.slug]);
    }
  }
  r.push(...facetas.map(f => [f]), ...indice.series.filter(s => s.proximas >= UMBRAL_INDEXACION_CARRERAS).map(s => ["circuito", s.slug]));
  return r;
}

const escapar = (s: string) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

// Sitemap de las landings de carreras indexables (las fichas de cada edición ya están en /sitemap.xml). Solo entran las
// que cumplen la misma regla que su metadata (al menos 3 próximas carreras); lastmod es el último cambio de contenido de
// sus carreras, no la hora de generación. Fuera de producción responde 404.
// Sin paginación en el sitemap: las páginas siguientes se descubren por los enlaces numerados de cada landing.
export async function GET() {
  if (!indexable) return new Response("No encontrado", { status: 404 });
  const indice = await obtenerIndiceCarreras();
  const conflictos = new Set(colisionesDeSlugs(indice));
  const landings = candidatas(indice).map(s => s.length === 0
    ? ({ ruta: "/carreras", tipo: "nacional", ambito: "España", filtros: {}, migas: [] } as Landing) : resolverLanding(s, indice))
    .filter((l): l is Landing => Boolean(l) && !l!.ruta.split("/").some(s => conflictos.has(s)));
  const entradas = (await Promise.all(landings.map(async l => {
    const r = await buscarCarreras(consultaLanding(l, 1, 100));
    if (!landingIndexable(r.total, 1, r.totalPaginas, l.totalPadre)) return undefined;
    const lastmod = r.elementos.map(c => c.actualizadoEn).filter((x): x is string => Boolean(x)).sort().at(-1);
    return `<url><loc>${escapar(new URL(l.ruta, sitio).href)}</loc>${lastmod ? `<lastmod>${lastmod.slice(0, 10)}</lastmod>` : ""}</url>`;
  }))).filter(Boolean);
  const xml = `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n${entradas.join("\n")}\n</urlset>\n`;
  return new Response(xml, { headers: { "Content-Type": "application/xml; charset=utf-8", "Cache-Control": "public, max-age=3600" } });
}
