"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario, EventoAdmin } from "@/lib/tipos-admin";
import { casilla, entero, numero, texto } from "@/lib/formulario-admin";

// Convierte el formulario en EventoEntradaDto; «gratuito» distingue sí, no y «no consta» (null).
function datosEvento(f: FormData) {
  const gratuito = texto(f, "gratuito");
  return {
    municipioId: entero(f, "municipioId"), categoriaId: entero(f, "categoriaId"), titulo: texto(f, "titulo"), slug: texto(f, "slug"),
    resumen: texto(f, "resumen"), descripcion: texto(f, "descripcion"), fechaInicio: texto(f, "fechaInicio") || null,
    horaInicio: texto(f, "horaInicio") || null, fechaFin: texto(f, "fechaFin") || null, horaFin: texto(f, "horaFin") || null,
    lugar: texto(f, "lugar"), direccion: texto(f, "direccion"), latitud: numero(f, "latitud"), longitud: numero(f, "longitud"),
    gratuito: gratuito === "si" ? true : gratuito === "no" ? false : null, precio: texto(f, "precio"), organizador: texto(f, "organizador"),
    urlInformacion: texto(f, "urlInformacion"), urlEntradas: texto(f, "urlEntradas"), imagenUrl: texto(f, "imagenUrl"), imagenCredito: texto(f, "imagenCredito"),
    accesibilidad: texto(f, "accesibilidad"), fuenteNombre: texto(f, "fuenteNombre"), fuenteUrl: texto(f, "fuenteUrl"),
    fechaConsulta: texto(f, "fechaConsulta") || null, destacado: casilla(f, "destacado"),
  };
}

// Crea un borrador y abre su edición.
export async function crearEvento(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let creado: EventoAdmin;
  try { creado = await peticionAdmin<EventoAdmin>("POST", "/eventos", datosEvento(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/eventos");
  redirect(`/admin/eventos/${creado.id}?creado=1`);
}

// Guarda los datos de un evento.
export async function actualizarEvento(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("PUT", `/eventos/${id}`, datosEvento(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/eventos/${id}`);
  return { ok: "Evento guardado." };
}

// Cambia el estado del evento (cancelado, aplazado, reprogramado o programado).
export async function cambiarEstadoEvento(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try {
    await peticionAdmin("PUT", `/eventos/${id}/estado`, { estado: texto(f, "estado"), nota: texto(f, "nota") || null,
      fechaInicio: texto(f, "nuevaFechaInicio") || null, horaInicio: texto(f, "nuevaHoraInicio") || null,
      fechaFin: texto(f, "nuevaFechaFin") || null, horaFin: texto(f, "nuevaHoraFin") || null });
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath(`/admin/eventos/${id}`);
  return { ok: "Estado actualizado." };
}

// Publicación, retirada, archivo, duplicado, papelera y restauración.
export async function accionEvento(id: number, accion: "publicar" | "despublicar" | "archivar" | "duplicar" | "papelera" | "restaurar"): Promise<EstadoFormulario> {
  let destino: string | undefined;
  try {
    if (accion === "publicar") await peticionAdmin("POST", `/eventos/${id}/publicar`, {});
    if (accion === "despublicar") await peticionAdmin("POST", `/eventos/${id}/despublicar`, {});
    if (accion === "archivar") await peticionAdmin("POST", `/eventos/${id}/despublicar?archivar=true`, {});
    if (accion === "duplicar") destino = `/admin/eventos/${(await peticionAdmin<EventoAdmin>("POST", `/eventos/${id}/duplicar`, {})).id}?creado=1`;
    if (accion === "papelera") { await peticionAdmin("DELETE", `/eventos/${id}`); destino = "/admin/eventos?estado=PAPELERA"; }
    if (accion === "restaurar") await peticionAdmin("POST", `/eventos/${id}/restaurar`, {});
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/eventos");
  if (destino) redirect(destino);
  revalidatePath(`/admin/eventos/${id}`);
  return { ok: "Hecho." };
}
