"use server";

import { cookies, headers } from "next/headers";
import { redirect } from "next/navigation";
import { COOKIE_SESION, ErrorAdmin, exigirAdminHabilitado, mensajeError, peticionAdmin, solicitarSesion } from "@/lib/api-admin";
import type { EstadoFormulario } from "@/lib/tipos-admin";

// Lee un campo de texto del formulario sin aceptar ficheros ni valores ausentes.
function texto(formulario: FormData, nombre: string): string {
  const valor = formulario.get(nombre);
  return typeof valor === "string" ? valor : "";
}

// Inicia sesión y guarda el token en una cookie httpOnly, Secure en producción y SameSite=Strict (defensa CSRF adicional).
export async function iniciarSesion(_previo: EstadoFormulario, formulario: FormData): Promise<EstadoFormulario> {
  exigirAdminHabilitado();
  const usuario = texto(formulario, "usuario").trim(), contrasena = texto(formulario, "contrasena");
  if (!usuario || !contrasena || usuario.length > 60 || contrasena.length > 128) return { error: "Introduce usuario y contraseña." };
  let sesion;
  try {
    const cabeceras = await headers();
    const ip = cabeceras.get("x-real-ip") ?? cabeceras.get("x-forwarded-for")?.split(",")[0]?.trim();
    sesion = await solicitarSesion(usuario, contrasena, ip && /^[0-9a-fA-F:.]{2,45}$/.test(ip) ? ip : undefined);
  } catch (error) {
    return { error: mensajeError(error), valores: { usuario } };
  }
  (await cookies()).set(COOKIE_SESION, sesion.token, {
    httpOnly: true, secure: process.env.NODE_ENV === "production", sameSite: "strict", path: "/", expires: new Date(sesion.expiraEn),
  });
  redirect("/admin");
}

// Cierra la sesión en el backend (si aún es válida) y borra siempre la cookie local.
export async function cerrarSesion(): Promise<void> {
  exigirAdminHabilitado();
  try { await peticionAdmin("DELETE", "/sesion"); }
  catch (error) { if (!(error instanceof ErrorAdmin)) throw error; }
  finally { (await cookies()).delete(COOKIE_SESION); }
  redirect("/admin/acceso?salida=1");
}

// Cambia la contraseña propia; el backend valida la política y cierra las demás sesiones.
export async function cambiarContrasena(_previo: EstadoFormulario, formulario: FormData): Promise<EstadoFormulario> {
  const actual = texto(formulario, "actual"), nueva = texto(formulario, "nueva"), repetida = texto(formulario, "repetida");
  if (nueva !== repetida) return { error: "Las dos contraseñas nuevas no coinciden." };
  try { await peticionAdmin("PUT", "/sesion/contrasena", { actual, nueva }); }
  catch (error) { return { error: mensajeError(error) }; }
  return { ok: "Contraseña actualizada. Se han cerrado tus otras sesiones." };
}
