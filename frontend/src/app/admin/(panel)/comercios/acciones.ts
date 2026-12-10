"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import sharp from "sharp";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { ComercioAdmin, EstadoFormulario, Franja } from "@/lib/tipos-admin";
import { casilla, entero, numero, texto } from "@/lib/formulario-admin";

const MAXIMO_ORIGINAL = 15 * 1024 * 1024;

// Convierte el formulario de la ficha en el contrato ComercioEntradaDto; el backend valida y normaliza.
function datosComercio(f: FormData) {
  const fuenteUrl = texto(f, "fuenteUrl");
  return {
    municipioId: entero(f, "municipioId"), categoriaId: entero(f, "categoriaId"), nombre: texto(f, "nombre"), slug: texto(f, "slug"),
    descripcion: texto(f, "descripcion"), direccion: texto(f, "direccion"), codigoPostal: texto(f, "codigoPostal"), telefono: texto(f, "telefono"),
    whatsapp: texto(f, "whatsapp"), email: texto(f, "email"), web: texto(f, "web"), instagram: texto(f, "instagram"), facebook: texto(f, "facebook"),
    googleMapsUrl: texto(f, "googleMapsUrl"), destacado: casilla(f, "destacado"), activo: casilla(f, "activo"), verificado: casilla(f, "verificado"),
    fechaVerificacion: texto(f, "fechaVerificacion") || null, subcategoria: texto(f, "subcategoria"), latitud: numero(f, "latitud"),
    longitud: numero(f, "longitud"), servicios: texto(f, "servicios"), notaHorario: texto(f, "notaHorario"),
    fuenteNueva: fuenteUrl ? { tipoFuente: texto(f, "fuenteTipo"), url: fuenteUrl, fechaConsulta: texto(f, "fuenteFecha") || null } : null,
    solicitudId: entero(f, "solicitudId"),
  };
}

// Crea una ficha y abre su edición (horario, fuentes y fotos).
export async function crearComercio(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let creado: ComercioAdmin;
  try { creado = await peticionAdmin<ComercioAdmin>("POST", "/comercios", datosComercio(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/comercios");
  redirect(`/admin/comercios/${creado.id}?creado=1`);
}

// Guarda los datos básicos de una ficha existente.
export async function actualizarComercio(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("PUT", `/comercios/${id}`, datosComercio(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: "Cambios guardados." };
}

// Interpreta «09:00-14:00, 17:00-20:00», «cerrado» o vacío (desconocido) para cada día de la semana.
function franjasDia(dia: number, valor: string): Franja[] {
  const limpio = valor.trim().toLowerCase();
  if (!limpio) return [];
  if (limpio === "cerrado") return [{ diaSemana: dia, horaApertura: null, horaCierre: null, cerrado: true }];
  return limpio.split(",").map(parte => {
    const m = parte.trim().match(/^(\d{1,2}:\d{2})\s*-\s*(\d{1,2}:\d{2})$/);
    if (!m) throw new Error(`Formato no válido: «${parte.trim()}». Usa 09:00-14:00, varias franjas separadas por comas, o «cerrado».`);
    const hora = (h: string) => { const [a, b] = h.split(":"); const n = a.padStart(2, "0"); return `${n === "24" && b === "00" ? "23:59" : `${n}:${b}`}`; };
    return { diaSemana: dia, horaApertura: hora(m[1]), horaCierre: hora(m[2]), cerrado: false };
  });
}

// Sustituye el horario semanal y los horarios especiales completos.
export async function guardarHorarios(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let franjas;
  try { franjas = [1, 2, 3, 4, 5, 6, 7].flatMap(d => franjasDia(d, texto(f, `dia${d}`))); }
  catch (error) { return { error: error instanceof Error ? error.message : "Horario no válido." }; }
  const especiales = [];
  for (let i = 0; i < 8; i++) {
    const inicio = texto(f, `especialInicio${i}`);
    if (!inicio) continue;
    const cerrado = casilla(f, `especialCerrado${i}`);
    especiales.push({ fechaInicio: inicio, fechaFin: texto(f, `especialFin${i}`) || inicio, cerrado,
      horaApertura: cerrado ? null : texto(f, `especialApertura${i}`) || null, horaCierre: cerrado ? null : texto(f, `especialCierre${i}`) || null,
      motivo: texto(f, `especialMotivo${i}`) || null });
  }
  try { await peticionAdmin("PUT", `/comercios/${id}/horarios`, { franjas, especiales }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: "Horario guardado." };
}

// Registra una nueva fuente consultada (las fuentes no se borran: son el historial de procedencia).
export async function anadirFuente(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("POST", `/comercios/${id}/fuentes`, { tipoFuente: texto(f, "fuenteTipo"), url: texto(f, "fuenteUrl"), fechaConsulta: texto(f, "fuenteFecha") || null }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: "Fuente añadida." };
}

// Ejecuta una acción de ciclo de vida (papelera, restaurar, duplicar, fusionar, borrado definitivo) y vuelve a la vista adecuada.
export async function accionComercio(id: number, accion: "papelera" | "restaurar" | "duplicar" | "fusionar" | "borrar", _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let destino = `/admin/comercios/${id}`;
  try {
    if (accion === "papelera") await peticionAdmin("DELETE", `/comercios/${id}`);
    if (accion === "restaurar") await peticionAdmin("POST", `/comercios/${id}/restaurar`, {});
    if (accion === "duplicar") destino = `/admin/comercios/${(await peticionAdmin<ComercioAdmin>("POST", `/comercios/${id}/duplicar`, {})).id}?creado=1`;
    if (accion === "fusionar") destino = `/admin/comercios/${(await peticionAdmin<ComercioAdmin>("POST", `/comercios/${id}/fusionar`, { destinoId: entero(f, "destinoId") })).id}`;
    if (accion === "borrar") { await peticionAdmin("POST", `/comercios/${id}/borrar-definitivamente`, { confirmacion: texto(f, "confirmacion") }); destino = "/admin/comercios?estado=PAPELERA"; }
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/comercios");
  redirect(destino);
}

// Decodifica la foto en el servidor del panel, corrige la orientación, elimina metadatos (EXIF/GPS) y genera las variantes
// WebP de 1280 y 640 px. El backend solo recibe y valida esos WebP; nunca el fichero original.
export async function subirFoto(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const fichero = f.get("foto");
  if (!(fichero instanceof File) || fichero.size === 0) return { error: "Elige una foto." };
  if (fichero.size > MAXIMO_ORIGINAL) return { error: "La foto supera 15 MB." };
  if (!/^image\/(jpeg|png|webp|avif|heic|heif)$/.test(fichero.type)) return { error: "Formato no admitido. Usa JPG, PNG, WebP o AVIF." };
  if (!casilla(f, "derechos")) return { error: "Confirma que existen derechos para publicar la foto." };
  let grande: Buffer, pequena: Buffer;
  try {
    const original = Buffer.from(await fichero.arrayBuffer());
    const base = () => sharp(original, { limitInputPixels: 60_000_000, animated: false }).rotate();
    grande = await base().resize({ width: 1280, height: 4096, fit: "inside", withoutEnlargement: true }).webp({ quality: 82 }).toBuffer();
    pequena = await base().resize({ width: 640, height: 4096, fit: "inside", withoutEnlargement: true }).webp({ quality: 80 }).toBuffer();
  } catch {
    return { error: "No se ha podido leer la imagen. Comprueba que el fichero no esté dañado." };
  }
  const metadatos = {
    textoAlternativo: texto(f, "textoAlternativo"), estadoPermiso: texto(f, "estadoPermiso"), autor: texto(f, "autor"), licencia: texto(f, "licencia"),
    fuenteUrl: texto(f, "fuenteUrl") || null, autorizacionPublicacion: texto(f, "autorizacionPublicacion") || null,
    requisitosAtribucion: texto(f, "requisitosAtribucion") || null, fechaCaptura: texto(f, "fechaCaptura") || null,
    muestraEstablecimiento: casilla(f, "muestraEstablecimiento"),
  };
  const envio = new FormData();
  envio.append("imagen1280", new Blob([new Uint8Array(grande)], { type: "image/webp" }), "imagen-1280.webp");
  envio.append("imagen640", new Blob([new Uint8Array(pequena)], { type: "image/webp" }), "imagen-640.webp");
  envio.append("metadatos", JSON.stringify(metadatos));
  try { await peticionAdmin("POST", `/comercios/${id}/imagenes`, envio); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: "Foto subida. Revísala y apruébala para publicarla." };
}

// Aprueba (opcionalmente como portada) o rechaza una foto pendiente.
export async function revisarFoto(id: number, subidaId: number, decision: "aprobar" | "portada" | "rechazar", _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try {
    if (decision === "rechazar") await peticionAdmin("POST", `/imagenes-subidas/${subidaId}/rechazar`, { motivo: texto(f, "motivo") });
    else await peticionAdmin("POST", `/imagenes-subidas/${subidaId}/aprobar`, { portada: decision === "portada" });
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: decision === "rechazar" ? "Foto rechazada." : "Foto publicada." };
}

// Retira una foto publicada o la convierte en portada (primera de la galería).
export async function gestionarFoto(id: number, imagenId: number, accion: "retirar" | "portada", ordenActual: number[]): Promise<EstadoFormulario> {
  try {
    if (accion === "retirar") await peticionAdmin("DELETE", `/comercios/${id}/imagenes/${imagenId}`);
    else await peticionAdmin("PUT", `/comercios/${id}/imagenes/orden`, { ids: [imagenId, ...ordenActual.filter(i => i !== imagenId)] });
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: accion === "retirar" ? "Foto retirada." : "Portada actualizada." };
}

// Edita la descripción y la atribución de una foto publicada.
export async function editarFoto(id: number, imagenId: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try {
    await peticionAdmin("PUT", `/comercios/${id}/imagenes/${imagenId}`, { textoAlternativo: texto(f, "textoAlternativo"), autor: texto(f, "autor"),
      licencia: texto(f, "licencia"), requisitosAtribucion: texto(f, "requisitosAtribucion") || null, fechaCaptura: texto(f, "fechaCaptura") || null,
      muestraEstablecimiento: casilla(f, "muestraEstablecimiento") });
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/comercios/${id}`);
  return { ok: "Foto actualizada." };
}
