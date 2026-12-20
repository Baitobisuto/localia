import Link from "next/link";

// Secciones del panel en un único sitio para la barra lateral (escritorio) y la barra desplazable (móvil).
export const seccionesAdmin = [
  { ruta: "/admin", titulo: "Inicio" },
  { ruta: "/admin/comercios", titulo: "Negocios" },
  { ruta: "/admin/eventos", titulo: "Agenda" },
  { ruta: "/admin/carreras", titulo: "Carreras" },
  { ruta: "/admin/ingesta", titulo: "Ingesta de eventos" },
  { ruta: "/admin/solicitudes", titulo: "Solicitudes" },
  { ruta: "/admin/analitica", titulo: "Analítica" },
  { ruta: "/admin/campanas", titulo: "Campañas" },
  { ruta: "/admin/municipios", titulo: "Municipios" },
  { ruta: "/admin/categorias", titulo: "Categorías" },
  { ruta: "/admin/auditoria", titulo: "Auditoría" },
  { ruta: "/admin/cuenta", titulo: "Mi cuenta" },
] as const;

// Navegación del panel con la sección activa marcada para lectores de pantalla.
export function NavegacionAdmin({ activa }: { activa?: string }) {
  return <nav className="admin-nav" aria-label="Secciones de administración"><ul>
    {seccionesAdmin.map(s => <li key={s.ruta}><Link href={s.ruta} aria-current={activa === s.ruta ? "page" : undefined}>{s.titulo}</Link></li>)}
  </ul></nav>;
}
