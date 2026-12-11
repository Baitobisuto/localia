"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { mensajeError, peticionAdmin } from "@/lib/api-admin";
import type { EstadoFormulario, EventoAdmin, FuenteEventoAdmin, ResultadoEjecucion, ResultadoMasivo } from "@/lib/tipos-admin";
import { casilla, entero, enteros, texto } from "@/lib/formulario-admin";

const FECHA = /^\d{4}-\d{2}-\d{2}$/;

// Traduce el resultado de una operación masiva a un estado de formulario: resumen y motivo de cada elemento que falló.
function estadoMasivo(r: ResultadoMasivo, elemento: string, correctos: string): EstadoFormulario {
  const detalles = r.resultados.filter(x => !x.correcto).map(x => `${elemento} #${x.id}: ${x.mensaje}`);
  const resumen = `${r.correctos} de ${r.solicitados} ${correctos}.${r.fallidos ? ` Sin cambios (${r.fallidos}):` : ""}`;
  return r.correctos === 0 && r.fallidos > 0 ? { error: resumen, detalles } : { ok: resumen, detalles };
}

// Convierte un candidato en borrador de evento (nunca lo publica). La fecha es opcional: sirve para un candidato sin fecha
// estructurada cuya fecha ha comprobado el administrador en el enlace original.
export async function aprobarCandidato(id: number, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const fechaInicio = texto(f, "fechaInicio");
  let evento: EventoAdmin;
  try { evento = await peticionAdmin<EventoAdmin>("POST", `/candidatos/${id}/aprobar`, { municipioId: entero(f, "municipioId"), categoriaId: entero(f, "categoriaId"),
    ...(FECHA.test(fechaInicio) ? { fechaInicio } : {}) }); }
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

// Operación masiva sobre los candidatos marcados: rechazo con motivo obligatorio o aprobación solo a borrador, que exige
// la casilla de confirmación explícita. El backend valida cada candidato y devuelve el motivo de los que fallan.
export async function operarCandidatos(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const ids = enteros(f, "ids");
  const accion = texto(f, "accion");
  if (ids.length === 0) return { error: "Marca al menos un candidato pendiente en la lista." };
  let r: ResultadoMasivo;
  try {
    if (accion === "RECHAZAR") {
      const motivo = texto(f, "motivo");
      if (!motivo) return { error: "Indica el motivo del rechazo: se guarda en cada candidato." };
      if (ids.length > 100) return { error: "Como máximo 100 candidatos por operación." };
      r = await peticionAdmin<ResultadoMasivo>("POST", "/candidatos/rechazo-masivo", { ids, motivo: motivo.slice(0, 300) });
    } else if (accion === "APROBAR_BORRADOR") {
      if (!casilla(f, "confirmacion")) return { error: "Marca la casilla de confirmación: solo se crearán borradores, nada se publica." };
      if (ids.length > 25) return { error: "Como máximo 25 candidatos por aprobación masiva." };
      r = await peticionAdmin<ResultadoMasivo>("POST", "/candidatos/aprobacion-masiva", { ids, confirmacion: true, categoriaId: entero(f, "categoriaId") });
    } else return { error: "Elige una operación." };
  } catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta");
  return estadoMasivo(r, "Candidato", accion === "RECHAZAR" ? "candidatos rechazados" : "candidatos convertidos en borrador (revísalos y publícalos desde Agenda)");
}

// Reprocesa los candidatos de ingesta pendientes: fechas, horas y lugar del texto, clasificación y equivalentes (que
// quedan como duplicados). No toca candidatos revisados ni eventos.
export async function reclasificarCandidatos(): Promise<EstadoFormulario> {
  let r: { reclasificados: number; conFecha?: number; duplicados?: number };
  try { r = await peticionAdmin<{ reclasificados: number; conFecha?: number; duplicados?: number }>("POST", "/candidatos/reclasificar"); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta");
  return { ok: `${r.reclasificados} candidatos pendientes reprocesados: ${r.conFecha ?? 0} con fecha y ${r.duplicados ?? 0} marcados como duplicados.` };
}

// Datos editables de una fuente; habilitar ingesta o publicación automática se audita en el backend.
function datosFuente(f: FormData) {
  return { municipioId: entero(f, "municipioId"), nombre: texto(f, "nombre"), tipo: texto(f, "tipo"), grupo: texto(f, "grupo"), url: texto(f, "url"),
    estrategia: texto(f, "estrategia"), urlFeed: texto(f, "urlFeed"), frecuencia: texto(f, "frecuencia"), confianza: texto(f, "confianza"),
    restricciones: texto(f, "restricciones"), evidencia: texto(f, "evidencia"), verificada: casilla(f, "verificada"),
    fechaRevision: texto(f, "fechaRevision") || null, activa: casilla(f, "activa"), ingestaHabilitada: casilla(f, "ingestaHabilitada"),
    publicacionAutomatica: casilla(f, "publicacionAutomatica") };
}

// Crea o edita una fuente; el backend valida la habilitación de la ingesta (verificada y sin riesgo de seguridad anotado).
// Al crearla lleva a su ficha.
export async function guardarFuente(id: number | null, _p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  let guardada: FuenteEventoAdmin | undefined;
  try { guardada = await peticionAdmin<FuenteEventoAdmin | undefined>(id ? "PUT" : "POST", id ? `/fuentes/${id}` : "/fuentes", datosFuente(f)); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/fuentes", "layout");
  if (!id && guardada?.id) redirect(`/admin/ingesta/fuentes/${guardada.id}`);
  return { ok: "Fuente guardada." };
}

// Operación masiva sobre las fuentes marcadas (habilitar o deshabilitar la ingesta, cambiar la frecuencia). Cada fuente se
// valida en el backend como en la edición individual; las que no cumplen la regla no cambian y se informa del motivo.
export async function operarFuentes(_p: EstadoFormulario, f: FormData): Promise<EstadoFormulario> {
  const ids = enteros(f, "ids");
  const accion = texto(f, "accion");
  const frecuencia = texto(f, "frecuencia");
  if (ids.length === 0) return { error: "Marca al menos una fuente en la lista." };
  if (ids.length > 100) return { error: "Como máximo 100 fuentes por operación." };
  if (!["HABILITAR_INGESTA", "DESHABILITAR_INGESTA", "CAMBIAR_FRECUENCIA"].includes(accion)) return { error: "Elige una operación." };
  if (accion === "CAMBIAR_FRECUENCIA" && !frecuencia) return { error: "Elige la nueva frecuencia." };
  let r: ResultadoMasivo;
  try { r = await peticionAdmin<ResultadoMasivo>("POST", "/fuentes/masivo", { ids, accion, ...(accion === "CAMBIAR_FRECUENCIA" ? { frecuencia } : {}) }); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/fuentes", "layout");
  return estadoMasivo(r, "Fuente", "fuentes actualizadas");
}

// Ejecuta la fuente ahora con las mismas protecciones que la ingesta programada. Los recibidos son candidatos, no eventos.
export async function ejecutarFuente(id: number): Promise<EstadoFormulario> {
  let r: ResultadoEjecucion;
  try { r = await peticionAdmin<ResultadoEjecucion>("POST", `/fuentes/${id}/ejecutar`); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/fuentes", "layout");
  return r.estado === "OK" ? { ok: `Ejecución correcta: ${r.recibidos} recibidos, ${r.nuevos} candidatos nuevos, ${r.duplicados} duplicados, ${r.descartados} descartados.` }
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

// Revoca una credencial de ingesta: los flujos que la usen dejan de funcionar.
export async function revocarCredencial(id: number): Promise<EstadoFormulario> {
  try { await peticionAdmin("DELETE", `/credenciales-ingesta/${id}`); }
  catch (error) { return { error: mensajeError(error) }; }
  revalidatePath("/admin/ingesta/credenciales");
  return { ok: "Credencial revocada." };
}
