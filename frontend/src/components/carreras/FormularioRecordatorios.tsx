"use client";

import Link from "next/link";
import { useActionState } from "react";
import { aplicarToken, suscribir } from "@/app/carreras/recordatorios/actions";

export type OpcionAviso = { valor: string; texto: string };

// Avisos por email, plegados por defecto: solo los tipos que los datos publicados permiten, consentimiento expreso y
// doble confirmación. Sin cuenta ni publicidad.
export function FormularioRecordatorios({ eventoId, opciones }: { eventoId: number; opciones: OpcionAviso[] }) {
  const [estado, accion, pendiente] = useActionState(suscribir.bind(null, eventoId), { exito: false, mensaje: "" });
  return <details className="cr-avisos">
    <summary>Avisarme por email</summary>
    {estado.exito ? <p role="status" className="cr-avisos-ok">{estado.mensaje}</p> : <form action={accion} aria-busy={pendiente}>
      <fieldset disabled={pendiente}>
        <legend>Qué avisos quieres</legend>
        {opciones.map(o => <label key={o.valor} className="cr-check"><input type="checkbox" name="tipo" value={o.valor} defaultChecked/> {o.texto}</label>)}
      </fieldset>
      <label htmlFor={`aviso-email-${eventoId}`}>Email</label>
      <input id={`aviso-email-${eventoId}`} name="email" type="email" required autoComplete="email" maxLength={254}/>
      <label className="cr-check"><input type="checkbox" name="consentimiento" required/> Acepto recibir estos avisos sobre esta carrera. Sin publicidad;
        me puedo dar de baja en cada correo. <Link href="/privacidad">Privacidad</Link></label>
      <button className="button" type="submit" disabled={pendiente}>{pendiente ? "Enviando…" : "Pedir avisos"}</button>
      {estado.mensaje && <p role="alert" className="cr-aviso">{estado.mensaje}</p>}
    </form>}
  </details>;
}

// Botón de confirmación o baja con el token del enlace (POST explícito).
export function BotonToken({ accion, token, texto }: { accion: "confirmar" | "baja"; token: string; texto: string }) {
  const [estado, enviar, pendiente] = useActionState(aplicarToken.bind(null, accion), { exito: false, mensaje: "" });
  if (estado.exito) return <p role="status">{estado.mensaje}</p>;
  return <form action={enviar}>
    <input type="hidden" name="token" value={token}/>
    <button className="button" type="submit" disabled={pendiente}>{pendiente ? "Un momento…" : texto}</button>
    {estado.mensaje && <p role="alert" className="cr-aviso">{estado.mensaje}</p>}
  </form>;
}
