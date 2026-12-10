import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { FilaInforme, InformeAnalitica, MunicipioAdmin } from "@/lib/tipos-admin";
import { CANALES, haceDias } from "@/lib/informe-comercio";
import { GraficoBarras } from "@/components/admin/GraficoBarras";

export const metadata = { title: "Analítica" };
const NOMBRES: Record<string, string> = {
  VISTA_PAGINA: "Páginas vistas", VISTA_COMERCIO: "Fichas de negocio vistas", VISTA_EVENTO: "Eventos vistos", VISTA_MUNICIPIO: "Guías municipales vistas",
  BUSQUEDA: "Búsquedas con filtros", CLIC_LLAMAR: "Pulsaciones en «Llamar»", CLIC_WHATSAPP: "Pulsaciones en WhatsApp", CLIC_COMO_LLEGAR: "Pulsaciones en «Cómo llegar»",
  CLIC_WEB: "Pulsaciones en la web del negocio", CLIC_INSCRIPCION: "Pulsaciones en entradas o inscripción", CLIC_COMPARTIR: "Pulsaciones en «Compartir»", IMPRESION_PROMOCION: "Impresiones de posiciones promocionadas",
};
type Filtros = { desde?: string; hasta?: string; municipioId?: string; prueba?: string };
const FECHA = /^\d{4}-\d{2}-\d{2}$/;

// Tabla de los más activos; los negocios enlazan a su informe individual.
function Tabla({ titulo, filas, enlace }: { titulo: string; filas: FilaInforme[]; enlace?: (id: number) => string }) {
  return <section><h2>{titulo}</h2>{filas.length === 0 ? <p className="admin-vacio">Sin datos en este periodo.</p> :
    <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th scope="col">Nombre</th><th scope="col">Vistas</th><th scope="col">Interacciones</th></tr></thead>
      <tbody>{filas.map(f => <tr key={f.id}><td>{enlace ? <Link href={enlace(f.id)}>{f.nombre}</Link> : f.nombre}</td><td>{f.vistas}</td><td>{f.interacciones}</td></tr>)}</tbody></table></div>}</section>;
}

// Informe de analítica agregada por intervalo y municipio. Por defecto excluye el tráfico de prueba.
export default async function Analitica({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const hasta = FECHA.test(p.hasta ?? "") ? p.hasta! : haceDias(0);
  const desde = FECHA.test(p.desde ?? "") ? p.desde! : haceDias(29);
  const municipioId = /^\d{1,9}$/.test(p.municipioId ?? "") ? p.municipioId : undefined;
  const prueba = p.prueba === "1";
  const q = new URLSearchParams({ desde, hasta, incluirPrueba: String(prueba), ...(municipioId ? { municipioId } : {}) });
  const [informe, municipios] = await Promise.all([peticionAdmin<InformeAnalitica>("GET", `/analitica?${q}`), peticionAdmin<MunicipioAdmin[]>("GET", "/municipios")]);
  const totales = Object.entries(informe.totalesPorTipo);
  return <>
    <h1>Analítica</h1>
    <p><Link href="/admin/analitica/comercios">Informes individuales de negocios</Link> (comparación de periodos, CSV e impresión).</p>
    <p>Contadores diarios agregados, sin cookies ni datos personales. Son <strong>vistas e interacciones, no personas</strong>: cada conexión suma como mucho una vez
      al día por página o acción. Los robots conocidos y los navegadores que piden no ser medidos quedan fuera, así que las cifras son un mínimo, no un total exacto.
      Las pulsaciones en «Llamar», WhatsApp, etc. miden intención de contacto, no contactos realizados.</p>
    <form className="admin-filtros">
      <div className="admin-campo"><label htmlFor="desde">Desde</label><input id="desde" name="desde" type="date" defaultValue={desde}/></div>
      <div className="admin-campo"><label htmlFor="hasta">Hasta</label><input id="hasta" name="hasta" type="date" defaultValue={hasta}/></div>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={municipioId ?? ""}>
        <option value="">Todos</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
      <label className="admin-check"><input type="checkbox" name="prueba" value="1" defaultChecked={prueba}/> Incluir tráfico de prueba</label>
      <button className="button">Ver informe</button>
    </form>
    {totales.length === 0 ? <p className="admin-vacio">No hay actividad registrada en este periodo{prueba ? "" : " (sin contar el tráfico de prueba)"}.</p> : <>
      <section><h2>Resumen</h2><dl className="admin-datos">{totales.map(([tipo, total]) => <div key={tipo}><dt>{NOMBRES[tipo] ?? tipo}</dt><dd>{total}</dd></div>)}</dl></section>
      <section><h2>Evolución diaria</h2>
        <p className="admin-nota">«Vistas» suma páginas, fichas, eventos y guías (abrir una ficha cuenta como página y como ficha); «Interacciones», las pulsaciones de contacto, inscripción y compartir.</p>
        <GraficoBarras titulo="Vistas" dias={informe.porDia} valor={n => informe.porDia[n].vistas}/>
        <GraficoBarras titulo="Interacciones" dias={informe.porDia} valor={n => informe.porDia[n].interacciones}/>
        <details className="informe-detalle"><summary>Tabla de evolución diaria</summary><div className="admin-tabla-envoltorio"><table className="admin-tabla">
          <thead><tr><th scope="col">Día</th><th scope="col">Vistas</th><th scope="col">Interacciones</th></tr></thead>
          <tbody>{informe.porDia.map(d => <tr key={d.fecha}><td>{d.fecha}</td><td>{d.vistas}</td><td>{d.interacciones}</td></tr>)}</tbody></table></div></details></section>
      <Tabla titulo="Negocios con más actividad" filas={informe.comercios} enlace={id => `/admin/analitica/comercios/${id}?${new URLSearchParams({ desde, hasta, ...(prueba ? { prueba: "1" } : {}) })}`}/>
      <Tabla titulo="Eventos con más actividad" filas={informe.eventos}/>
      <section><h2>Categorías más buscadas</h2>{informe.categoriasBuscadas.length ? <ul>{informe.categoriasBuscadas.map(c => <li key={c.id}>{c.nombre}: {c.total}</li>)}</ul> : <p className="admin-vacio">Sin búsquedas por categoría.</p>}</section>
      {!municipioId && <section><h2>Municipios</h2><ul>{informe.municipios.map(m => <li key={m.id}>{m.nombre}: {m.total}</li>)}</ul></section>}
      <section><h2>Canal de llegada (enlaces con ?o=)</h2>
        <p className="admin-nota">Suma todas las vistas (páginas, fichas, eventos y guías): una misma llegada puede contar en varias. Útil para comparar canales entre sí, no como número de visitas.</p>
        <ul>{Object.entries(informe.origenes).map(([o, t]) => <li key={o}>{CANALES[o] ?? o}: {t}</li>)}</ul></section>
    </>}
  </>;
}
