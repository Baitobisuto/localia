import "server-only";
import { cache } from "react";
import type { Carrera, Categoria, CategoriaEvento, ComercioDetalle, ComercioResumen, Descubrir, EventoDetalle, Filtros, IndiceCarreras, MunicipioConCoordenadas, PaginaEventos, PeriodoAgenda, Promocion, ResultadoCarreras } from "./types";
import type { TipoSolicitud } from "./solicitudes";

export const apiUrl = (process.env.API_URL ?? process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api").replace(/\/$/, "");

export class ErrorApi extends Error {
  constructor(public readonly estado: number) {
    super("No se ha podido consultar el directorio");
  }
}

// Caché en memoria del proceso SOLO para lecturas públicas y anónimas (el panel usa lib/api-admin, que nunca pasa por
// aquí). Las rutas son force-dynamic, así que Next ignora revalidate/unstable_cache: esta caché acota la carga y la
// latencia del backend (respuesta fresca 60 s; municipios y categorías, 5 min) y, si el backend falla o tarda, sirve la
// última respuesta correcta durante 1 h como máximo. Nunca guarda errores ni 404: sin copia válida, el fallo se propaga
// (error 5xx real, no una página vacía con 200).
const FRESCO_MS = 60_000, FRESCO_ESTABLE_MS = 300_000, RESPALDO_MS = 3_600_000, MAXIMO_ENTRADAS = 300;
const memoria = new Map<string, { datos: unknown; guardado: number }>();
const enCurso = new Map<string, Promise<unknown>>();

// Pide una ruta al backend con tiempo máximo de espera; lanza ErrorApi con el estado HTTP o 503 si no hay conexión.
async function pedirAlBackend<T>(ruta: string): Promise<T> {
  let respuesta: Response;
  try {
    respuesta = await fetch(`${apiUrl}${ruta}`, { cache: "no-store", signal: AbortSignal.timeout(8000) });
  } catch {
    console.error("operacion=consultar_catalogo resultado=conexion_fallida");
    throw new ErrorApi(503);
  }
  if (!respuesta.ok) {
    console.error(`operacion=consultar_catalogo estado=${respuesta.status}`);
    throw new ErrorApi(respuesta.status);
  }
  return respuesta.json() as Promise<T>;
}

// Centraliza las lecturas públicas: copia fresca de memoria, una sola petición simultánea por ruta y respaldo de la
// última respuesta válida ante fallos de conexión o 5xx (no ante 4xx, que son respuestas legítimas del backend).
async function consultarApi<T>(ruta: string): Promise<T> {
  const ahora = Date.now();
  const copia = memoria.get(ruta);
  const fresco = /^\/(municipios|categorias|eventos\/categorias)$/.test(ruta) ? FRESCO_ESTABLE_MS : FRESCO_MS;
  if (copia && ahora - copia.guardado < fresco) return copia.datos as T;
  let pendiente = enCurso.get(ruta) as Promise<T> | undefined;
  if (!pendiente) {
    pendiente = pedirAlBackend<T>(ruta).finally(() => enCurso.delete(ruta));
    enCurso.set(ruta, pendiente);
  }
  try {
    const datos = await pendiente;
    memoria.delete(ruta);
    memoria.set(ruta, { datos, guardado: Date.now() });
    if (memoria.size > MAXIMO_ENTRADAS) memoria.delete(memoria.keys().next().value!);
    return datos;
  } catch (error) {
    const recuperable = error instanceof ErrorApi && error.estado >= 500;
    if (recuperable && copia && ahora - copia.guardado < RESPALDO_MS) {
      console.error("operacion=consultar_catalogo resultado=respaldo_en_memoria");
      return copia.datos as T;
    }
    throw error;
  }
}

// Obtiene municipios una sola vez por renderizado de servidor.
export const obtenerMunicipios = cache(() => consultarApi<MunicipioConCoordenadas[]>("/municipios"));

// Obtiene categorías una sola vez por renderizado de servidor.
export const obtenerCategorias = cache(() => consultarApi<Categoria[]>("/categorias"));

// Serializa únicamente los filtros soportados y conserva su combinación.
export async function buscarComercios(filtros: Filtros = {}): Promise<ComercioResumen[]> {
  const parametros = new URLSearchParams();
  for (const clave of ["buscar", "categoria", "municipio", "destacado", "verificado"] as const) {
    if (filtros[clave]) parametros.set(clave, filtros[clave]);
  }
  return consultarApi<ComercioResumen[]>(`/comercios?${parametros}`);
}

// Resuelve la ficha con la ruta municipal cuando el municipio es conocido.
export const obtenerComercioPorSlug = cache((slug: string, municipio?: string) =>
  consultarApi<ComercioDetalle>(municipio
    ? `/municipios/${encodeURIComponent(municipio)}/comercios/${encodeURIComponent(slug)}`
    : `/comercios/${encodeURIComponent(slug)}`));

// Eventos publicados del periodo indicado con filtros opcionales (solo lectura; caché en memoria de 60 s).
export const obtenerEventos = cache((periodo: PeriodoAgenda = "proximos", municipio = "", categoria = "", gratis = false, tamano = 60) => {
  const q = new URLSearchParams({ periodo, municipio, categoria, gratis: String(gratis), tamano: String(tamano) });
  return consultarApi<PaginaEventos>(`/eventos?${q}`);
});

// Categorías activas de la agenda.
export const obtenerCategoriasEvento = cache(() => consultarApi<CategoriaEvento[]>("/eventos/categorias"));

// Próximos eventos publicados por municipio (umbral de indexación de las agendas municipales).
export const obtenerResumenAgenda = cache(() => consultarApi<{ municipio: string; proximos: number }[]>("/eventos/resumen-municipios"));

// Ficha pública de un evento publicado.
export const obtenerEvento = cache((municipio: string, slug: string) =>
  consultarApi<EventoDetalle>(`/municipios/${encodeURIComponent(municipio)}/eventos/${encodeURIComponent(slug)}`));

// Ruta vigente de una ficha cuyo slug cambió o que se fusionó con otra; undefined si no hay redirección registrada.
export async function buscarRedireccionComercio(municipio: string, slug: string): Promise<string | undefined> {
  try {
    const { ruta } = await consultarApi<{ ruta: string }>(`/redirecciones/comercios/${encodeURIComponent(municipio)}/${encodeURIComponent(slug)}`);
    return /^\/[a-z0-9-]+\/comercios\/[a-z0-9-]+$/.test(ruta) ? ruta : undefined;
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 404) return undefined;
    throw error;
  }
}

// Envía desde el servidor sin caché ni reintentos; identifica al visitante ante el límite del backend solo con token compartido.
export async function registrarSolicitud(tipo: TipoSolicitud | "evento", datos: Record<string, string | boolean>, ipVisitante?: string): Promise<void> {
  const token = process.env.SOLICITUDES_TOKEN_FRONTEND;
  const identificacion: Record<string, string> = token && ipVisitante ? { "X-Cliente-IP": ipVisitante, "X-Frontend-Token": token } : {};
  let respuesta: Response;
  try {
    respuesta = await fetch(`${apiUrl}/solicitudes-${tipo}`, {
      method: "POST", headers: { "Content-Type": "application/json", ...identificacion }, body: JSON.stringify(datos),
      cache: "no-store", signal: AbortSignal.timeout(30000),
    });
  } catch {
    throw new ErrorApi(503);
  }
  if (!respuesta.ok) throw new ErrorApi(respuesta.status);
}

// Reenvía un evento de medición agregada; identifica al visitante ante el límite de abuso solo con el token compartido.
export async function registrarMetrica(datos: Record<string, string | number>, ipVisitante: string | undefined, prueba: boolean): Promise<void> {
  const token = process.env.SOLICITUDES_TOKEN_FRONTEND;
  const identificacion: Record<string, string> = token && ipVisitante ? { "X-Cliente-IP": ipVisitante, "X-Frontend-Token": token } : {};
  await fetch(`${apiUrl}/analitica/eventos`, {
    method: "POST", headers: { "Content-Type": "application/json", ...identificacion, ...(prueba ? { "X-Trafico-Prueba": "1" } : {}) },
    body: JSON.stringify(datos), cache: "no-store", signal: AbortSignal.timeout(5000),
  });
}

// Secciones de descubrimiento y promociones vigentes (cada elemento indica su criterio o etiqueta).
export const obtenerDescubrir = cache((municipio = "") =>
  consultarApi<Descubrir>(`/descubrir${municipio ? `?municipio=${encodeURIComponent(municipio)}` : ""}`));
export const obtenerPromociones = cache((ubicacion: "INICIO" | "MUNICIPIO" | "CATEGORIA" | "AGENDA", municipio = "", categoria = "") =>
  consultarApi<Promocion[]>(`/promociones?${new URLSearchParams({ ubicacion, municipio, categoria })}`));

// Próximas carreras con los filtros de la API (solo los admitidos por lib/carreras; caché en memoria de 60 s).
export const buscarCarreras = cache((consulta: string) => consultarApi<ResultadoCarreras>(`/carreras?${consulta}`));

// Geografía oficial con el número de próximas carreras por ámbito (buscador, landings y sitemap).
export const obtenerIndiceCarreras = cache(() => consultarApi<IndiceCarreras>("/carreras/indice"));

// Capa deportiva de la ficha de un evento; undefined si el evento no es una carrera.
export const obtenerCarrera = cache(async (municipio: string, slug: string): Promise<Carrera | undefined> => {
  try {
    return await consultarApi<Carrera>(`/municipios/${encodeURIComponent(municipio)}/eventos/${encodeURIComponent(slug)}/carrera`);
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 404) return undefined;
    throw error;
  }
});

// Ediciones que contienen los recorridos indicados (comparador; como máximo 3 ids numéricos).
export const compararRecorridos = cache((ids: string) => consultarApi<Carrera[]>(`/carreras/comparar?recorridos=${encodeURIComponent(ids)}`));

// Municipios oficiales del INE (todas las poblaciones de España, con o sin carreras) para resolver un texto libre.
export type MunicipioOficial = { codigoIne: string; nombre: string; provincia: string; provinciaSlug: string; comunidad: string; comunidadSlug: string; slugPublicado: string | null };
export const buscarMunicipiosOficiales = cache((texto: string) => consultarApi<MunicipioOficial[]>(`/geografia/municipios?q=${encodeURIComponent(texto)}&limite=8`));

// Recordatorios de carreras (escritura pública limitada por IP en el backend). La IP la fija la plataforma, como en las solicitudes.
export type EstadoSuscripcion = { estado: "PENDIENTE" | "CONFIRMADA" | "BAJA"; titulo: string | null; rutaFicha: string | null; tipos: string[] };

async function postRecordatorio<T>(ruta: string, cuerpo: unknown, ipVisitante?: string): Promise<T | undefined> {
  const token = process.env.SOLICITUDES_TOKEN_FRONTEND;
  const identificacion: Record<string, string> = token && ipVisitante ? { "X-Cliente-IP": ipVisitante, "X-Frontend-Token": token } : {};
  let respuesta: Response;
  try {
    respuesta = await fetch(`${apiUrl}/recordatorios${ruta}`, {
      method: "POST", headers: { "Content-Type": "application/json", ...identificacion }, body: JSON.stringify(cuerpo),
      cache: "no-store", signal: AbortSignal.timeout(15000),
    });
  } catch {
    throw new ErrorApi(503);
  }
  if (!respuesta.ok) throw new ErrorApi(respuesta.status);
  return respuesta.status === 202 ? undefined : await respuesta.json() as T;
}

export async function suscribirRecordatorio(datos: { eventoId: number; email: string; tipos: string[]; consentimiento: boolean }, ip?: string): Promise<void> {
  await postRecordatorio<void>("", datos, ip);
}

export async function confirmarRecordatorio(token: string, ip?: string): Promise<EstadoSuscripcion> {
  return (await postRecordatorio<EstadoSuscripcion>("/confirmar", { token }, ip))!;
}

export async function bajaRecordatorio(token: string, ip?: string): Promise<EstadoSuscripcion> {
  return (await postRecordatorio<EstadoSuscripcion>("/baja", { token }, ip))!;
}
