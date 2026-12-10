"use server";

import { revalidatePath } from "next/cache";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario } from "@/lib/tipos-admin";
import { texto } from "@/lib/formulario-admin";

// Cambia el estado y la nota interna de una solicitud de negocio o de publicidad.
export async function revisarSolicitud(tipo: "comercio" | "publicidad", id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("PUT", `/solicitudes/${tipo}/${id}`, { estado: texto(f, "estado"), notaInterna: texto(f, "notaInterna") || null }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/solicitudes");
  return { ok: "Solicitud actualizada." };
}
