import Link from "next/link";
import { notFound } from "next/navigation";
import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import type { InformeComercio } from "@/lib/tipos-admin";
import { CANALES, COMPARACIONES, METRICAS_INFORME, informeVacio, normalizarParametros, periodoAbierto, variacion, type ParametrosInforme } from "@/lib/informe-comercio";
import { BotonImprimir } from "@/components/admin/BotonImprimir";
import { GraficoBarras } from "@/components/admin/GraficoBarras";

export const metadata = { title: "Informe de un negocio" };

// Informe individual de actividad de un negocio, imprimible para presentárselo. Solo muestra cifras medidas.
export default async function InformeNegocio({ params, searchParams }: { params: Promise<{ id: string }>; searchParams: Promise<ParametrosInforme> }) {
  const { id } = await params;
  if (!/^\d{1,12}$/.test(id)) notFound();
  const p = normalizarParametros(await searchParams);
  let i: InformeComercio;
  try { i = await peticionAdmin<InformeComercio>("GET", `/analitica/comercios/${id}?${p.consulta}`); }
  catch (error) {
    if (error instanceof ErrorAdmin && error.estado === 404) notFound();
    if (error instanceof ErrorAdmin && error.estado === 400) return <><h1>Informe de un negocio</h1><p className="admin-error" role="alert">{error.message}</p><p><Link href={`/admin/analitica/comercios/${id}`}>Volver a los últimos 30 días</Link></p></>;
    throw error;
  }
  const vacio = informeVacio(i);
  const metrica = (tipo: string) => i.metricas.find(m => m.tipo === tipo) ?? { tipo, total: 0, desdePromocion: 0, anterior: null };
  const vistas = metrica("VISTA_COMERCIO"), compartida = metrica("CLIC_COMPARTIR"), impresiones = metrica("IMPRESION_PROMOCION");
  const compara = i.desdeComparacion !== null;
  const contactos = i.metricas.filter(m => METRICAS_INFORME[m.tipo]?.clase === "Intención de contacto").reduce((a, m) => a + m.total, 0);
  const contactosAntes = compara ? i.metricas.filter(m => METRICAS_INFORME[m.tipo]?.clase === "Intención de contacto").reduce((a, m) => a + (m.anterior ?? 0), 0) : null;
  const canales = Object.keys({ ...i.canales, ...i.canalesComparacion }).sort((a, b) => (i.canales[b] ?? 0) - (i.canales[a] ?? 0));
  const generado = new Intl.DateTimeFormat("es-ES", { dateStyle: "long", timeZone: "Europe/Madrid" }).format(new Date());
  return <article className="informe">
    <p className="no-imprimir"><Link href="/admin/analitica/comercios">← Informes de negocios</Link> · <Link href={`/admin/comercios/${i.comercioId}`}>Editar la ficha</Link></p>
    <header className="informe-cabecera">
      <p className="informe-marca">ProxiMolar · Informe de actividad</p>
      <h1>{i.nombre}</h1>
      <p>{i.categoria} · {i.municipio}{!i.activo && <> · <span className="admin-etiqueta admin-etiqueta-neutra">No publicado</span></>}</p>
      <p>Periodo: <strong>{i.desde}</strong> a <strong>{i.hasta}</strong>{compara && <> · comparado con {i.desdeComparacion} a {i.hastaComparacion}</>}
        {i.incluyePrueba && <> · <strong>incluye tráfico de prueba (no presentar al negocio)</strong></>}</p>
      {periodoAbierto(i.hasta) && <p className="admin-nota">El periodo incluye el día de hoy, que aún no está completo.</p>}
      <p className="admin-nota">Generado el {generado}. Ficha pública: proximolar.es/{i.municipioSlug}/comercios/{i.slug}</p>
    </header>

    <form className="admin-filtros no-imprimir">
      <div className="admin-campo"><label htmlFor="desde">Desde</label><input id="desde" name="desde" type="date" defaultValue={p.desde}/></div>
      <div className="admin-campo"><label htmlFor="hasta">Hasta</label><input id="hasta" name="hasta" type="date" defaultValue={p.hasta}/></div>
      <div className="admin-campo"><label htmlFor="comparar">Comparar con</label><select id="comparar" name="comparar" defaultValue={p.comparar}>
        {Object.entries(COMPARACIONES).map(([v, n]) => <option key={v} value={v}>{n}</option>)}</select></div>
      <label className="admin-check"><input type="checkbox" name="prueba" value="1" defaultChecked={p.prueba}/> Incluir tráfico de prueba</label>
      <button className="button">Ver informe</button>
    </form>
    <p className="no-imprimir informe-acciones"><BotonImprimir/> <a className="button button-outline" href={`/admin/analitica/comercios/${i.comercioId}/csv?${p.enlace}`} download>Descargar CSV</a></p>

    {vacio ? <p className="admin-vacio" role="status">No hay actividad medida para este negocio en el periodo{compara ? " ni en el de comparación" : ""}{p.prueba ? "" : " (sin contar el tráfico de prueba)"}.
      Esto no significa que nadie lo haya visto: la medición no cuenta a quien bloquea JavaScript o pide no ser medido.</p> : <>
      <section><h2>Resumen</h2>
        <dl className="informe-cifras">
          <div><dt>Vistas de la ficha</dt><dd>{vistas.total}</dd><dd className="admin-nota">{variacion(vistas.total, vistas.anterior)}</dd></div>
          <div><dt>Intenciones de contacto</dt><dd>{contactos}</dd><dd className="admin-nota">{variacion(contactos, contactosAntes)}</dd></div>
          <div><dt>Pulsaciones en «Compartir»</dt><dd>{compartida.total}</dd><dd className="admin-nota">{variacion(compartida.total, compartida.anterior)}</dd></div>
          {(impresiones.total > 0 || !!impresiones.anterior) && <div><dt>Impresiones promocionadas</dt><dd>{impresiones.total}</dd><dd className="admin-nota">{variacion(impresiones.total, impresiones.anterior)}</dd></div>}
        </dl>
      </section>
      <section><h2>Detalle por acción</h2><div className="admin-tabla-envoltorio"><table className="admin-tabla">
        <thead><tr><th scope="col">Métrica</th><th scope="col">Tipo</th><th scope="col">Total</th><th scope="col">Desde promociones</th>{compara && <th scope="col">Variación</th>}</tr></thead>
        <tbody>{i.metricas.map(m => <tr key={m.tipo}><th scope="row">{METRICAS_INFORME[m.tipo]?.nombre ?? m.tipo}</th><td>{METRICAS_INFORME[m.tipo]?.clase}</td>
          <td>{m.total}</td><td>{m.desdePromocion}</td>{compara && <td>{variacion(m.total, m.anterior)}</td>}</tr>)}</tbody></table></div></section>
      <section><h2>Evolución</h2>
        <GraficoBarras titulo="Vistas de la ficha" dias={i.porDia} valor={n => i.porDia[n].vistas}/>
        <GraficoBarras titulo="Intenciones de contacto" dias={i.porDia} valor={n => i.porDia[n].contactos}/>
        <details className="informe-detalle"><summary>Tabla de evolución diaria</summary><div className="admin-tabla-envoltorio"><table className="admin-tabla">
          <thead><tr><th scope="col">Día</th><th scope="col">Vistas</th><th scope="col">Intenciones de contacto</th><th scope="col">«Compartir»</th></tr></thead>
          <tbody>{i.porDia.map(d => <tr key={d.fecha}><td>{d.fecha}</td><td>{d.vistas}</td><td>{d.contactos}</td><td>{d.compartidos}</td></tr>)}</tbody></table></div></details>
      </section>
      <section><h2>Canal de llegada a la ficha</h2>{canales.length === 0 ? <p className="admin-vacio">Sin vistas de la ficha en el periodo.</p> :
        <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th scope="col">Canal</th><th scope="col">Vistas</th>{compara && <th scope="col">Variación</th>}</tr></thead>
          <tbody>{canales.map(c => <tr key={c}><th scope="row">{CANALES[c] ?? c}</th><td>{i.canales[c] ?? 0}</td>{compara && <td>{variacion(i.canales[c] ?? 0, i.canalesComparacion[c] ?? 0)}</td>}</tr>)}</tbody></table></div>}</section>
    </>}

    <section className="informe-notas"><h2>Cómo leer este informe</h2><ul>
      <li><strong>Vistas</strong>: aperturas de la ficha. Una misma conexión cuenta como mucho una vez al día, pero no son personas: no medimos visitantes únicos.</li>
      <li><strong>Intenciones de contacto</strong>: pulsaciones en Llamar, WhatsApp, Cómo llegar o la web. Indican interés, no llamadas, mensajes ni visitas realizadas.</li>
      <li><strong>Impresiones</strong>: veces que se mostró el negocio en una posición promocionada. No incluye su aparición en listados normales ni en Google.</li>
      <li>«Directo o buscadores» agrupa las llegadas sin canal declarado en el enlace (incluidas las que llegan desde una posición promocionada). Las búsquedas en Google no se miden aquí.</li>
      <li>Comparación: con menos de 10 en el periodo anterior se indica la diferencia en unidades, no en porcentaje. Un periodo anterior a la puesta en marcha de la medición aparece a 0.</li>
      <li>Las cifras son un mínimo medido sin cookies ni datos personales: no cuentan a quien bloquea JavaScript, usa Global Privacy Control o Do Not Track, o lo ha desactivado.</li>
      <li>Aparecer en ProxiMolar es gratuito; este informe no implica ninguna relación comercial ni certifica la calidad del negocio.</li>
    </ul></section>
  </article>;
}
