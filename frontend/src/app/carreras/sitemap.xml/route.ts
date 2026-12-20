import { buscarCarreras, obtenerIndiceCarreras, obtenerMunicipios } from "@/lib/api";
import { DISCIPLINAS, DISTANCIAS, FIN_DE_SEMANA, MESES, TEMATICAS_LANDING, UMBRAL_INDEXACION_CARRERAS, colisionesDeSlugs, resolverLanding, rutaFicha, type Landing } from "@/lib/carreras";
import { datosLanding } from "@/lib/landings-carreras";
import { indexable, sitio } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Rutas candidatas: cada ámbito o faceta cuyo recuento del índice alcanza el umbral, y sus combinaciones con facetas,
// temáticas, fin de semana, años y meses con carreras. Cada candidata se comprueba después con la misma regla que su página.
function candidatas(indice: Awaited<ReturnType<typeof obtenerIndiceCarreras>>): string[][] {
  const r: string[][] = [[]];
  const periodos = Object.entries(indice.meses ?? {}).filter(([, n]) => n > 0).map(([k]) => k);
  const anos = [...new Set(periodos.map(k => k.slice(0, 4)))].map(a => [a]);
  const meses = periodos.map(k => [k.slice(0, 4), MESES[Number(k.slice(5, 7)) - 1]]);
  const facetas = [...DISCIPLINAS.map(d => d.slug), ...DISTANCIAS.map(d => d.slug), ...TEMATICAS_LANDING.map(t => t.slug), FIN_DE_SEMANA];
  const conPeriodos = (base: string[]) => [...facetas.map(f => [...base, f]), ...anos.map(a => [...base, ...a]), ...meses.map(m => [...base, ...m])];
  for (const c of indice.comunidades) {
    if (c.provincias.length > 1 && c.proximas >= UMBRAL_INDEXACION_CARRERAS) r.push([c.slug], ...conPeriodos([c.slug]));
    for (const p of c.provincias) {
      if (p.proximas < UMBRAL_INDEXACION_CARRERAS) continue;
      r.push([p.slug], ...conPeriodos([p.slug]));
      for (const m of p.municipios) if (m.proximas >= 1) r.push([p.slug, m.slug]);
    }
  }
  r.push(...conPeriodos([]), ...indice.series.filter(s => s.proximas >= UMBRAL_INDEXACION_CARRERAS).map(s => ["circuito", s.slug]));
  return r;
}

// Fichas de carreras vigentes de municipios solo de carreras (V29): el sitemap principal solo lista la agenda de la guía,
// así que sin esto esas fichas no estarían en ningún sitemap. Recorre todas las páginas de la búsqueda (100 por página,
// tope de 20 páginas). Si el catálogo de municipios falla, no añade nada (evita duplicar fichas del sitemap principal).
async function fichasSoloCarreras(): Promise<string[]> {
  const deLaGuia = new Set((await obtenerMunicipios().catch(() => undefined))?.map(m => m.slug) ?? []);
  if (deLaGuia.size === 0) return [];
  const entradas: string[] = [];
  for (let pagina = 0; pagina < 20; pagina++) {
    const r = await buscarCarreras(`tamano=100&pagina=${pagina}`);
    for (const c of r.elementos) {
      if (c.terminado || deLaGuia.has(c.municipio.slug)) continue;
      entradas.push(`<url><loc>${escapar(new URL(rutaFicha(c), sitio).href)}</loc>${c.actualizadoEn ? `<lastmod>${c.actualizadoEn.slice(0, 10)}</lastmod>` : ""}</url>`);
    }
    if (pagina + 1 >= r.totalPaginas) break;
  }
  return entradas;
}

const escapar = (s: string) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

// Sitemap de las landings de carreras indexables y de las fichas de municipios solo de carreras (las demás fichas ya están
// en /sitemap.xml). Solo entran las landings
// que cumplen la misma regla que su metadata (datosLanding: umbral, que acoten a su padre y, en municipios, una propia); lastmod es el último cambio de contenido de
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
    const { r, cercanas, indexable: valida } = await datosLanding(l, 1, 100);
    if (!valida) return undefined;
    const lastmod = [...r.elementos, ...cercanas].map(c => c.actualizadoEn).filter((x): x is string => Boolean(x)).sort().at(-1);
    return `<url><loc>${escapar(new URL(l.ruta, sitio).href)}</loc>${lastmod ? `<lastmod>${lastmod.slice(0, 10)}</lastmod>` : ""}</url>`;
  }))).filter(Boolean);
  entradas.push(...await fichasSoloCarreras());
  const xml = `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n${entradas.join("\n")}\n</urlset>\n`;
  return new Response(xml, { headers: { "Content-Type": "application/xml; charset=utf-8", "Cache-Control": "public, max-age=3600" } });
}
