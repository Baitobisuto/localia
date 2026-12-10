"use client";

import Link from "next/link";
import { useActionState } from "react";
import { enviarEvento } from "@/app/agenda/enviar/actions";
import type { Municipio } from "@/lib/types";

// Propuesta pública de un evento: queda pendiente de revisión y conserva los datos si el envío falla.
export function FormularioEvento({ municipios }: { municipios: Municipio[] }) {
  const [estado, accion, pendiente] = useActionState(enviarEvento, { exito: false, mensaje: "" });
  if (estado.exito) return <div className="solicitud-confirmacion" role="status"><h2>Gracias por tu propuesta</h2><p>{estado.mensaje}</p><Link className="button" href="/agenda">Ver la agenda</Link></div>;
  const campo = (nombre: string, etiqueta: string, props: Record<string, unknown> = {}) => <div className="solicitud-campo">
    <label htmlFor={nombre}>{etiqueta}</label><input id={nombre} name={nombre} {...props}/></div>;
  return <form action={accion} className="solicitud-form" aria-busy={pendiente}>
    <p>Los campos indicados como opcionales pueden dejarse vacíos. Solo publicamos eventos que podamos comprobar.</p>
    <fieldset disabled={pendiente}>
      <legend className="sr-only">Datos del evento</legend>
      {campo("titulo", "Nombre del evento", { maxLength: 200, required: true })}
      <div className="solicitud-campo"><label htmlFor="municipio">Municipio</label><select id="municipio" name="municipio" required defaultValue="">
        <option value="" disabled>Selecciona un municipio</option>{municipios.map(m => <option key={m.slug} value={m.slug}>{m.nombre}</option>)}</select></div>
      {campo("fechaInicio", "Fecha", { type: "date", required: true })}
      {campo("horaInicio", "Hora de inicio (opcional)", { type: "time" })}
      {campo("fechaFin", "Último día, si dura varios días (opcional)", { type: "date" })}
      {campo("horaFin", "Hora de fin (opcional)", { type: "time" })}
      {campo("lugar", "Lugar", { maxLength: 200, required: true })}
      <div className="solicitud-campo"><label htmlFor="descripcion">Descripción</label><textarea id="descripcion" name="descripcion" rows={5} maxLength={2000} required/></div>
      <div className="solicitud-campo"><label htmlFor="gratuito">¿Es gratuito?</label><select id="gratuito" name="gratuito" defaultValue="">
        <option value="">No lo sé</option><option value="si">Sí</option><option value="no">No, tiene precio</option></select></div>
      {campo("precio", "Precio (opcional)", { maxLength: 120 })}
      {campo("organizador", "Organiza (opcional)", { maxLength: 200 })}
      {campo("urlInformacion", "Enlace con la información oficial (opcional, https://)", { type: "url", maxLength: 2000, pattern: "https://.*" })}
      {campo("personaContacto", "Tu nombre (no se publica)", { maxLength: 120, required: true, autoComplete: "name" })}
      {campo("email", "Tu email (no se publica)", { type: "email", maxLength: 254, required: true, autoComplete: "email" })}
      <div className="solicitud-trampa" aria-hidden="true"><label htmlFor="sitioWeb">Deja este campo vacío</label><input id="sitioWeb" name="sitioWeb" type="text" tabIndex={-1} autoComplete="off"/></div>
      <div className="solicitud-privacidad"><input id="consentimientoPrivacidad" name="consentimientoPrivacidad" type="checkbox" required/>
        <label htmlFor="consentimientoPrivacidad">Consiento el tratamiento de mis datos para revisar esta propuesta y contactar conmigo si hace falta, según la <Link href="/privacidad" target="_blank" rel="noopener noreferrer">política de privacidad (se abre en otra pestaña)</Link>.</label>
      </div>
      <button className="button" type="submit" disabled={pendiente}>{pendiente ? "Enviando…" : "Enviar propuesta"}</button>
    </fieldset>
    <div aria-live="polite" aria-atomic="true">{pendiente && <p>Enviando propuesta…</p>}{estado.mensaje && <p className="solicitud-error" role="alert">{estado.mensaje}</p>}</div>
  </form>;
}
