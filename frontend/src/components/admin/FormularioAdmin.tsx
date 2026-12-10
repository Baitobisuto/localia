"use client";

import { startTransition, useActionState, useSyncExternalStore, type ReactNode } from "react";
import type { EstadoFormulario } from "@/lib/tipos-admin";

type Accion = (previo: EstadoFormulario, formulario: FormData) => Promise<EstadoFormulario>;

const sinSuscripcion = () => () => {};

// Indica si el componente ya está hidratado (false en el HTML del servidor y antes de que cargue React).
function useHidratado(): boolean {
  return useSyncExternalStore(sinSuscripcion, () => true, () => false);
}

// Formulario genérico del panel. El atributo action apunta a la acción de servidor, de modo que el HTML sin hidratar envía
// por POST a esa acción y nunca por GET (los campos no pueden acabar en la URL). Ya hidratado, envía sin vaciar los campos,
// pide confirmación en acciones delicadas (que quedan deshabilitadas mientras no haya JavaScript), evita envíos duplicados
// y anuncia el resultado a lectores de pantalla.
export function FormularioAdmin({ accion, children, boton, confirmar, peligro, className = "admin-form", botonClase }:
  { accion: Accion; children?: ReactNode; boton: string; confirmar?: string; peligro?: boolean; className?: string; botonClase?: string }) {
  const [estado, despachar, pendiente] = useActionState(accion, {});
  const hidratado = useHidratado();
  const pequeno = botonClase ?? (className.includes("admin-acciones") ? "button-pequeno" : "");
  return <form className={className} action={despachar} aria-busy={pendiente} onSubmit={evento => {
    // Ya hidratado, el envío lo gestiona este manejador: así React no restablece los campos tras un error.
    evento.preventDefault();
    if (pendiente) return;
    if (confirmar && !window.confirm(confirmar)) return;
    const datos = new FormData(evento.currentTarget);
    startTransition(() => despachar(datos));
  }}>
    {children}
    {estado.error && <p className="admin-error" role="alert">{estado.error}</p>}
    {estado.ok && <p className="admin-ok" role="status">{estado.ok}</p>}
    <button type="submit" className={`button${peligro ? " button-peligro" : ""}${pequeno ? ` ${pequeno}` : ""}`}
      disabled={pendiente || (Boolean(confirmar) && !hidratado)} aria-disabled={pendiente || undefined}>
      {pendiente ? "Guardando…" : boton}</button>
  </form>;
}
