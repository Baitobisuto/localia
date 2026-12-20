import type { Carrera, ResultadoCarreras } from "./types";
import { buscarCarreras } from "./api";
import { TAMANO_PAGINA_CARRERAS, consultaLanding, landingIndexable, requiereVariasProvincias, type Landing } from "./carreras";

// Radio de «carreras cerca de» en la landing de un municipio (línea recta desde el centro del municipio).
export const RADIO_CERCA_KM = 25;

export type DatosLanding = { r: ResultadoCarreras; cercanas: Carrera[]; total: number; indexable: boolean };

// Datos de una landing para la página, su metadata y el sitemap (misma regla en los tres): el listado paginado y, en un
// municipio, las carreras de otros municipios a 25 km o menos. Si el municipio no tiene coordenadas no hay «cerca».
// Además de landingIndexable: un mes debe acotar a su año, y una faceta nacional o una comunidad deben abarcar al menos
// dos provincias (si no, duplicarían la landing de la provincia).
export async function datosLanding(l: Landing, pagina: number, tamano = TAMANO_PAGINA_CARRERAS): Promise<DatosLanding> {
  const r = await buscarCarreras(consultaLanding(l, pagina, tamano));
  if (l.tipo !== "municipio" || !l.filtros.municipio) {
    let indexable = landingIndexable(r.total, pagina, r.totalPaginas, l.totalPadre);
    if (indexable && l.filtrosPadre) indexable = r.total < (await buscarCarreras(consultaLanding({ filtros: l.filtrosPadre }, 1, 1))).total;
    if (indexable && requiereVariasProvincias(l)) {
      const todas = r.total > r.elementos.length ? (await buscarCarreras(consultaLanding(l, 1, 100))).elementos : r.elementos;
      indexable = new Set(todas.map(c => c.provincia?.slug)).size >= 2;
    }
    return { r, cercanas: [], total: r.total, indexable };
  }
  const q = new URLSearchParams({ origen: l.filtros.municipio, radio: String(RADIO_CERCA_KM), orden: "distancia", tamano: "100", pagina: "0" });
  const cerca = await buscarCarreras(q.toString()).catch(() => undefined);
  const cercanas = (cerca?.elementos ?? []).filter(c => c.municipio.slug !== l.filtros.municipio);
  const total = r.total + cercanas.length;
  return { r, cercanas, total, indexable: landingIndexable(total, pagina, Math.max(1, r.totalPaginas), undefined, r.total) };
}
