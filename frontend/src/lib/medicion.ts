// Medición agregada sin cookies ni identificadores: cada llamada envía un único evento anónimo al propio dominio.
// No se mide si el navegador pide no ser rastreado (GPC o Do Not Track) o si la persona lo ha desactivado en /privacidad.

export type TipoMetrica = "VISTA_PAGINA" | "VISTA_COMERCIO" | "VISTA_EVENTO" | "VISTA_MUNICIPIO" | "BUSQUEDA" | "CLIC_LLAMAR" | "CLIC_WHATSAPP"
  | "CLIC_COMO_LLEGAR" | "CLIC_WEB" | "CLIC_INSCRIPCION" | "CLIC_COMPARTIR" | "IMPRESION_PROMOCION";
export type EventoMetrica = { tipo: TipoMetrica; comercioId?: number; eventoId?: number; municipio?: string; categoria?: string; campanaId?: number; origen?: string };

export const CLAVE_NO_MEDIR = "proximolar-no-medir";
const ORIGENES = ["whatsapp", "facebook", "instagram", "qr", "cartel", "boletin"];

// Respeta las preferencias de privacidad del navegador y de la persona.
export function medicionPermitida(): boolean {
  if (typeof window === "undefined") return false;
  const nav = navigator as Navigator & { globalPrivacyControl?: boolean };
  if (nav.globalPrivacyControl || nav.doNotTrack === "1") return false;
  try { return localStorage.getItem(CLAVE_NO_MEDIR) !== "1"; } catch { return true; }
}

// Canal de llegada declarado en el enlace (?o=whatsapp…), de una lista cerrada; cualquier otro valor cuenta como «otro».
export function origenDeclarado(): string {
  const o = new URLSearchParams(window.location.search).get("o");
  return !o ? "directo" : ORIGENES.includes(o) ? o : "otro";
}

// Campaña de la que procede la visita (?c=id), solo si es un número.
export function campanaDeclarada(): number | undefined {
  const c = new URLSearchParams(window.location.search).get("c");
  return c && /^\d{1,12}$/.test(c) ? Number(c) : undefined;
}

// Envía el evento sin bloquear la navegación; los fallos se ignoran.
export function medir(evento: EventoMetrica): void {
  if (!medicionPermitida()) return;
  const cuerpo = JSON.stringify({ origen: origenDeclarado(), campanaId: campanaDeclarada(), ...evento });
  try {
    if (navigator.sendBeacon?.("/api/metrica", new Blob([cuerpo], { type: "application/json" }))) return;
    void fetch("/api/metrica", { method: "POST", body: cuerpo, headers: { "Content-Type": "application/json" }, keepalive: true }).catch(() => undefined);
  } catch { /* la medición nunca rompe la página */ }
}
