"use client";

import { useState, useSyncExternalStore } from "react";
import { medir } from "@/lib/medicion";
import { Icono } from "./Icono";

const sinSuscripcion = () => () => undefined;

// Botones para compartir un plan: el menú nativo del móvil (si el navegador lo ofrece), WhatsApp y copiar el enlace.
// Cada uso cuenta como «compartir» en la medición agregada (sin datos personales).
export function CompartirEvento({ url, titulo, texto, whatsapp, eventoId }: { url: string; titulo: string; texto: string; whatsapp: string; eventoId: number }) {
  const [estado, setEstado] = useState("");
  const nativo = useSyncExternalStore(sinSuscripcion, () => typeof navigator.share === "function", () => false);
  const compartir = async () => {
    try { await navigator.share({ title: titulo, text: texto, url }); medir({ tipo: "CLIC_COMPARTIR", eventoId }); }
    catch { /* cancelado por la persona */ }
  };
  const copiar = async () => {
    try { await navigator.clipboard.writeText(url); setEstado("Enlace copiado"); medir({ tipo: "CLIC_COMPARTIR", eventoId }); }
    catch { setEstado("No se ha podido copiar: copia la dirección del navegador"); }
  };
  return <div className="compartir" aria-label="Compartir este plan" role="group">
    <span className="compartir-titulo">Compártelo</span>
    <a className="button boton-whatsapp" data-medir="CLIC_COMPARTIR" href={whatsapp} target="_blank" rel="noopener noreferrer"><Icono nombre="chat" size={18}/>WhatsApp</a>
    <button type="button" className="button button-outline" onClick={copiar}><Icono nombre="link" size={18}/>Copiar enlace</button>
    {nativo && <button type="button" className="button button-outline" onClick={compartir}><Icono nombre="share" size={18}/>Más opciones</button>}
    <span className="compartir-estado" role="status">{estado}</span>
  </div>;
}
