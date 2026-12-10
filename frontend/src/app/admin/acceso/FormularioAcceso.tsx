"use client";

import { useActionState } from "react";
import { iniciarSesion } from "../acciones-sesion";

// Formulario de acceso accesible; conserva el usuario si falla y nunca la contraseña.
export function FormularioAcceso() {
  const [estado, accion, pendiente] = useActionState(iniciarSesion, {});
  return <form action={accion} className="admin-form admin-acceso-form" aria-busy={pendiente}>
    <div className="admin-campo"><label htmlFor="usuario">Usuario</label>
      <input id="usuario" name="usuario" autoComplete="username" required maxLength={60} defaultValue={estado.valores?.usuario} autoCapitalize="none"/></div>
    <div className="admin-campo"><label htmlFor="contrasena">Contraseña</label>
      <input id="contrasena" name="contrasena" type="password" autoComplete="current-password" required maxLength={128}/></div>
    {estado.error && <p className="admin-error" role="alert">{estado.error}</p>}
    <button className="button" disabled={pendiente}>{pendiente ? "Entrando…" : "Entrar"}</button>
  </form>;
}
