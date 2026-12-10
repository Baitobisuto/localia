import Link from "next/link";
import type { EjecucionAdmin } from "@/lib/tipos-admin";
import { RESULTADO_EJECUCION, duracion, fechaHora } from "./etiquetas";

// Historial de ejecuciones: origen legible («Automatización (n8n)» o «Manual — nombre») y contadores de candidatos.
// El identificador técnico del origen (nombre de credencial o usuario, nunca un secreto) queda en «Detalles».
export function TablaEjecuciones({ ejecuciones, conFuente = true }: { ejecuciones: EjecucionAdmin[]; conFuente?: boolean }) {
  return <div className="admin-tabla-envoltorio"><table className="admin-tabla admin-tabla-adaptable">
    <caption className="visually-hidden">Ejecuciones de ingesta, la más reciente primero</caption>
    <thead><tr><th scope="col">Inicio</th>{conFuente && <th scope="col">Fuente</th>}<th scope="col">Origen</th><th scope="col">Resultado</th>
      <th scope="col" className="admin-num">Recibidos</th><th scope="col" className="admin-num">Candidatos nuevos</th><th scope="col" className="admin-num">Duplicados</th>
      <th scope="col" className="admin-num">Descartados</th><th scope="col" className="admin-num">Publicados</th><th scope="col" className="admin-num">Duración</th></tr></thead>
    <tbody>{ejecuciones.map(e => {
      const [resultado, clase] = RESULTADO_EJECUCION[e.resultadoDetalle] ?? [e.estado.toLowerCase(), "admin-etiqueta-neutra"];
      return <tr key={e.id}>
        <td data-etiqueta="Inicio" className="admin-nowrap">{fechaHora.format(new Date(e.iniciadaEn))}</td>
        {conFuente && <td data-etiqueta="Fuente" className="admin-texto-normal"><Link href={`/admin/ingesta/fuentes/${e.fuenteId}`}>{e.fuente}</Link></td>}
        <td data-etiqueta="Origen" className="admin-texto-normal"><span title={e.origenDetalle}>{e.origenLegible}</span>
          <details className="admin-desplegable"><summary>Detalles</summary><dl className="admin-datos admin-datos-compactos">
          <dt>Ejecución</dt><dd>#{e.id}</dd>
          <dt>Identificador técnico</dt><dd><code>{e.origenDetalle}</code></dd>
          <dt>Finalizada</dt><dd>{e.finalizadaEn ? fechaHora.format(new Date(e.finalizadaEn)) : "—"}</dd>
          <dt>Error</dt><dd>{e.error ?? "—"}</dd>
        </dl></details></td>
        <td data-etiqueta="Resultado"><span className={`admin-etiqueta ${clase}`}>{resultado}</span>
          {e.error && <small className="admin-recorte" title={e.error}>{e.error}</small>}</td>
        <td data-etiqueta="Recibidos" className="admin-num">{e.recibidos}</td>
        <td data-etiqueta="Candidatos nuevos" className="admin-num">{e.nuevos}</td>
        <td data-etiqueta="Duplicados" className="admin-num">{e.duplicados}</td>
        <td data-etiqueta="Descartados" className="admin-num">{e.descartados}</td>
        <td data-etiqueta="Publicados" className="admin-num">{e.publicados}</td>
        <td data-etiqueta="Duración" className="admin-num">{duracion(e.duracionMs)}</td>
      </tr>;
    })}</tbody></table></div>;
}
