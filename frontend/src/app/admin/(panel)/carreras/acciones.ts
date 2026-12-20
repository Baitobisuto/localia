"use server";

import { revalidatePath } from "next/cache";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario } from "@/lib/tipos-admin";
import { texto } from "@/lib/formulario-admin";

// Alta guiada de un municipio oficial del INE (queda inactivo hasta revisarlo en Municipios; auditada en el backend).
export async function altaMunicipioOficial(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const codigo = texto(f, "codigoIne");
  if (!/^\d{5}$/.test(codigo)) return { error: "El código INE tiene 5 cifras." };
  try { await peticionAdmin("POST", `/geografia/municipios/${codigo}`, {}); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/municipios");
  return { ok: "Municipio creado como inactivo. Complétalo y actívalo en Municipios." };
}
