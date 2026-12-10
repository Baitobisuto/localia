import Link from "next/link";
import { seccionesAdmin } from "@/components/admin/NavegacionAdmin";
import { peticionAdmin } from "@/lib/api-admin";

export const metadata = { title: "Inicio" };

// Portada del panel: trabajo pendiente y accesos directos a cada sección.
export default async function InicioAdmin() {
  const pendientes = await peticionAdmin<{ comercio: number; publicidad: number }>("GET", "/solicitudes/pendientes");
  return <>
    <h1>Panel de administración</h1>
    <p>Gestiona el contenido de ProxiMolar sin tocar la base de datos ni el código. Cada cambio queda registrado en la auditoría.</p>
    {pendientes.comercio + pendientes.publicidad > 0 ? <p className="admin-aviso">
      Pendientes: <Link href="/admin/solicitudes?tipo=comercio">{pendientes.comercio} de negocios</Link> y <Link href="/admin/solicitudes?tipo=publicidad">{pendientes.publicidad} de publicidad</Link>.</p>
      : <p className="admin-ok">No hay solicitudes pendientes.</p>}
    <div className="admin-tarjetas">{seccionesAdmin.filter(s => s.ruta !== "/admin").map(s => <Link key={s.ruta} className="admin-tarjeta" href={s.ruta}>{s.titulo}</Link>)}</div>
  </>;
}
