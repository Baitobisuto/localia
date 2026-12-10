"use server";

import { headers } from "next/headers";
import { ErrorApi, registrarSolicitud } from "@/lib/api";
import { camposComunes, camposComercio, type EstadoSolicitud, type TipoSolicitud } from "@/lib/solicitudes";

// Selecciona solo los campos admitidos, pasa la IP fijada por la plataforma y devuelve mensajes propios sin reflejar el backend.
export async function enviarSolicitud(tipo: TipoSolicitud, _previo: EstadoSolicitud, formulario: FormData): Promise<EstadoSolicitud> {
  if (tipo !== "comercio" && tipo !== "publicidad") return { exito: false, mensaje: "Tipo de solicitud inválido." };
  const nombres = [...camposComunes.map(c => c.nombre),
    ...(tipo === "comercio" ? camposComercio.map(c => c.nombre) : ["tipoInteres", "mensaje"]), "sitioWeb"];
  const datos: Record<string, string | boolean> = {};
  for (const nombre of nombres) {
    const valor = formulario.get(nombre);
    if (valor !== null && typeof valor !== "string") return { exito: false, mensaje: "Introduce únicamente texto en el formulario." };
    datos[nombre] = valor ?? "";
  }
  datos.consentimientoPrivacidad = formulario.get("consentimientoPrivacidad") === "on";
  try {
    const cabeceras = await headers();
    const ip = cabeceras.get("x-real-ip") ?? cabeceras.get("x-forwarded-for")?.split(",")[0]?.trim();
    await registrarSolicitud(tipo, datos, ip && /^[0-9a-fA-F:.]{2,45}$/.test(ip) ? ip : undefined);
    return { exito: true, mensaje: tipo === "comercio"
      ? "Solicitud recibida. Revisaremos los datos antes de publicar el negocio."
      : "Solicitud recibida. Revisaremos tu propuesta y nos pondremos en contacto contigo." };
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 429) return { exito: false, mensaje: "Has enviado varias solicitudes seguidas. Espera unos minutos y vuelve a intentarlo; tus datos siguen en el formulario." };
    return { exito: false, mensaje: error instanceof ErrorApi && error.estado === 400
      ? "Revisa los campos obligatorios, el email y el consentimiento. Usa texto sin HTML, teléfonos de 7 a 30 caracteres y enlaces completos https://."
      : "No hemos podido confirmar la recepción. Tus datos siguen en el formulario. Si vuelves a enviarlo, podría llegar una solicitud duplicada." };
  }
}
