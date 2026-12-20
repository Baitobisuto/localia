"use server";

import { revalidatePath } from "next/cache";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario } from "@/lib/tipos-admin";
import { casilla, entero, numero, texto } from "@/lib/formulario-admin";

const MAXIMO_RECORRIDOS = 12;

// Convierte el formulario en CarreraEntradaDto. Los recorridos sin nombre se ignoran (así se eliminan); la distancia se
// escribe en km y viaja en metros. Lo que no consta va a null: nunca se rellena con supuestos.
function datosCarrera(f: FormData) {
  const filas = Math.min(entero(f, "filas") ?? 0, MAXIMO_RECORRIDOS);
  const recorridos = [];
  for (let i = 0; i < filas; i++) {
    const nombre = texto(f, `r${i}_nombre`);
    if (!nombre) continue;
    const km = numero(f, `r${i}_km`);
    recorridos.push({
      nombre, orden: recorridos.length, modalidad: texto(f, `r${i}_modalidad`) === "MARCHA" ? "MARCHA" : "CARRERA",
      distanciaM: km === null ? null : Math.round(km * 1000), desnivelPositivoM: entero(f, `r${i}_desnivel`),
      horaSalida: texto(f, `r${i}_hora`) || null, precioMin: numero(f, `r${i}_precioMin`), precioMax: numero(f, `r${i}_precioMax`),
      notaPrecio: texto(f, `r${i}_notaPrecio`) || null, terreno: texto(f, `r${i}_terreno`) || null,
      urlGpx: texto(f, `r${i}_urlGpx`) || null, nota: texto(f, `r${i}_nota`) || null,
    });
  }
  return {
    disciplina: texto(f, "disciplina") || null, serie: texto(f, "serie"), nucleo: texto(f, "nucleo"),
    nocturna: casilla(f, "nocturna"), solidaria: casilla(f, "solidaria"), infantil: casilla(f, "infantil"), sanSilvestre: casilla(f, "sanSilvestre"),
    fechaConfirmada: casilla(f, "fechaConfirmada"), estadoInscripcion: texto(f, "estadoInscripcion") || "DESCONOCIDO",
    inscripcionAbre: texto(f, "inscripcionAbre") || null, inscripcionCierra: texto(f, "inscripcionCierra") || null,
    inscripcionCierraHora: texto(f, "inscripcionCierraHora") || null, urlInscripcion: texto(f, "urlInscripcion") || null,
    urlReglamento: texto(f, "urlReglamento") || null, urlResultados: texto(f, "urlResultados") || null, nota: texto(f, "nota") || null,
    fuenteUrl: texto(f, "fuenteUrl"), fechaVerificacion: texto(f, "fechaVerificacion") || null, recorridos,
  };
}

// Guarda la capa revisada (queda en la auditoría como EDITAR_CARRERA).
export async function guardarCarrera(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("PUT", `/eventos/${id}/carrera`, datosCarrera(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/eventos/${id}/carrera`);
  return { ok: "Datos de carrera guardados." };
}

// Retira la capa revisada, excluye el evento de /carreras o deshace la exclusión (todo auditado en el backend).
export async function accionCarrera(id: number, accion: "retirar" | "excluir" | "readmitir", _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try {
    if (accion === "retirar") await peticionAdmin("DELETE", `/eventos/${id}/carrera`);
    if (accion === "excluir") await peticionAdmin("PUT", `/eventos/${id}/carrera/exclusion`, { motivo: texto(f, "motivo") });
    if (accion === "readmitir") await peticionAdmin("DELETE", `/eventos/${id}/carrera/exclusion`);
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/eventos/${id}/carrera`);
  return { ok: "Hecho." };
}

type AnalisisGpx = { puntos: number; distanciaM: number; desnivelPositivoM: number | null; desnivelNegativoM: number | null;
  altitudMinM: number | null; altitudMaxM: number | null; circular: boolean; nombre: string | null; metodo: string };

// Analiza un GPX oficial sin guardarlo y devuelve las cifras calculadas para que el editor decida si las publica.
export async function analizarGpx(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const fichero = f.get("gpx");
  if (!(fichero instanceof File) || fichero.size === 0) return { error: "Elige un fichero GPX." };
  if (fichero.size > 5 * 1024 * 1024) return { error: "El GPX supera 5 MB." };
  const envio = new FormData();
  envio.set("gpx", fichero, "recorrido.gpx");
  try {
    const a = await peticionAdmin<AnalisisGpx>("POST", "/carreras/gpx/analizar", envio);
    const km = (a.distanciaM / 1000).toLocaleString("es-ES", { maximumFractionDigits: 2 });
    return { ok: `${a.nombre ? `«${a.nombre}»: ` : ""}${km} km calculados`, detalles: [
      a.desnivelPositivoM === null ? "Desnivel: el GPX no trae altitudes suficientes (no se calcula)." : `Desnivel positivo ${a.desnivelPositivoM} m, negativo ${a.desnivelNegativoM} m; altitud de ${a.altitudMinM} a ${a.altitudMaxM} m.`,
      `${a.puntos} puntos${a.circular ? "; recorrido circular" : ""}.`, a.metodo,
      "Publica solo un GPX de la organización o con permiso, y prefiere las cifras oficiales si existen."] };
  } catch (error) { return { error: mensajeError(error) }; }
}
