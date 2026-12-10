"use server";

import { headers } from "next/headers";
import { ErrorApi, registrarSolicitud } from "@/lib/api";
import { camposComunes, camposComercio, type EstadoSolicitud, type TipoSolicitud } from "@/lib/solicitudes";

// Valida el bloque de fotos y lo resume como texto revisable en observaciones; sin subida de ficheros al servidor.
function anexoFotos(formulario: FormData): string | undefined {
  const enlace = formulario.get("enlaceFotos"), autor = formulario.get("autorFotos");
  if (typeof enlace !== "string" || typeof autor !== "string") return undefined;
  if (!/^https:\/\/[^\s<>"']{4,490}$/.test(enlace) || !autor.trim() || autor.length > 120) return undefined;
  if (formulario.get("derechosFotos") !== "on" || formulario.get("sinPersonas") !== "on") return undefined;
  return `[FOTOS] Enlace: ${enlace} · Autoría: ${autor.trim()} · Derechos de publicación y ausencia de personas identificables confirmados por el solicitante.`;
}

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
  // Clasifica la solicitud en la bandeja de moderación; valores no reconocidos se descartan sin bloquear el envío.
  if (tipo === "comercio") {
    const motivo = formulario.get("motivo"), ficha = formulario.get("fichaSlug");
    if (typeof motivo === "string" && /^(correccion|fotos|propiedad|horario|menu)$/.test(motivo)) datos.motivo = motivo;
    if (typeof ficha === "string" && ficha.length <= 160 && /^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(ficha)) datos.fichaSlug = ficha;
  }
  if (tipo === "comercio" && formulario.get("motivo") === "fotos") {
    const anexo = anexoFotos(formulario);
    if (!anexo) return { exito: false, mensaje: "Indica un enlace https:// a las fotos, su autoría y confirma los derechos y la ausencia de personas identificables." };
    const observaciones = `${datos.observaciones}\n\n${anexo}`.trim();
    if (observaciones.length > 2000) return { exito: false, mensaje: "Las observaciones son demasiado largas. Acórtalas para poder añadir los datos de las fotos." };
    datos.observaciones = observaciones;
  }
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
