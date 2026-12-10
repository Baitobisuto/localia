import "server-only";
import { cookies } from "next/headers";
import { notFound, redirect, unstable_rethrow } from "next/navigation";
import { apiUrl } from "./api";

// En producción la cookie usa el prefijo __Host- (Secure, Path=/, sin Domain); en desarrollo HTTP no puede llevarlo.
export const COOKIE_SESION = process.env.NODE_ENV === "production" ? "__Host-proximolar_admin" : "proximolar_admin";

// El panel solo existe donde se habilita expresamente (instancia privada del homelab). En Vercel, /admin responde 404.
export function adminHabilitado(): boolean {
  return process.env.ADMIN_HABILITADO === "true";
}

// Corta cualquier página o acción del panel si no está habilitado en este despliegue.
export function exigirAdminHabilitado(): void {
  if (!adminHabilitado()) notFound();
}

export class ErrorAdmin extends Error {
  constructor(public readonly estado: number, public readonly codigo: string, mensaje: string) { super(mensaje); }
}

type Cuerpo = unknown;

// Única puerta del panel hacia /api/admin: añade el token de la cookie, nunca cachea y traduce 401/403 en redirecciones.
// El backend aplica la autorización; esto solo mejora la experiencia.
export async function peticionAdmin<T>(metodo: "GET" | "POST" | "PUT" | "DELETE", ruta: string, cuerpo?: Cuerpo): Promise<T> {
  exigirAdminHabilitado();
  const token = (await cookies()).get(COOKIE_SESION)?.value;
  if (!token) redirect("/admin/acceso");
  // FormData (subida de fotos) viaja como multipart y el propio fetch fija su Content-Type con el boundary.
  const esFormulario = cuerpo instanceof FormData;
  const esBinario = cuerpo instanceof Blob;
  let respuesta: Response;
  try {
    respuesta = await fetch(`${apiUrl}/admin${ruta}`, {
      method: metodo, cache: "no-store", signal: AbortSignal.timeout(30000),
      headers: { Authorization: `Bearer ${token}`, ...(cuerpo === undefined || esFormulario ? {} : { "Content-Type": esBinario ? "image/webp" : "application/json" }) },
      body: cuerpo === undefined ? undefined : esFormulario || esBinario ? cuerpo : JSON.stringify(cuerpo),
    });
  } catch {
    console.error(`operacion=consultar_admin metodo=${metodo} resultado=conexion_fallida`);
    throw new ErrorAdmin(503, "SIN_CONEXION", "No se ha podido conectar con el servidor. Inténtalo de nuevo.");
  }
  if (respuesta.status === 401) redirect("/admin/acceso?caducada=1");
  const datos = respuesta.status === 204 ? undefined : await respuesta.json().catch(() => undefined);
  if (respuesta.status === 403 && datos?.codigo === "CAMBIO_CONTRASENA_OBLIGATORIO") redirect("/admin/cuenta?obligatorio=1");
  if (!respuesta.ok) {
    console.error(`operacion=consultar_admin metodo=${metodo} estado=${respuesta.status}`);
    throw new ErrorAdmin(respuesta.status, datos?.codigo ?? "ERROR", datos?.mensaje ?? "No se ha podido completar la operación.");
  }
  return datos as T;
}

// Inicia sesión sin token; identifica al visitante ante el límite de intentos del backend con el secreto compartido.
export async function solicitarSesion(usuario: string, contrasena: string, ipVisitante?: string): Promise<{ token: string; expiraEn: string }> {
  exigirAdminHabilitado();
  const secreto = process.env.SOLICITUDES_TOKEN_FRONTEND;
  const identificacion: Record<string, string> = secreto && ipVisitante ? { "X-Cliente-IP": ipVisitante, "X-Frontend-Token": secreto } : {};
  let respuesta: Response;
  try {
    respuesta = await fetch(`${apiUrl}/admin/sesion`, {
      method: "POST", cache: "no-store", signal: AbortSignal.timeout(15000),
      headers: { "Content-Type": "application/json", ...identificacion }, body: JSON.stringify({ usuario, contrasena }),
    });
  } catch {
    throw new ErrorAdmin(503, "SIN_CONEXION", "No se ha podido conectar con el servidor.");
  }
  const datos = await respuesta.json().catch(() => undefined);
  if (!respuesta.ok) throw new ErrorAdmin(respuesta.status, datos?.codigo ?? "ERROR",
    respuesta.status === 429 ? "Demasiados intentos. Espera unos minutos." : datos?.mensaje ?? "No se ha podido iniciar sesión.");
  return datos;
}

// Convierte un error en un mensaje mostrable sin filtrar detalles internos. Relanza las redirecciones y el 404 de Next
// (sesión caducada, cambio de contraseña obligatorio, panel deshabilitado) para que una acción no las convierta en un error.
export function mensajeError(error: unknown): string {
  unstable_rethrow(error);
  return error instanceof ErrorAdmin ? error.message : "No se ha podido completar la operación.";
}
