import type { MetadataRoute } from "next";
import { abiertoAhoraIndexable, obtenerCatalogoLocal } from "@/lib/seo-local";
import { rutaComercio } from "@/lib/enlaces";
import { indexable, sitio } from "@/lib/seo";
import { obtenerEventos, obtenerResumenAgenda } from "@/lib/api";
import { UMBRAL_INDEXACION_AGENDA, rutaEvento } from "@/lib/agenda";
export const dynamic = "force-dynamic";

// Comparte los criterios de publicación con las landings y fichas, sin inventar fechas de actualización.
export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  if (!indexable) return [];
  const { municipio, comercios, reales, landings } = await obtenerCatalogoLocal();
  const rutasLocales = municipio && comercios.length ? ["/el-molar", "/el-molar/comercios", ...(abiertoAhoraIndexable(comercios) ? ["/el-molar/abierto-ahora"] : []), ...landings.map(l => l.ruta)] : [];
  return ["/", ...rutasLocales, ...reales.map(rutaComercio), ...await rutasAgenda()].map(ruta => ({ url: new URL(ruta, sitio).href }));
}

// Agenda: listados con contenido suficiente y eventos vigentes o terminados hace menos de 30 días.
// Si el backend todavía no ofrece la agenda, el sitemap sigue funcionando sin ella.
async function rutasAgenda(): Promise<string[]> {
  try {
    const [recientes, proximos, resumen] = await Promise.all([obtenerEventos("recientes", "", "", false, 500), obtenerEventos("proximos", "", "", false, 1),
      obtenerResumenAgenda()]);
    return [...(proximos.total >= UMBRAL_INDEXACION_AGENDA ? ["/agenda"] : []),
      ...resumen.filter(m => m.proximos >= UMBRAL_INDEXACION_AGENDA && /^[a-z0-9-]+$/.test(m.municipio)).map(m => `/${m.municipio}/agenda`),
      ...recientes.elementos.map(rutaEvento)];
  } catch {
    return [];
  }
}
