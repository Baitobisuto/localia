"use client";

import { useActionState } from "react";
import { cambiarContrasena } from "../../acciones-sesion";

// Cambio de contraseña con confirmación; los mensajes se anuncian a lectores de pantalla.
export function FormularioContrasena() {
  const [estado, accion, pendiente] = useActionState(cambiarContrasena, {});
  return <form action={accion} className="admin-form" aria-busy={pendiente}>
    <div className="admin-campo"><label htmlFor="actual">Contraseña actual</label><input id="actual" name="actual" type="password" autoComplete="current-password" required maxLength={128}/></div>
    <div className="admin-campo"><label htmlFor="nueva">Nueva contraseña</label><input id="nueva" name="nueva" type="password" autoComplete="new-password" required minLength={12} maxLength={128} aria-describedby="politica"/>
      <small id="politica">Entre 12 y 128 caracteres, con letras y números, sin incluir tu usuario.</small></div>
    <div className="admin-campo"><label htmlFor="repetida">Repite la nueva contraseña</label><input id="repetida" name="repetida" type="password" autoComplete="new-password" required minLength={12} maxLength={128}/></div>
    {estado.error && <p className="admin-error" role="alert">{estado.error}</p>}
    {estado.ok && <p className="admin-ok" role="status">{estado.ok}</p>}
    <button className="button" disabled={pendiente}>Cambiar contraseña</button>
  </form>;
}
