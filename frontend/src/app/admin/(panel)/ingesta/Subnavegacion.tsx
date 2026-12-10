import Link from "next/link";

const SECCIONES = [["/admin/ingesta", "Candidatos"], ["/admin/ingesta/fuentes", "Fuentes"], ["/admin/ingesta/ejecuciones", "Ejecuciones"], ["/admin/ingesta/credenciales", "Credenciales"]] as const;

// Pestañas de la sección de ingesta.
export function Subnavegacion({ activa }: { activa: string }) {
  return <nav className="admin-filtros" aria-label="Secciones de ingesta">
    {SECCIONES.map(([ruta, titulo]) => <Link key={ruta} href={ruta} aria-current={activa === ruta ? "page" : undefined}>{titulo}</Link>)}
  </nav>;
}
