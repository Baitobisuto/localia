import { peticionAdmin } from "@/lib/api-admin";
import type { CuentaAdmin } from "@/lib/tipos-admin";
import { NavegacionAdmin } from "@/components/admin/NavegacionAdmin";
import { cerrarSesion } from "../acciones-sesion";

// Comprueba la sesión con el backend antes de pintar cualquier sección y muestra la navegación del panel.
export default async function LayoutPanel({ children }: { children: React.ReactNode }) {
  const cuenta = await peticionAdmin<CuentaAdmin>("GET", "/sesion");
  return <div className="admin-marco">
    <aside className="admin-lateral">
      <p className="admin-usuario">Sesión: <strong>{cuenta.nombreVisible}</strong></p>
      <NavegacionAdmin/>
      <form action={cerrarSesion}><button className="button button-outline admin-salir">Cerrar sesión</button></form>
    </aside>
    <div className="admin-contenido" id="admin-contenido">{children}</div>
  </div>;
}
