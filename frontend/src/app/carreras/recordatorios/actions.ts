"use server";

import { headers } from "next/headers";
import { ErrorApi, bajaRecordatorio, confirmarRecordatorio, suscribirRecordatorio } from "@/lib/api";
import { ipCliente } from "@/lib/ip-cliente";

export type EstadoFormulario = { exito: boolean; mensaje: string };
const TIPOS = new Set(["APERTURA", "CIERRE_48H", "CARRERA_7D", "CARRERA_24H", "CAMBIO"]);

// Alta de avisos: valida los campos admitidos y responde igual exista o no la suscripción (no revela emails).
export async function suscribir(eventoId: number, _previo: EstadoFormulario, formulario: FormData): Promise<EstadoFormulario> {
  const email = formulario.get("email"), tipos = formulario.getAll("tipo").filter((t): t is string => typeof t === "string" && TIPOS.has(t));
  if (typeof email !== "string" || !/^[^\s@]{1,64}@[^\s@]{1,190}\.[^\s@]{2,}$/.test(email.trim())) return { exito: false, mensaje: "Escribe un email válido." };
  if (tipos.length === 0) return { exito: false, mensaje: "Elige al menos un aviso." };
  if (formulario.get("consentimiento") !== "on") return { exito: false, mensaje: "Necesitamos tu consentimiento para enviarte los avisos." };
  try {
    await suscribirRecordatorio({ eventoId, email: email.trim(), tipos, consentimiento: true }, ipCliente(await headers()));
    return { exito: true, mensaje: "Te hemos enviado un enlace para confirmar. Hasta que lo confirmes no recibirás ningún aviso." };
  } catch (e) {
    if (e instanceof ErrorApi && e.estado === 429) return { exito: false, mensaje: "Demasiados intentos seguidos. Espera unos minutos." };
    return { exito: false, mensaje: "No hemos podido registrar la petición. Inténtalo más tarde." };
  }
}

// Confirmación o baja con el token del enlace; solo al pulsar el botón (los antivirus de correo que abren enlaces no confirman).
export async function aplicarToken(accion: "confirmar" | "baja", _previo: EstadoFormulario, formulario: FormData): Promise<EstadoFormulario> {
  const token = formulario.get("token");
  if (typeof token !== "string" || !/^[A-Za-z0-9_-]{20,100}$/.test(token)) return { exito: false, mensaje: "El enlace no es válido." };
  try {
    const ip = ipCliente(await headers());
    const r = accion === "confirmar" ? await confirmarRecordatorio(token, ip) : await bajaRecordatorio(token, ip);
    return { exito: true, mensaje: accion === "confirmar" ? `Avisos confirmados${r.titulo ? ` para ${r.titulo}` : ""}. Cada correo incluye un enlace para darte de baja.`
      : `Te has dado de baja${r.titulo ? ` de los avisos de ${r.titulo}` : ""}. Hemos borrado tu email de esta suscripción.` };
  } catch (e) {
    return { exito: false, mensaje: e instanceof ErrorApi && e.estado === 404 ? "El enlace no es válido, ya se usó o ha caducado." : "No hemos podido completar la operación. Inténtalo más tarde." };
  }
}
