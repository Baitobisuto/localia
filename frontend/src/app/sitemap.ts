import type { MetadataRoute } from "next";
import { abiertoAhoraIndexable, obtenerCatalogoLocal, obtenerGuiasPublicadas, obtenerPueblos, pueblosIndexable } from "@/lib/seo-local";
import { rutaComercio } from "@/lib/enlaces";
import { indexable, sitio } from "@/lib/seo";
import { ErrorApi, obtenerCategoriasEvento, obtenerEventos, obtenerMunicipios } from "@/lib/api";
import { hoyMadrid, rutaEvento, rutasPermanentesAgenda } from "@/lib/agenda";
export const dynamic = "force-dynamic";

// Comparte los criterios de publicación con las landings y fichas (también el de /pueblos y el de las agendas
// permanentes), sin inventar fechas de actualización. Se genera en cada petición: los eventos que publique n8n entran
// sin reconstruir el frontend. Si el backend falla, responde con error (5xx) en vez de un sitemap incompleto con 200,
// para que el buscador lo reintente y no interprete que las URLs han desaparecido.
export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  if (!indexable) return [];
  const [{ reales }, guias, pueblos] = await Promise.all([obtenerCatalogoLocal(), obtenerGuiasPublicadas(), obtenerPueblos()]);
  const rutasLocales = guias.flatMap(({ municipio, comercios, landings }) => municipio ? [`/${municipio.slug}`, `/${municipio.slug}/comercios`,
    ...(abiertoAhoraIndexable(comercios) ? [`/${municipio.slug}/abierto-ahora`] : []), ...landings.map(l => l.ruta)] : []);
  const rutas = ["/", "/comercios", ...rutasLocales, ...reales.map(rutaComercio), ...await rutasAgenda(),
    ...(pueblosIndexable(pueblos) ? ["/pueblos"] : [])];
  return [...new Set(rutas)].map(ruta => ({ url: new URL(ruta, sitio).href }));
}

// Agenda: landings permanentes (siempre, mismo criterio que su metadata) y fichas de eventos que aún no han terminado,
// incluidos los cancelados hasta su fecha. Los terminados salen del sitemap aunque sigan indexables 30 días.
// Solo si el backend todavía no ofrece la agenda (404) el sitemap sigue sin ella; cualquier otro fallo se propaga.
async function rutasAgenda(): Promise<string[]> {
  try {
    const [proximos, recientes, categorias, municipios] = await Promise.all([
      obtenerEventos("proximos", "", "", false, 500), obtenerEventos("recientes", "", "", false, 500), obtenerCategoriasEvento(), obtenerMunicipios()]);
    const hoy = hoyMadrid();
    const vigentes = [...proximos.elementos, ...recientes.elementos].filter(e => (e.fechaFin ?? e.fechaInicio) >= hoy);
    return [...rutasPermanentesAgenda(categorias, municipios), ...vigentes.map(rutaEvento)];
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 404) return [];
    throw error;
  }
}
