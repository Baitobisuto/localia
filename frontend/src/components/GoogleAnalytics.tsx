"use client";

import { useEffect, useSyncExternalStore } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { guardarConsentimiento, leerConsentimiento, referrerSeguro, senalPrivacidad, rutaExcluida, suscribirConsentimiento, urlSegura, type Consentimiento } from "@/lib/consentimiento";

type Gtag = (...args: unknown[]) => void;
type VentanaGa = Window & { dataLayer?: unknown[]; gtag?: Gtag } & Record<string, unknown>;

let cargado = false;
let ultimaUrl = "";

// Carga gtag.js una sola vez, con Consent Mode v2 denegado por defecto y solo la estadística concedida.
// Sin señales de Google, sin personalización de anuncios y sin page_view automático (se envía uno por navegación).
function cargar(id: string): void {
  const w = window as unknown as VentanaGa;
  w[`ga-disable-${id}`] = false;
  if (cargado) { w.gtag?.("consent", "update", { analytics_storage: "granted" }); return; }
  cargado = true;
  w.dataLayer = w.dataLayer ?? [];
  // gtag.js exige el objeto arguments, no un array.
  // eslint-disable-next-line prefer-rest-params
  w.gtag = function gtag() { (w.dataLayer as unknown[]).push(arguments); } as Gtag;
  w.gtag("consent", "default", { analytics_storage: "denied", ad_storage: "denied", ad_user_data: "denied", ad_personalization: "denied" });
  w.gtag("consent", "update", { analytics_storage: "granted" });
  w.gtag("js", new Date());
  w.gtag("config", id, { send_page_view: false, allow_google_signals: false, allow_ad_personalization_signals: false,
    page_location: urlSegura(window.location), page_referrer: referrerSeguro(document.referrer, window.location.origin),
    cookie_flags: "SameSite=Lax;Secure" });
  const s = document.createElement("script");
  s.async = true;
  s.src = `https://www.googletagmanager.com/gtag/js?id=${encodeURIComponent(id)}`;
  document.head.appendChild(s);
}

// Retirada o rechazo: deniega, desactiva el envío y borra las cookies _ga del dominio, haya o no script cargado en esta página.
function retirar(id: string): void {
  const w = window as unknown as VentanaGa;
  w[`ga-disable-${id}`] = true;
  w.gtag?.("consent", "update", { analytics_storage: "denied" });
  if (!document.cookie.includes("_ga")) { ultimaUrl = ""; return; }
  const dominio = window.location.hostname.split(".").slice(-2).join(".");
  for (const nombre of document.cookie.split(";").map(c => c.split("=")[0].trim()).filter(n => n === "_ga" || n.startsWith("_ga_"))) {
    for (const d of ["", `; domain=${window.location.hostname}`, `; domain=.${dominio}`]) document.cookie = `${nombre}=; Max-Age=0; path=/${d}`;
  }
  ultimaUrl = "";
}

const servidor = (): Consentimiento | null => null;

// Google Analytics 4 con consentimiento previo. Solo se monta en el despliegue de producción con un ID válido (lo decide el
// layout) y solo actúa en el dominio público; nunca en /admin. Envía un único page_view por URL saneada para no duplicar
// vistas en la navegación del App Router (la opción de historial de la medición mejorada debe estar desactivada en GA4).
export function GoogleAnalytics({ id, dominio }: { id: string; dominio: string }) {
  const ruta = usePathname();
  const estado = useSyncExternalStore(suscribirConsentimiento, leerConsentimiento, servidor);
  const activo = typeof window !== "undefined" && window.location.hostname === dominio && !rutaExcluida(ruta);

  useEffect(() => {
    if (!activo) return;
    if (estado === "aceptado") cargar(id);
    // Rechazo, retirada o elección caducada: nada activo y sin cookies _ga hasta una nueva aceptación.
    else if (estado !== null) retirar(id);
  }, [activo, estado, id]);

  useEffect(() => {
    if (!activo || estado !== "aceptado") return;
    const url = urlSegura(window.location);
    if (url === ultimaUrl) return;
    // En la navegación del App Router el referrer es la página anterior (ya saneada); en la primera, document.referrer saneado.
    const referrer = ultimaUrl || referrerSeguro(document.referrer, window.location.origin);
    ultimaUrl = url;
    const w = window as unknown as VentanaGa;
    w.gtag?.("set", { page_location: url, page_referrer: referrer });
    w.gtag?.("event", "page_view", { page_location: url, page_referrer: referrer });
  }, [activo, estado, ruta]);

  if (!activo || estado !== "pendiente") return null;
  return <section className="aviso-cookies" role="region" aria-label="Cookies de estadística">
    <p>¿Nos permites usar cookies de <strong>Google Analytics</strong> para saber, de forma estadística, cómo se usa la web? Son opcionales y
      no se activan si no aceptas. <Link href="/privacidad#cookies" className="text-link">Más información</Link>.</p>
    <div className="aviso-cookies-botones">
      <button type="button" className="button button-outline" onClick={() => guardarConsentimiento(false)}>Rechazar</button>
      <button type="button" className="button button-outline" onClick={() => guardarConsentimiento(true)}>Aceptar</button>
    </div>
  </section>;
}

// Controles de /privacidad para cambiar o retirar el consentimiento en cualquier momento.
export function PreferenciaCookies() {
  const estado = useSyncExternalStore(suscribirConsentimiento, leerConsentimiento, servidor);
  if (estado === null) return null;
  const senal = senalPrivacidad();
  return <div>
    <p role="status">Estado en este navegador: <strong>{estado === "aceptado" ? "aceptadas" : estado === "rechazado" ? "rechazadas" : "sin decidir (desactivadas)"}</strong>.</p>
    <p className="aviso-cookies-botones">
      <button type="button" className="button button-outline" onClick={() => guardarConsentimiento(true)} aria-pressed={estado === "aceptado"}>Aceptar cookies de estadística</button>
      <button type="button" className="button button-outline" onClick={() => guardarConsentimiento(false)} aria-pressed={estado === "rechazado"}>Rechazar o retirar el consentimiento</button>
    </p>
    {senal && <p className="small-note">Si tu navegador envía Global Privacy Control o Do Not Track, o has elegido «No medir», Google Analytics no se carga aunque aceptes.</p>}
  </div>;
}
