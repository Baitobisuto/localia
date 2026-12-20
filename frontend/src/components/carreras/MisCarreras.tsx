"use client";

import Link from "next/link";
import { useSyncExternalStore } from "react";
import { diaYMes } from "@/lib/agenda";
import { CLAVE_GUARDADAS, CLAVE_COMPARAR, CLAVE_PREFERENCIAS, escribirLista, instantanea, suscribir, type CarreraGuardada } from "@/lib/carreras-locales";

// Carreras guardadas en este navegador. Muestra lo que se guardó (con su fecha, también como indicador compacto) y enlaza
// a la ficha, que tiene los datos al día.
export function MisCarreras() {
  const lista = JSON.parse(useSyncExternalStore(suscribir, () => instantanea(CLAVE_GUARDADAS), () => "null")) as CarreraGuardada[] | null;
  if (lista === null) return <p>Cargando tus carreras…</p>;
  const hoy = new Date().toISOString().slice(0, 10);
  const proximas = lista.filter(c => c.fecha >= hoy).sort((a, b) => a.fecha.localeCompare(b.fecha));
  const pasadas = lista.filter(c => c.fecha < hoy);
  const borrarTodo = () => {
    escribirLista(CLAVE_GUARDADAS, []);
    escribirLista(CLAVE_COMPARAR, []);
    try { localStorage.removeItem(CLAVE_PREFERENCIAS); } catch { /* nada */ }
  };
  if (lista.length === 0) return <section className="cr-vacio"><p>Aún no has guardado ninguna carrera. Pulsa «Guardar» en la ficha de una carrera
    y aparecerá aquí, solo en este navegador.</p><p><Link className="button" href="/carreras">Buscar carreras</Link></p></section>;
  const item = (c: CarreraGuardada) => { const f = diaYMes(c.fecha); return <li key={c.eventoId}>
    <span className="cr-fecha" aria-hidden="true"><small>{f.semana}</small><strong>{f.dia}</strong><small>{f.mes}</small></span>
    <div><Link href={c.ruta}>{c.titulo}</Link><span>{c.fecha.split("-").reverse().join("/")} · {c.lugar}</span></div>
    <button type="button" className="text-link" onClick={() => escribirLista(CLAVE_GUARDADAS, lista.filter(x => x.eventoId !== c.eventoId))}>Quitar<span className="sr-only"> {c.titulo}</span></button></li>; };
  return <>
    {proximas.length > 0 && <section><h2>Próximas</h2><ul className="cr-guardadas">{proximas.map(item)}</ul></section>}
    {pasadas.length > 0 && <section><h2>Ya celebradas</h2><ul className="cr-guardadas">{pasadas.map(item)}</ul></section>}
    <p className="cr-nota">Datos guardados al pulsar «Guardar»; abre la ficha para ver fechas, cambios o cancelaciones al día.
      {" "}<button type="button" className="text-link" onClick={borrarTodo}>Borrar todo lo guardado en este navegador</button></p>
  </>;
}
