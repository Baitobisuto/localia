"use server";

import { revalidatePath } from "next/cache";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario } from "@/lib/tipos-admin";
import { casilla, entero, texto } from "@/lib/formulario-admin";

// Ejecuta una petición del catálogo y refresca la página de categorías.
async function ejecutar(metodo: "POST" | "PUT" | "DELETE", ruta: string, cuerpo: unknown, ok: string): Promise<EstadoFormulario> {
  try { await peticionAdmin(metodo, ruta, cuerpo); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/categorias");
  return { ok };
}

const categoria = (f: FormData) => ({ nombre: texto(f, "nombre"), slug: texto(f, "slug"), icono: texto(f, "icono"), activo: casilla(f, "activo"),
  orden: entero(f, "orden") ?? 0, descripcion: texto(f, "descripcion") });
const subcategoria = (f: FormData) => ({ nombre: texto(f, "nombre"), orden: entero(f, "orden") ?? 0, activo: casilla(f, "activo") });

// Crea una categoría.
export async function crearCategoria(_p: EstadoFormulario, f: FormData) { return ejecutar("POST", "/categorias", categoria(f), "Categoría creada."); }
// Guarda una categoría existente.
export async function actualizarCategoria(id: number, _p: EstadoFormulario, f: FormData) { return ejecutar("PUT", `/categorias/${id}`, categoria(f), "Categoría guardada."); }
// Elimina una categoría sin uso.
export async function eliminarCategoria(id: number) { return ejecutar("DELETE", `/categorias/${id}`, undefined, "Categoría eliminada."); }
// Crea una subcategoría dentro de una categoría.
export async function crearSubcategoria(id: number, _p: EstadoFormulario, f: FormData) { return ejecutar("POST", `/categorias/${id}/subcategorias`, subcategoria(f), "Subcategoría creada."); }
// Renombra, reordena o desactiva una subcategoría (el renombrado actualiza las fichas).
export async function actualizarSubcategoria(id: number, subId: number, _p: EstadoFormulario, f: FormData) { return ejecutar("PUT", `/categorias/${id}/subcategorias/${subId}`, subcategoria(f), "Subcategoría guardada."); }
// Elimina una subcategoría sin fichas.
export async function eliminarSubcategoria(id: number, subId: number) { return ejecutar("DELETE", `/categorias/${id}/subcategorias/${subId}`, undefined, "Subcategoría eliminada."); }
