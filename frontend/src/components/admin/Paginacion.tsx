import Link from "next/link";

// Enlaces anterior/siguiente que conservan el resto de filtros de la URL.
export function Paginacion({ pagina, totalPaginas, ruta, parametros }: { pagina: number; totalPaginas: number; ruta: string; parametros: Record<string, string | undefined> }) {
  if (totalPaginas <= 1) return null;
  const enlace = (p: number) => {
    const q = new URLSearchParams(Object.entries(parametros).filter((e): e is [string, string] => Boolean(e[1])));
    q.set("pagina", String(p));
    return `${ruta}?${q}`;
  };
  return <nav className="admin-paginacion" aria-label="Paginación">
    {pagina > 0 ? <Link href={enlace(pagina - 1)}>← Anterior</Link> : <span/>}
    <span>Página {pagina + 1} de {totalPaginas}</span>
    {pagina + 1 < totalPaginas ? <Link href={enlace(pagina + 1)}>Siguiente →</Link> : <span/>}
  </nav>;
}

// Convierte el parámetro de página de la URL en un entero seguro (0 por defecto).
export function leerPagina(valor: string | undefined): number {
  const n = Number(valor);
  return Number.isInteger(n) && n >= 0 && n < 10000 ? n : 0;
}
