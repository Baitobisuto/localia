"use server";

import { headers } from "next/headers";
import { ErrorApi, registrarSolicitud } from "@/lib/api";
import type { EstadoSolicitud } from "@/lib/solicitudes";

const CAMPOS = ["titulo", "municipio", "fechaInicio", "horaInicio", "fechaFin", "horaFin", "lugar", "descripcion", "precio", "organizador",
  "urlInformacion", "personaContacto", "email", "sitioWeb"] as const;

// Envía la propuesta de evento: solo campos admitidos, vacíos como null y mensajes propios sin reflejar el backend.
export async function enviarEvento(_previo: EstadoSolicitud, formulario: FormData): Promise<EstadoSolicitud> {
  const datos: Record<string, string | boolean | null> = {};
  for (const nombre of CAMPOS) {
    const valor = formulario.get(nombre);
    if (valor !== null && typeof valor !== "string") return { exito: false, mensaje: "Introduce únicamente texto en el formulario." };
    datos[nombre] = nombre === "sitioWeb" ? valor ?? "" : valor?.trim() || null;
  }
  const gratuito = formulario.get("gratuito");
  datos.gratuito = gratuito === "si" ? true : gratuito === "no" ? false : null;
  datos.consentimientoPrivacidad = formulario.get("consentimientoPrivacidad") === "on";
  try {
    const cabeceras = await headers();
    const ip = cabeceras.get("x-real-ip") ?? cabeceras.get("x-forwarded-for")?.split(",")[0]?.trim();
    await registrarSolicitud("evento", datos as Record<string, string | boolean>, ip && /^[0-9a-fA-F:.]{2,45}$/.test(ip) ? ip : undefined);
    return { exito: true, mensaje: "Propuesta recibida. Comprobaremos los datos antes de publicar el evento en la agenda." };
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 429) return { exito: false, mensaje: "Has enviado varias propuestas seguidas. Espera unos minutos; tus datos siguen en el formulario." };
    return { exito: false, mensaje: error instanceof ErrorApi && error.estado === 400
      ? "Revisa los campos obligatorios: la fecha no puede haber pasado, el fin debe ser posterior al inicio y los enlaces deben empezar por https://."
      : "No hemos podido confirmar la recepción. Tus datos siguen en el formulario." };
  }
}
