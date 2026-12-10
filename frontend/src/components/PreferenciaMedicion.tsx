"use client";

import { useState, useSyncExternalStore } from "react";
import { CLAVE_NO_MEDIR } from "@/lib/medicion";
import { EVENTO_CONSENTIMIENTO } from "@/lib/consentimiento";

// Lee la marca local; null si el almacenamiento no está disponible (o durante el renderizado en servidor).
function leer(): boolean | null {
  try { return localStorage.getItem(CLAVE_NO_MEDIR) === "1"; } catch { return null; }
}

function suscribir(aviso: () => void): () => void {
  window.addEventListener("storage", aviso);
  return () => window.removeEventListener("storage", aviso);
}

// Permite desactivar la medición propia y Google Analytics en este navegador (solo una marca local, sin enviarla a ningún servidor).
export function PreferenciaMedicion() {
  const [, refrescar] = useState(0);
  const desactivada = useSyncExternalStore(suscribir, leer, () => null);
  if (desactivada === null) return null;
  const cambiar = () => {
    try { if (desactivada) localStorage.removeItem(CLAVE_NO_MEDIR); else localStorage.setItem(CLAVE_NO_MEDIR, "1"); } catch { /* sin almacenamiento */ }
    // «No medir» también desactiva Google Analytics en la página abierta (y borra sus cookies).
    window.dispatchEvent(new Event(EVENTO_CONSENTIMIENTO));
    refrescar(n => n + 1);
  };
  return <p>
    <button type="button" className="button button-outline" onClick={cambiar} aria-pressed={desactivada}>
      {desactivada ? "Volver a permitir la medición en este navegador" : "No medir mis visitas en este navegador"}</button>
    <span role="status" className="small-note"> {desactivada ? "La medición está desactivada en este navegador." : ""}</span>
  </p>;
}
