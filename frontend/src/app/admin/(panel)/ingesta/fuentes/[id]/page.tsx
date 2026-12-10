import Link from "next/link";
import { notFound } from "next/navigation";
import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import type { EjecucionAdmin, FichaFuente, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { ejecutarFuente, guardarFuente } from "../../acciones";
import { FRECUENCIAS, duracion, etiqueta, fechaHora, fechaLegible } from "../../etiquetas";
import { Subnavegacion } from "../../Subnavegacion";
import { TablaEjecuciones } from "../../TablaEjecuciones";
import { CamposFuente } from "../CamposFuente";
import { EstadoIngesta, Salud } from "../Distintivos";

export const metadata = { title: "Ficha de fuente" };
const TAMANO = 10;

// Ficha de una fuente: estrategia frente a estado de ingesta, salud, verificación y restricciones, estadísticas,
// ejecución manual con confirmación, edición e historial de ejecuciones paginado.
export default async function FichaFuentePagina({ params, searchParams }: { params: Promise<{ id: string }>; searchParams: Promise<{ pagina?: string }> }) {
  const { id: crudo } = await params;
  if (!/^\d{1,12}$/.test(crudo)) notFound();
  const id = Number(crudo);
  const pagina = leerPagina((await searchParams).pagina);
  let ficha: FichaFuente;
  try { ficha = await peticionAdmin<FichaFuente>("GET", `/fuentes/${id}?tamano=${TAMANO}`); }
  catch (error) { if (error instanceof ErrorAdmin && error.estado === 404) notFound(); throw error; }
  const [ejecuciones, municipios] = await Promise.all([
    pagina > 0 ? peticionAdmin<Pagina<EjecucionAdmin>>("GET", `/fuentes/${id}/ejecuciones?pagina=${pagina}&tamano=${TAMANO}`) : Promise.resolve(ficha.ejecuciones),
    peticionAdmin<MunicipioAdmin[]>("GET", "/municipios")]);
  const f = ficha.fuente;
  const e = f.estadisticas;
  const ejecutable = f.ingestaHabilitada && f.estrategia !== "MANUAL";
  return <>
    <p className="admin-migas"><Link href="/admin/ingesta/fuentes">← Fuentes</Link></p>
    <h1>{f.nombre}</h1>
    <Subnavegacion activa="/admin/ingesta/fuentes"/>
    <p className="admin-acciones-fila">
      <a href={f.url} target="_blank" rel="noopener noreferrer nofollow">Abrir la web de la fuente<span className="visually-hidden"> (se abre en otra pestaña)</span> ↗</a>
      <Link href={`/admin/ingesta?fuenteId=${f.id}&estado=TODOS`}>Ver sus candidatos</Link>
      <a href="#editar">Editar</a>{ejecutable && <a href="#ejecutar">Ejecutar</a>}
    </p>

    <section aria-labelledby="t-estado" className="admin-seccion">
      <h2 id="t-estado">Estado</h2>
      <dl className="admin-datos">
        <dt>Estrategia de extracción</dt><dd><span className="admin-etiqueta admin-etiqueta-contorno">{f.estrategiaEtiqueta}</span> · {etiqueta(FRECUENCIAS, f.frecuencia).toLowerCase()}
          {f.urlFeed && <> · <span className="admin-recorte" title={f.urlFeed}>{f.urlFeed}</span></>}</dd>
        <dt>Estado de ingesta</dt><dd><EstadoIngesta f={f}/>{f.bloqueoHabilitacion && !f.ingestaHabilitada && <small className="admin-sub">No se puede habilitar: {f.bloqueoHabilitacion}</small>}</dd>
        <dt>Salud</dt><dd><Salud f={f}/> <small className="admin-sub">{f.saludEtiqueta}</small></dd>
        <dt>Verificación</dt><dd>{f.verificada ? <span className="admin-etiqueta admin-etiqueta-ok">Verificada</span> : <span className="admin-etiqueta admin-etiqueta-neutra">Sin verificar</span>}
          {" "}Confianza {f.confianza.toLowerCase()}{f.fechaRevision && ` · revisada el ${fechaLegible(f.fechaRevision)}`}</dd>
        <dt>Restricciones</dt><dd>{f.riesgoSeguridad && <span className="admin-etiqueta admin-etiqueta-alerta">Riesgo de seguridad</span>} {f.restricciones ?? "No constan"}</dd>
        {f.evidencia && <><dt>Evidencia</dt><dd>{f.evidencia}</dd></>}
        <dt>Municipio</dt><dd>{f.municipio ?? "Comarcal o regional"} · {f.tipo.toLowerCase()} · {f.grupo.toLowerCase()}</dd>
      </dl>
    </section>

    <section aria-labelledby="t-cifras" className="admin-seccion">
      <h2 id="t-cifras">Estadísticas acumuladas</h2>
      <dl className="admin-cifras">
        <div><dt>Ejecuciones</dt><dd>{e.ejecuciones}</dd></div>
        <div><dt>Recibidos</dt><dd>{e.recibidos}</dd></div>
        <div><dt>Candidatos nuevos</dt><dd>{e.candidatosNuevos}</dd></div>
        <div><dt>Duplicados</dt><dd>{e.duplicados}</dd></div>
        <div><dt>Descartados</dt><dd>{e.descartados}</dd></div>
        <div><dt>Con error</dt><dd>{e.ejecucionesConError}</dd></div>
        <div><dt>Publicados automáticamente</dt><dd>{e.publicados}</dd></div>
        <div><dt>Última duración</dt><dd>{duracion(e.ultimaDuracionMs)}</dd></div>
      </dl>
      <p className="admin-nota">Candidatos de esta fuente: {e.candidatosPendientes} pendientes, {e.candidatosAprobados} aprobados como borrador y {e.candidatosRechazados} rechazados.
        {e.ejecucionesRecientesConsideradas > 0 && ` En las últimas ${e.ejecucionesRecientesConsideradas} ejecuciones, ${e.ejecucionesRecientesSinCandidatos} no aportaron candidatos nuevos.`}
        {f.ultimaEjecucion && ` Última ejecución: ${fechaHora.format(new Date(f.ultimaEjecucion))}.`}</p>
    </section>

    <section aria-labelledby="t-ejecutar" id="ejecutar" className="admin-seccion">
      <h2 id="t-ejecutar">Ejecutar ahora</h2>
      {ejecutable ? <FormularioAdmin className="admin-acciones" accion={ejecutarFuente.bind(null, f.id)} boton="Ejecutar ahora"
        confirmar={`Se descargará «${f.nombre}» ahora y se registrarán sus candidatos (no se publica nada). ¿Continuar?`}/>
        : <p className="admin-nota">Solo se pueden ejecutar las fuentes con la ingesta habilitada y una estrategia automática.</p>}
    </section>

    <section aria-labelledby="t-historial" className="admin-seccion">
      <h2 id="t-historial">Historial de ejecuciones</h2>
      {ejecuciones.elementos.length === 0 ? <p className="admin-vacio">Esta fuente todavía no se ha ejecutado.</p>
        : <TablaEjecuciones ejecuciones={ejecuciones.elementos} conFuente={false}/>}
      <Paginacion pagina={ejecuciones.pagina} totalPaginas={ejecuciones.totalPaginas} ruta={`/admin/ingesta/fuentes/${f.id}`} parametros={{}}/>
    </section>

    <section aria-labelledby="t-editar" id="editar" className="admin-seccion">
      <h2 id="t-editar">Editar la fuente</h2>
      <FormularioAdmin accion={guardarFuente.bind(null, f.id)} boton="Guardar fuente"><CamposFuente f={f} municipios={municipios}/></FormularioAdmin>
    </section>
  </>;
}
