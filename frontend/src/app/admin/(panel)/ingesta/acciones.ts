"use server";

import { revalidatePath } from "next/cache";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario, EventoAdmin, ResultadoEjecucion } from "@/lib/tipos-admin";
import { casilla, entero, texto } from "@/lib/formulario-admin";

// Convierte un candidato en borrador de evento y lleva a su edición para completarlo antes de publicar.
export async function aprobarCandidato(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let evento: EventoAdmin;
  try { evento = await peticionAdmin<EventoAdmin>("POST", `/candidatos/${id}/aprobar`, { municipioId: entero(f, "municipioId"), categoriaId: entero(f, "categoriaId") }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta");
  return { ok: `Borrador creado: revísalo y publícalo desde Agenda (evento #${evento.id}).` };
}

// Rechaza, marca como duplicado o devuelve a pendiente un candidato.
export async function revisarCandidato(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin("PUT", `/candidatos/${id}`, { estado: texto(f, "estado"), motivo: texto(f, "motivo"), eventoId: entero(f, "eventoId") }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta");
  return { ok: "Revisión guardada." };
}

// Datos editables de una fuente; habilitar ingesta o publicación automática se audita en el backend.
function datosFuente(f: FormData) {
  return { municipioId: entero(f, "municipioId"), nombre: texto(f, "nombre"), tipo: texto(f, "tipo"), grupo: texto(f, "grupo"), url: texto(f, "url"),
    estrategia: texto(f, "estrategia"), urlFeed: texto(f, "urlFeed"), frecuencia: texto(f, "frecuencia"), confianza: texto(f, "confianza"),
    restricciones: texto(f, "restricciones"), evidencia: texto(f, "evidencia"), verificada: casilla(f, "verificada"),
    fechaRevision: texto(f, "fechaRevision") || null, activa: casilla(f, "activa"), ingestaHabilitada: casilla(f, "ingestaHabilitada"),
    publicacionAutomatica: casilla(f, "publicacionAutomatica") };
}

export async function guardarFuente(id: number | null, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  try { await peticionAdmin(id ? "PUT" : "POST", id ? `/fuentes/${id}` : "/fuentes", datosFuente(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/fuentes");
  return { ok: "Fuente guardada." };
}

// Ejecuta la fuente ahora con las mismas protecciones que la ingesta programada.
export async function ejecutarFuente(id: number): Promise<EstadoFormulario> {
  let r: ResultadoEjecucion;
  try { r = await peticionAdmin<ResultadoEjecucion>("POST", `/fuentes/${id}/ejecutar`); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/fuentes");
  return r.estado === "OK" ? { ok: `Ejecución correcta: ${r.recibidos} recibidos, ${r.nuevos} nuevos, ${r.duplicados} duplicados, ${r.descartados} descartados.` }
    : { error: `La ejecución falló: ${r.error ?? "error desconocido"}` };
}

// Crea una credencial de ingesta; el token se muestra una sola vez.
export async function crearCredencial(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const ambitos = ["EJECUTAR", "CANDIDATOS", "LEER_INFORMES"].filter(a => casilla(f, a));
  let creada: { token: string };
  try { creada = await peticionAdmin<{ token: string }>("POST", "/credenciales-ingesta", { nombre: texto(f, "nombre"), ambitos }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/credenciales");
  return { ok: `Credencial creada. Copia ahora el token, no se volverá a mostrar: ${creada.token}` };
}

export async function revocarCredencial(id: number): Promise<EstadoFormulario> {
  try { await peticionAdmin("DELETE", `/credenciales-ingesta/${id}`); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/credenciales");
  return { ok: "Credencial revocada." };
}
