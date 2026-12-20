// Datos que se guardan solo en este navegador (sin cuenta): carreras guardadas, recorridos para comparar y la última
// búsqueda (lugar aproximado y filtros, nunca coordenadas). Se pueden borrar desde «Mis carreras».

export const CLAVE_GUARDADAS = "proximolar-carreras-guardadas";
export const CLAVE_COMPARAR = "proximolar-carreras-comparar";
export const CLAVE_PREFERENCIAS = "proximolar-carreras-preferencias";
export const EVENTO_CAMBIO = "proximolar-carreras-cambio";
export const MAXIMO_COMPARAR = 3;

export type CarreraGuardada = { eventoId: number; ruta: string; titulo: string; fecha: string; lugar: string; guardadaEl: string };
export type RecorridoComparado = { id: number; etiqueta: string };

// Lee una lista del almacenamiento local tolerando datos corruptos o un navegador sin almacenamiento.
export function leerLista<T>(clave: string): T[] {
  try { const v = JSON.parse(localStorage.getItem(clave) ?? "[]"); return Array.isArray(v) ? v as T[] : []; } catch { return []; }
}

// Guarda la lista y avisa a los demás componentes de la página.
export function escribirLista<T>(clave: string, lista: T[]): void {
  try { localStorage.setItem(clave, JSON.stringify(lista)); } catch { /* almacenamiento no disponible */ }
  window.dispatchEvent(new Event(EVENTO_CAMBIO));
}

// Suscripción a cambios propios y de otras pestañas (para useSyncExternalStore).
export function suscribir(aviso: () => void): () => void {
  window.addEventListener(EVENTO_CAMBIO, aviso);
  window.addEventListener("storage", aviso);
  return () => { window.removeEventListener(EVENTO_CAMBIO, aviso); window.removeEventListener("storage", aviso); };
}

// Lectura cruda (cadena estable) para useSyncExternalStore; en el servidor, vacía.
export function instantanea(clave: string): string {
  try { return localStorage.getItem(clave) ?? "[]"; } catch { return "[]"; }
}
