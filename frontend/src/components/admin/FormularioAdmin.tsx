"use client";

import { startTransition, useActionState, useSyncExternalStore, type ReactNode } from "react";
import type { EstadoFormulario } from "@/lib/tipos-admin";

type Accion = (previo: EstadoFormulario, formulario: FormData) => Promise<EstadoFormulario>;

// Completa el texto de confirmación: {seleccionados} es el número de casillas «ids» marcadas y {accion}, el texto visible de
// la opción elegida en el campo «accion». Así una operación masiva confirma qué hará y sobre cuántos elementos.
function textoConfirmacion(plantilla: string, datos: FormData, formulario: HTMLFormElement): string {
  const campo = formulario.elements.namedItem("accion");
  const accion = campo instanceof HTMLSelectElement ? campo.selectedOptions[0]?.text ?? "" : "";
  return plantilla.replaceAll("{seleccionados}", String(datos.getAll("ids").length)).replaceAll("{accion}", accion);
}

const sinSuscripcion = () => () => {};

// Indica si el componente ya está hidratado (false en el HTML del servidor y antes de que cargue React).
function useHidratado(): boolean {
  return useSyncExternalStore(sinSuscripcion, () => true, () => false);
}

// Formulario genérico del panel. El atributo action apunta a la acción de servidor, de modo que el HTML sin hidratar envía
// por POST a esa acción y nunca por GET (los campos no pueden acabar en la URL). Ya hidratado, envía sin vaciar los campos,
// pide confirmación en acciones delicadas (que quedan deshabilitadas mientras no haya JavaScript), evita envíos duplicados
// y anuncia el resultado a lectores de pantalla. Con id, otros controles de la página pueden unirse al formulario con el
// atributo form (casillas de selección masiva dentro de una tabla).
export function FormularioAdmin({ accion, children, boton, confirmar, peligro, className = "admin-form", botonClase, id }:
  { accion: Accion; children?: ReactNode; boton: string; confirmar?: string; peligro?: boolean; className?: string; botonClase?: string; id?: string }) {
  const [estado, despachar, pendiente] = useActionState(accion, {});
  const hidratado = useHidratado();
  const pequeno = botonClase ?? (className.includes("admin-acciones") ? "button-pequeno" : "");
  const lista = estado.detalles?.length ? <ul className="admin-detalles">{estado.detalles.map((d, i) => <li key={i}>{d}</li>)}</ul> : null;
  return <form id={id} className={className} action={despachar} aria-busy={pendiente} onSubmit={evento => {
    // Ya hidratado, el envío lo gestiona este manejador: así React no restablece los campos tras un error.
    evento.preventDefault();
    if (pendiente) return;
    const datos = new FormData(evento.currentTarget);
    if (confirmar && !window.confirm(textoConfirmacion(confirmar, datos, evento.currentTarget))) return;
    startTransition(() => despachar(datos));
  }}>
    {children}
    {estado.error && <div className="admin-error" role="alert"><p>{estado.error}</p>{lista}</div>}
    {estado.ok && <div className="admin-ok" role="status"><p>{estado.ok}</p>{!estado.error && lista}</div>}
    <button type="submit" className={`button${peligro ? " button-peligro" : ""}${pequeno ? ` ${pequeno}` : ""}`}
      disabled={pendiente || (Boolean(confirmar) && !hidratado)} aria-disabled={pendiente || undefined}>
      {pendiente ? "Guardando…" : boton}</button>
  </form>;
}
