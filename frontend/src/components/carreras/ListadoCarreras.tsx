import Link from "next/link";
import type { Carrera } from "@/lib/types";
import { mesCarrera } from "@/lib/carreras";
import { TarjetaCarrera } from "./TarjetaCarrera";

// Resultados agrupados por mes con paginación por enlaces reales (rastreables y sin scroll infinito).
export function ListadoCarreras({ carreras, pagina, totalPaginas, enlacePagina, agrupar = true }:
  { carreras: Carrera[]; pagina: number; totalPaginas: number; enlacePagina: (n: number) => string; agrupar?: boolean }) {
  const grupos: { mes: string; carreras: Carrera[] }[] = [];
  for (const c of carreras) {
    const mes = agrupar ? mesCarrera(c.fechaInicio) : "";
    const g = grupos.at(-1);
    if (g && g.mes === mes) g.carreras.push(c); else grupos.push({ mes, carreras: [c] });
  }
  return <>
    {grupos.map(g => <section key={g.mes || "todas"} className="cr-grupo" aria-label={g.mes || "Resultados"}>
      {g.mes && <h2 className="cr-mes">{g.mes}</h2>}
      <div className="cr-lista">{g.carreras.map(c => <TarjetaCarrera key={c.eventoId} carrera={c}/>)}</div>
    </section>)}
    {totalPaginas > 1 && <nav className="cr-paginacion" aria-label="Páginas de resultados">
      {pagina > 1 && <Link rel="prev" href={enlacePagina(pagina - 1)}>← Anterior</Link>}
      {Array.from({ length: totalPaginas }, (_, i) => i + 1).map(n => n === pagina
        ? <span key={n} aria-current="page">{n}</span> : <Link key={n} href={enlacePagina(n)}>{n}</Link>)}
      {pagina < totalPaginas && <Link rel="next" href={enlacePagina(pagina + 1)}>Siguiente →</Link>}
    </nav>}
  </>;
}
