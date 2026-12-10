import { peticionAdmin } from "@/lib/api-admin";
import type { FuenteEventoAdmin, MunicipioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { ejecutarFuente, guardarFuente } from "../acciones";
import { Subnavegacion } from "../Subnavegacion";

export const metadata = { title: "Fuentes de eventos" };
const fechaHora = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });

// Campos de una fuente; la publicación automática exige además INGESTA_PUBLICACION_AUTOMATICA=true en el servidor.
function CamposFuente({ f, municipios }: { f?: FuenteEventoAdmin; municipios: MunicipioAdmin[] }) {
  const id = f?.id ?? "nueva";
  const sel = (nombre: string, etiqueta: string, opciones: string[], valor?: string) => <div className="admin-campo"><label htmlFor={`${nombre}${id}`}>{etiqueta}</label>
    <select id={`${nombre}${id}`} name={nombre} defaultValue={valor ?? opciones[0]}>{opciones.map(o => <option key={o} value={o}>{o}</option>)}</select></div>;
  const txt = (nombre: string, etiqueta: string, valor?: string | null, props: Record<string, unknown> = {}) => <div className="admin-campo">
    <label htmlFor={`${nombre}${id}`}>{etiqueta}</label><input id={`${nombre}${id}`} name={nombre} defaultValue={valor ?? ""} {...props}/></div>;
  const caja = (nombre: string, etiqueta: string, valor?: boolean) => <label className="admin-check"><input type="checkbox" name={nombre} defaultChecked={valor}/> {etiqueta}</label>;
  return <div className="admin-rejilla">
    {txt("nombre", "Nombre", f?.nombre, { required: true, maxLength: 200 })}
    <div className="admin-campo"><label htmlFor={`municipioId${id}`}>Municipio</label><select id={`municipioId${id}`} name="municipioId" defaultValue={f?.municipioId ?? ""}>
      <option value="">Comarcal (varios municipios)</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
    {txt("tipo", "Tipo (AYUNTAMIENTO, ASOCIACION…)", f?.tipo, { required: true, pattern: "[A-Z_]{2,40}" })}
    {sel("grupo", "Grupo", ["EVENTOS", "DEPORTES"], f?.grupo)}
    {txt("url", "Web de la fuente", f?.url, { type: "url", required: true, maxLength: 2000 })}
    {sel("estrategia", "Estrategia", ["MANUAL", "ICAL", "API_WORDPRESS_EVENTOS", "RSS", "HTML"], f?.estrategia)}
    {txt("urlFeed", "URL del feed o API", f?.urlFeed, { type: "url", maxLength: 2000 })}
    {sel("frecuencia", "Frecuencia", ["SEMANAL", "DIARIA", "MENSUAL", "IRREGULAR"], f?.frecuencia)}
    {sel("confianza", "Confianza", ["MEDIA", "ALTA", "BAJA"], f?.confianza)}
    {txt("restricciones", "Restricciones (robots, términos…)", f?.restricciones, { maxLength: 1000 })}
    {txt("evidencia", "Evidencia de la revisión", f?.evidencia, { maxLength: 1000 })}
    {txt("fechaRevision", "Fecha de revisión", f?.fechaRevision, { type: "date" })}
    {caja("verificada", "Fuente verificada", f?.verificada)}
    {caja("activa", "Activa", f?.activa ?? true)}
    {caja("ingestaHabilitada", "Ingesta automática habilitada", f?.ingestaHabilitada)}
    {caja("publicacionAutomatica", "Permitir publicación automática (solo confianza alta y verificada)", f?.publicacionAutomatica)}
  </div>;
}

// Registro de fuentes de eventos: estado de la última ejecución, edición y ejecución manual.
export default async function Fuentes() {
  const [fuentes, municipios] = await Promise.all([peticionAdmin<FuenteEventoAdmin[]>("GET", "/fuentes"), peticionAdmin<MunicipioAdmin[]>("GET", "/municipios")]);
  return <>
    <h1>Fuentes de eventos</h1>
    <Subnavegacion activa="/admin/ingesta/fuentes"/>
    <p>{fuentes.length} fuentes registradas · {fuentes.filter(f => f.ingestaHabilitada).length} con ingesta habilitada. Ninguna fuente se consulta hasta que habilitas su ingesta.</p>
    {fuentes.length === 0 ? <p className="admin-vacio">No hay fuentes registradas.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th>Fuente</th><th>Estrategia</th><th>Estado</th><th>Última ejecución</th></tr></thead>
        <tbody>{fuentes.map(f => <tr key={f.id}>
          <td><a href={`#fuente-${f.id}`}>{f.nombre}</a><br/><small>{f.municipio ?? "Comarcal"} · {f.confianza.toLowerCase()}</small></td>
          <td>{f.estrategia}</td>
          <td>{!f.activa && <span className="admin-etiqueta admin-etiqueta-neutra">inactiva</span>}
            {f.ingestaHabilitada ? <span className="admin-etiqueta admin-etiqueta-ok">ingesta</span> : <span className="admin-etiqueta admin-etiqueta-neutra">manual</span>}
            {f.publicacionAutomatica && <span className="admin-etiqueta admin-etiqueta-alerta">publica sola</span>}
            {f.erroresConsecutivos > 0 && <span className="admin-etiqueta admin-etiqueta-alerta">{f.erroresConsecutivos} errores</span>}</td>
          <td>{f.ultimaEjecucion ? `${fechaHora.format(new Date(f.ultimaEjecucion))} · ${f.ultimoResultado}` : "nunca"}</td>
        </tr>)}</tbody></table></div>}
    {fuentes.map(f => <details key={f.id} id={`fuente-${f.id}`} className="admin-tarjeta">
      <summary>{f.nombre}</summary>
      <p><a href={f.url} target="_blank" rel="noopener noreferrer nofollow">{f.url}</a></p>
      <FormularioAdmin accion={guardarFuente.bind(null, f.id)} boton="Guardar fuente"><CamposFuente f={f} municipios={municipios}/></FormularioAdmin>
      {f.ingestaHabilitada && f.estrategia !== "MANUAL" && <FormularioAdmin className="admin-acciones" accion={ejecutarFuente.bind(null, f.id)} boton="Ejecutar ahora"
        confirmar="Se descargará la fuente ahora y se registrarán sus candidatos. ¿Continuar?"/>}
    </details>)}
    <details className="admin-tarjeta"><summary>Añadir fuente</summary>
      <FormularioAdmin accion={guardarFuente.bind(null, null)} boton="Crear fuente"><CamposFuente municipios={municipios}/></FormularioAdmin></details>
  </>;
}
