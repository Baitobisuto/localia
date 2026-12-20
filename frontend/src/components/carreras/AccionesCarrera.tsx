"use client";

import Link from "next/link";
import { useSyncExternalStore } from "react";
import { CLAVE_COMPARAR, CLAVE_GUARDADAS, MAXIMO_COMPARAR, escribirLista, instantanea, leerLista, suscribir,
  type CarreraGuardada, type RecorridoComparado } from "@/lib/carreras-locales";
import { Icono } from "../Icono";

const sinDatos = () => "[]";

// Botón «Guardar» de una edición en «Mis carreras» (solo en este navegador, sin cuenta).
export function BotonGuardar({ carrera }: { carrera: Omit<CarreraGuardada, "guardadaEl"> }) {
  const lista = JSON.parse(useSyncExternalStore(suscribir, () => instantanea(CLAVE_GUARDADAS), sinDatos)) as CarreraGuardada[];
  const guardada = lista.some(c => c.eventoId === carrera.eventoId);
  const alternar = () => {
    const actual = leerLista<CarreraGuardada>(CLAVE_GUARDADAS);
    escribirLista(CLAVE_GUARDADAS, guardada ? actual.filter(c => c.eventoId !== carrera.eventoId)
      : [...actual, { ...carrera, guardadaEl: new Date().toISOString().slice(0, 10) }].slice(-100));
  };
  return <button type="button" className={`button ${guardada ? "" : "button-outline"}`} aria-pressed={guardada} onClick={alternar}>
    <Icono nombre="heart" size={17}/>{guardada ? "Guardada" : "Guardar"}</button>;
}

// Casilla «Comparar» de un recorrido (máximo 3). Al llegar al máximo, las demás quedan desactivadas con su motivo.
export function CasillaComparar({ id, etiqueta }: RecorridoComparado) {
  const lista = JSON.parse(useSyncExternalStore(suscribir, () => instantanea(CLAVE_COMPARAR), sinDatos)) as RecorridoComparado[];
  const marcado = lista.some(r => r.id === id);
  const lleno = !marcado && lista.length >= MAXIMO_COMPARAR;
  const cambiar = () => {
    const actual = leerLista<RecorridoComparado>(CLAVE_COMPARAR);
    escribirLista(CLAVE_COMPARAR, marcado ? actual.filter(r => r.id !== id) : [...actual, { id, etiqueta }].slice(-MAXIMO_COMPARAR));
  };
  return <label className="cr-comparar" title={lleno ? `Puedes comparar hasta ${MAXIMO_COMPARAR} recorridos` : undefined}>
    <input type="checkbox" checked={marcado} disabled={lleno} onChange={cambiar}/> Comparar</label>;
}

// Barra fija con los recorridos elegidos y el enlace al comparador (aparece con al menos uno).
export function BarraComparar() {
  const lista = JSON.parse(useSyncExternalStore(suscribir, () => instantanea(CLAVE_COMPARAR), sinDatos)) as RecorridoComparado[];
  if (lista.length === 0) return null;
  return <div className="cr-barra-comparar" role="region" aria-label="Recorridos para comparar">
    <span>{lista.length} de {MAXIMO_COMPARAR}: {lista.map(r => r.etiqueta).join(" · ")}</span>
    <div>
      <button type="button" className="text-link" onClick={() => escribirLista(CLAVE_COMPARAR, [])}>Vaciar</button>
      {lista.length >= 2 ? <Link className="button" href={`/carreras/comparar?r=${lista.map(r => r.id).join(",")}`}>Comparar<Icono nombre="arrow" size={16}/></Link>
        : <span className="cr-ayuda">Elige otro recorrido para comparar</span>}
    </div>
  </div>;
}
