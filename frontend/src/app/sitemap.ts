import type { MetadataRoute } from "next";
import { abiertoAhoraIndexable, obtenerCatalogoLocal, obtenerGuiasPublicadas, obtenerPueblos, pueblosIndexable } from "@/lib/seo-local";
import { rutaComercio } from "@/lib/enlaces";
import { indexable, sitio } from "@/lib/seo";
import { obtenerCategoriasEvento, obtenerEventos, obtenerResumenAgenda } from "@/lib/api";
import { UMBRAL_INDEXACION_AGENDA, rutaEvento } from "@/lib/agenda";
export const dynamic = "force-dynamic";

// Comparte los criterios de publicación con las landings y fichas (también el de /pueblos), sin inventar fechas de
// actualización. Se genera en cada petición: los eventos que publique n8n entran sin reconstruir el frontend.
export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  if (!indexable) return [];
  const [{ reales }, guias] = await Promise.all([obtenerCatalogoLocal(), obtenerGuiasPublicadas()]);
  const rutasLocales = guias.flatMap(({ municipio, comercios, landings }) => municipio ? [`/${municipio.slug}`, `/${municipio.slug}/comercios`,
    ...(abiertoAhoraIndexable(comercios) ? [`/${municipio.slug}/abierto-ahora`] : []), ...landings.map(l => l.ruta)] : []);
  const rutas = ["/", ...rutasLocales, ...reales.map(rutaComercio), ...await rutasAgenda()];
  if (pueblosIndexable(await obtenerPueblos().catch(() => []))) rutas.push("/pueblos");
  return [...new Set(rutas)].map(ruta => ({ url: new URL(ruta, sitio).href }));
}

// Fecha de hoy en Madrid (AAAA-MM-DD), para comparar con las fechas de calendario de los eventos.
function hoyMadrid(): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "Europe/Madrid", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date());
}

// Agenda: listados con contenido suficiente (mismo umbral que su metadata) y fichas de eventos que aún no han terminado,
// incluidos los cancelados hasta su fecha. Los terminados salen del sitemap aunque sigan indexables 30 días.
// Si el backend todavía no ofrece la agenda, el sitemap sigue funcionando sin ella.
async function rutasAgenda(): Promise<string[]> {
  try {
    const [proximos, recientes, finDeSemana, gratis, resumen, categorias] = await Promise.all([
      obtenerEventos("proximos", "", "", false, 500), obtenerEventos("recientes", "", "", false, 500),
      obtenerEventos("fin-de-semana"), obtenerEventos("proximos", "", "", true), obtenerResumenAgenda(), obtenerCategoriasEvento()]);
    const rutasCategorias = await Promise.all(categorias.map(async c =>
      (await obtenerEventos("proximos", "", c.slug)).total >= UMBRAL_INDEXACION_AGENDA ? [`/agenda/categoria/${c.slug}`] : []));
    const hoy = hoyMadrid();
    const vigentes = [...proximos.elementos, ...recientes.elementos].filter(e => (e.fechaFin ?? e.fechaInicio) >= hoy);
    return [...(proximos.total >= UMBRAL_INDEXACION_AGENDA ? ["/agenda"] : []),
      ...(finDeSemana.total >= UMBRAL_INDEXACION_AGENDA ? ["/agenda/fin-de-semana"] : []),
      ...(gratis.total >= UMBRAL_INDEXACION_AGENDA ? ["/agenda/gratis"] : []),
      ...rutasCategorias.flat(),
      ...resumen.filter(m => m.proximos >= UMBRAL_INDEXACION_AGENDA && /^[a-z0-9-]+$/.test(m.municipio)).map(m => `/${m.municipio}/agenda`),
      ...vigentes.map(rutaEvento)];
  } catch {
    return [];
  }
}
