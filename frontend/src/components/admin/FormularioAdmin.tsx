"use client";

import { useState, useTransition, type ReactNode } from "react";
import type { EstadoFormulario } from "@/lib/tipos-admin";

type Accion = (previo: EstadoFormulario, formulario: FormData) => Promise<EstadoFormulario>;

// Formulario genérico del panel: envía a una acción de servidor sin vaciar los campos si hay error, pide confirmación
// en acciones delicadas y anuncia el resultado a lectores de pantalla.
export function FormularioAdmin({ accion, children, boton, confirmar, peligro, className = "admin-form" }:
  { accion: Accion; children?: ReactNode; boton: string; confirmar?: string; peligro?: boolean; className?: string }) {
  const [estado, setEstado] = useState<EstadoFormulario>({});
  const [pendiente, iniciar] = useTransition();
  return <form className={className} aria-busy={pendiente} onSubmit={evento => {
    evento.preventDefault();
    if (confirmar && !window.confirm(confirmar)) return;
    const datos = new FormData(evento.currentTarget);
    iniciar(async () => setEstado(await accion(estado, datos)));
  }}>
    {children}
    {estado.error && <p className="admin-error" role="alert">{estado.error}</p>}
    {estado.ok && <p className="admin-ok" role="status">{estado.ok}</p>}
    <button className={`button${peligro ? " button-peligro" : ""}${className.includes("admin-acciones") ? " button-pequeno" : ""}`} disabled={pendiente}>
      {pendiente ? "Guardando…" : boton}</button>
  </form>;
}
