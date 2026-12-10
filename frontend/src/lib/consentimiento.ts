// Consentimiento de cookies de estadística (Google Analytics 4). Desactivado por defecto: sin una aceptación expresa
// guardada en este navegador no se carga ningún script de Google. La elección se guarda solo en localStorage.
import { CLAVE_NO_MEDIR } from "./medicion";

export const CLAVE_CONSENTIMIENTO = "proximolar-cookies-estadistica";
export const EVENTO_CONSENTIMIENTO = "proximolar:consentimiento";
// Si cambia el alcance de lo que se pide (otra herramienta, otra finalidad), se sube la versión y se vuelve a preguntar.
const VERSION = "1";
export type Consentimiento = "aceptado" | "rechazado" | "pendiente";

// GPC, Do Not Track o «No medir» en /privacidad equivalen a un rechazo y no se pregunta.
export function senalPrivacidad(): boolean {
  const nav = navigator as Navigator & { globalPrivacyControl?: boolean };
  if (nav.globalPrivacyControl || nav.doNotTrack === "1") return true;
  try { return localStorage.getItem(CLAVE_NO_MEDIR) === "1"; } catch { return false; }
}

// Estado actual; si el almacenamiento no está disponible se trata como pendiente (y nada se carga).
export function leerConsentimiento(): Consentimiento {
  if (senalPrivacidad()) return "rechazado";
  try {
    const v = localStorage.getItem(CLAVE_CONSENTIMIENTO);
    if (v === `${VERSION}:aceptado`) return "aceptado";
    if (v === `${VERSION}:rechazado`) return "rechazado";
  } catch { /* sin almacenamiento */ }
  return "pendiente";
}

// Guarda la elección y avisa a los componentes de la página (aceptar, rechazar o retirar en cualquier momento).
export function guardarConsentimiento(aceptado: boolean): void {
  try { localStorage.setItem(CLAVE_CONSENTIMIENTO, `${VERSION}:${aceptado ? "aceptado" : "rechazado"}`); } catch { /* sin almacenamiento */ }
  window.dispatchEvent(new Event(EVENTO_CONSENTIMIENTO));
}

// Suscripción para useSyncExternalStore: cambios en esta pestaña y en otras.
export function suscribirConsentimiento(aviso: () => void): () => void {
  window.addEventListener(EVENTO_CONSENTIMIENTO, aviso);
  window.addEventListener("storage", aviso);
  return () => { window.removeEventListener(EVENTO_CONSENTIMIENTO, aviso); window.removeEventListener("storage", aviso); };
}

// Parámetros de consulta que se conservan en la URL enviada a Google: solo el canal (?o=) y la campaña (?c=) declarados.
// Todo lo demás (texto buscado, filtros, datos de formularios) se elimina antes de enviar nada.
export function urlSegura(ubicacion: Location | URL): string {
  const conservar = new URLSearchParams();
  const actual = new URLSearchParams(ubicacion.search);
  const o = actual.get("o"), c = actual.get("c");
  if (o && /^[a-z]{1,20}$/.test(o)) conservar.set("o", o);
  if (c && /^\d{1,12}$/.test(c)) conservar.set("c", c);
  const q = conservar.toString();
  return `${ubicacion.origin}${ubicacion.pathname}${q ? `?${q}` : ""}`;
}

// Referrer seguro: del propio sitio, saneado como la URL; de otro sitio, solo su origen; vacío si no hay o no es válido.
export function referrerSeguro(referrer: string, origenPropio: string): string {
  try {
    const u = new URL(referrer);
    if (u.protocol !== "https:" && u.protocol !== "http:") return "";
    return u.origin === origenPropio ? urlSegura(u) : `${u.origin}/`;
  } catch { return ""; }
}

// Ruta excluida de Google Analytics (panel de administración y sus APIs).
export function rutaExcluida(ruta: string): boolean {
  return ruta === "/admin" || ruta.startsWith("/admin/") || ruta.startsWith("/api/");
}
