import Link from "next/link";
import { seccionesAdmin } from "@/components/admin/NavegacionAdmin";

export const metadata = { title: "Inicio" };

// Portada del panel: accesos directos a cada sección disponible.
export default function InicioAdmin() {
  return <>
    <h1>Panel de administración</h1>
    <p>Gestiona el contenido de ProxiMolar sin tocar la base de datos ni el código. Cada cambio queda registrado en la auditoría.</p>
    <div className="admin-tarjetas">{seccionesAdmin.filter(s => s.ruta !== "/admin").map(s => <Link key={s.ruta} className="admin-tarjeta" href={s.ruta}>{s.titulo}</Link>)}</div>
  </>;
}
