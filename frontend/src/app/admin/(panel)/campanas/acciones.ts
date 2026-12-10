"use server";

import { revalidatePath } from "next/cache";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario } from "@/lib/tipos-admin";
import { casilla, entero, texto } from "@/lib/formulario-admin";

// Guarda una campaña (nueva o existente). El objetivo se elige como «c:ID» (negocio) o «e:ID» (evento).
export async function guardarCampana(id: number | null, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const objetivo = texto(f, "objetivo") ?? "";
  const [clase, valor] = objetivo.split(":");
  const datos = {
    nombre: texto(f, "nombre"), tipo: texto(f, "tipo"), ubicacion: texto(f, "ubicacion"),
    comercioId: clase === "c" ? Number(valor) : null, eventoId: clase === "e" ? Number(valor) : null,
    municipioId: entero(f, "municipioId"), categoriaId: entero(f, "categoriaId"), prioridad: entero(f, "prioridad") ?? 50,
    fechaInicio: texto(f, "fechaInicio") || null, fechaFin: texto(f, "fechaFin") || null, activa: casilla(f, "activa"), notas: texto(f, "notas"),
  };
  try { await peticionAdmin(id ? "PUT" : "POST", id ? `/campanas/${id}` : "/campanas", datos); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/campanas");
  return { ok: id ? "Campaña guardada." : "Campaña creada." };
}
