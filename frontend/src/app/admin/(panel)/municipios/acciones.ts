"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario, MunicipioAdmin } from "@/lib/tipos-admin";
import { casilla, entero, numero, texto } from "@/lib/formulario-admin";

// Convierte el formulario en MunicipioEntradaDto.
function datosMunicipio(f: FormData) {
  return { nombre: texto(f, "nombre"), slug: texto(f, "slug"), activo: casilla(f, "activo"), descripcion: texto(f, "descripcion"),
    informacionTuristica: texto(f, "informacionTuristica"), webOficial: texto(f, "webOficial"), instagram: texto(f, "instagram"), facebook: texto(f, "facebook"),
    latitud: numero(f, "latitud"), longitud: numero(f, "longitud"), imagenUrl: texto(f, "imagenUrl"), imagenCredito: texto(f, "imagenCredito"),
    seoTitulo: texto(f, "seoTitulo"), seoDescripcion: texto(f, "seoDescripcion"), orden: entero(f, "orden") ?? 0,
    fuenteDatosUrl: texto(f, "fuenteDatosUrl"), fechaConsultaDatos: texto(f, "fechaConsultaDatos") || null };
}

// Crea un municipio y abre su edición.
export async function crearMunicipio(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let creado: MunicipioAdmin;
  try { creado = await peticionAdmin<MunicipioAdmin>("POST", "/municipios", datosMunicipio(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/municipios");
  redirect(`/admin/municipios/${creado.id}`);
}

// Guarda los cambios de un municipio.
export async function actualizarMunicipio(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("PUT", `/municipios/${id}`, datosMunicipio(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/municipios");
  return { ok: "Municipio guardado." };
}
