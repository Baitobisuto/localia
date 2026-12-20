import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { CandidatoAdmin, CategoriaEventoAdmin, FuenteEventoAdmin, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { MarcarTodas } from "@/components/admin/MarcarTodas";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { aprobarCandidato, operarCandidatos, reclasificarCandidatos, revisarCandidato } from "./acciones";
import { CLASIFICACIONES, FALTAN, fechaHora, fechaLegible } from "./etiquetas";
import { Subnavegacion } from "./Subnavegacion";

export const metadata = { title: "Candidatos de eventos" };
const ESTADOS = [["PENDIENTE", "Pendientes"], ["APROBADO", "Aprobados"], ["RECHAZADO", "Rechazados"], ["DUPLICADO", "Duplicados"], ["CADUCADO", "Caducados"], ["TODOS", "Todos"]] as const;
const ORIGENES = [["", "Todos"], ["INGESTA", "Fuentes"], ["PUBLICO", "Propuestas del público"]] as const;
const FALTAS = [["FECHA", "Sin fecha"], ["LUGAR", "Sin lugar"], ["MUNICIPIO", "Sin municipio"]] as const;
const FECHA = /^\d{4}-\d{2}-\d{2}$/;
type Filtros = { estado?: string; origen?: string; q?: string; municipioId?: string; fuenteId?: string; desde?: string; hasta?: string;
  calidadMin?: string; calidadMax?: string; clasificacion?: string; falta?: string; pagina?: string };
type Opciones = { municipios: MunicipioAdmin[]; categorias: CategoriaEventoAdmin[]; otros?: number };

const valido = (opciones: readonly (readonly [string, string])[], v?: string) => (v && opciones.some(([o]) => o === v) ? v : undefined);
const calidad = (v?: string) => (/^\d{1,3}$/.test(v ?? "") && Number(v) <= 100 ? v : undefined);

// Indica si el candidato tiene una incoherencia geográfica: fuera del área o un municipio sugerido distinto sin asignar.
function incoherente(c: CandidatoAdmin): boolean {
  return c.sugerencias?.clasificacion === "FUERA_DE_AREA" || (c.municipioId == null && c.sugerencias?.municipioSugeridoId != null);
}

// Ficha compacta de un candidato: datos extraídos, avisos, cambio publicado por la fuente si ya estaba aprobado, sugerencias del clasificador (nunca aplicadas) y, en un
// desplegable, la evidencia de extracción y la revisión individual (aprobar a borrador, rechazar o marcar duplicado).
function Candidato({ c, o }: { c: CandidatoAdmin; o: Opciones }) {
  const s = c.sugerencias;
  const faltan = c.faltan ?? [];
  const pendiente = c.estado === "PENDIENTE";
  return <li className="admin-candidato">
    {pendiente ? <input type="checkbox" name="ids" value={c.id} form="candidatos-masivo" aria-label={`Marcar «${c.titulo}»`}/> : <span aria-hidden="true"/>}
    <div className="admin-candidato-cuerpo">
      <div className="admin-candidato-cabecera">
        <h2 className="admin-candidato-titulo">{c.titulo} <small>#{c.id}</small></h2>
        <span className={`admin-etiqueta ${c.calidad >= 80 ? "admin-etiqueta-ok" : c.calidad >= 50 ? "admin-etiqueta-aviso" : "admin-etiqueta-alerta"}`} title="Calidad de los datos extraídos (0–100)">calidad {c.calidad}</span>
        {!pendiente && <span className="admin-etiqueta admin-etiqueta-neutra">{c.estado.toLowerCase()}</span>}
        {c.estadoEvento !== "PROGRAMADO" && <span className="admin-etiqueta admin-etiqueta-alerta">{c.estadoEvento.toLowerCase()}</span>}
      </div>
      <p className="admin-sub">{c.origen === "PUBLICO" ? "Propuesta del público" : c.fuenteId ? <Link href={`/admin/ingesta/fuentes/${c.fuenteId}`}>{c.fuente}</Link> : c.fuente}
        {" · "}recibido {fechaHora.format(new Date(c.recibidoEn))}
        {c.urlOriginal && <> · <a href={c.urlOriginal} target="_blank" rel="noopener noreferrer nofollow">Original<span className="visually-hidden"> (se abre en otra pestaña)</span> ↗</a></>}</p>

      <dl className="admin-datos-linea">
        <div><dt>Fecha</dt><dd>{c.fechaInicio ? fechaLegible(c.fechaInicio) : <span className="admin-falta">sin fecha</span>}{c.horaInicio && ` · ${c.horaInicio.slice(0, 5)}`}
          {c.fechaFin && c.fechaFin !== c.fechaInicio && ` → ${fechaLegible(c.fechaFin)}`}</dd></div>
        <div><dt>Municipio</dt><dd>{c.municipio ?? <span className="admin-falta">sin asignar</span>}</dd></div>
        <div><dt>Lugar</dt><dd>{c.lugar ?? <span className="admin-falta">sin lugar</span>}</dd></div>
        <div><dt>Precio</dt><dd>{c.gratuito === true ? "gratuito" : c.precio ?? (c.gratuito === false ? "de pago" : "no consta")}</dd></div>
      </dl>

      {(faltan.length > 0 || incoherente(c)) && <p className="admin-avisos-candidato">
        {faltan.filter(f => f !== "HORA").map(f => <span key={f} className="admin-etiqueta admin-etiqueta-alerta">{FALTAN[f] ?? f}</span>)}
        {incoherente(c) && <span className="admin-etiqueta admin-etiqueta-alerta">Incoherencia geográfica</span>}</p>}

      {s && <div className="admin-sugerencias">
        <span className="admin-sugerencias-titulo">Sugerencias (no aplicadas)</span>
        <span className="admin-etiqueta admin-etiqueta-contorno" title={s.motivoClasificacion ?? undefined}>{s.clasificacionEtiqueta}</span>
        {s.categoriaSugerida && <span>Categoría: {s.categoriaSugerida}</span>}
        {s.municipioSugerido && <span>Municipio: {s.municipioSugerido}</span>}
        {s.fechaDetectada && <span>Fecha en el texto: {fechaLegible(s.fechaDetectada)} (compruébala)</span>}
        {s.motivoClasificacion && <small className="admin-recorte" title={s.motivoClasificacion}>{s.motivoClasificacion}</small>}
      </div>}

      <details className="admin-desplegable">
        <summary>{pendiente ? "Revisar: evidencia, aprobar o rechazar" : "Evidencia y revisión"}</summary>
        <dl className="admin-datos admin-datos-compactos">
          {c.avisos && <><dt>Avisos</dt><dd>{c.avisos}</dd></>}
          <dt>Enlace original</dt><dd>{c.urlOriginal ? <a href={c.urlOriginal} target="_blank" rel="noopener noreferrer nofollow">{c.urlOriginal}</a> : "—"}</dd>
          {c.evidencia?.urlFuente && <><dt>Página de la fuente</dt><dd><a href={c.evidencia.urlFuente} target="_blank" rel="noopener noreferrer nofollow">{c.evidencia.urlFuente}</a></dd></>}
          {c.evidencia?.estrategia && <><dt>Extracción</dt><dd>{c.evidencia.estrategia}{c.evidencia.ejecucionId != null && ` · ejecución #${c.evidencia.ejecucionId}`}</dd></>}
          {c.evidencia?.fechaPublicacionOrigen && <><dt>Publicado en el origen</dt><dd>{fechaHora.format(new Date(c.evidencia.fechaPublicacionOrigen))} (fecha del artículo, no del evento)</dd></>}
          {c.evidencia?.fragmento && <><dt>Fragmento que motivó la sugerencia</dt><dd>«{c.evidencia.fragmento}»</dd></>}
          {c.direccion && <><dt>Dirección</dt><dd>{c.direccion}</dd></>}
          {c.organizador && <><dt>Organiza</dt><dd>{c.organizador}</dd></>}
          {c.contactoEmail && <><dt>Contacto (privado)</dt><dd>{c.contactoNombre} · {c.contactoEmail}</dd></>}
          {c.revisadoPor && <><dt>Revisado</dt><dd>{c.revisadoPor}{c.revisadoEn && `, ${fechaHora.format(new Date(c.revisadoEn))}`}</dd></>}
          {c.motivoRevision && <><dt>Motivo</dt><dd>{c.motivoRevision}</dd></>}
          {c.cambioDetectado && <><dt>Cambio en la fuente</dt><dd role="note">{c.cambioDetectado}. Revisa el evento y confírmalo con «Cambiar estado».</dd></>}
          {c.eventoId && <><dt>Evento</dt><dd><Link href={`/admin/eventos/${c.eventoId}`}>Borrador #{c.eventoId}</Link></dd></>}
        </dl>
        {c.descripcion && <details><summary>Descripción (texto de origen)</summary><p className="admin-texto-largo">{c.descripcion}</p></details>}
        {pendiente && <div className="admin-revision">
          <FormularioAdmin accion={aprobarCandidato.bind(null, c.id)} boton="Crear borrador" botonClase="button-pequeno">
            <p className="admin-revision-titulo">Aprobar como borrador (no se publica)</p>
            <div className="admin-campo"><label htmlFor={`m${c.id}`}>Municipio{c.municipioId == null && s?.municipioSugeridoId != null
                && ` (sugerido: ${o.municipios.find(m => m.id === s.municipioSugeridoId)?.nombre ?? "ver sugerencias"}; elígelo tú)`}</label>
              {/* La sugerencia no se preselecciona: un municipio sin confirmar (p. ej. incoherencia geográfica) exige elegirlo a mano. */}
              <select id={`m${c.id}`} name="municipioId" required defaultValue={c.municipioId ?? ""}>
                <option value="" disabled>Elige</option>{o.municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
            <div className="admin-campo"><label htmlFor={`c${c.id}`}>Categoría{s?.categoriaSugeridaId != null && " (sugerida: confírmala)"}</label>
              <select id={`c${c.id}`} name="categoriaId" required defaultValue={s?.categoriaSugeridaId ?? o.otros ?? ""}>
                {o.categorias.map(k => <option key={k.id} value={k.id}>{k.nombre}</option>)}</select></div>
            <div className="admin-campo"><label htmlFor={`f${c.id}`}>Fecha de inicio</label>
              <input id={`f${c.id}`} name="fechaInicio" type="date" defaultValue={c.fechaInicio ?? ""} required={!c.fechaInicio} aria-describedby={`fa${c.id}`}/>
              <small id={`fa${c.id}`}>{c.fechaInicio ? (c.evidencia?.estrategia?.includes("+TEXTO") ? "Leída del texto de la fuente: compruébala." : "Extraída de la fuente.") : `Sin fecha estructurada: compruébala en el original${s?.fechaDetectada ? ` (el texto menciona ${fechaLegible(s.fechaDetectada)})` : ""}.`}</small></div>
          </FormularioAdmin>
          <FormularioAdmin accion={revisarCandidato.bind(null, c.id)} boton="Guardar revisión" botonClase="button-pequeno">
            <p className="admin-revision-titulo">Descartar</p>
            <div className="admin-campo"><label htmlFor={`e${c.id}`}>Marcar como</label><select id={`e${c.id}`} name="estado" defaultValue="RECHAZADO">
              <option value="RECHAZADO">Rechazado</option><option value="DUPLICADO">Duplicado</option></select></div>
            <div className="admin-campo"><label htmlFor={`r${c.id}`}>Motivo</label><input id={`r${c.id}`} name="motivo" maxLength={300}/></div>
            <div className="admin-campo"><label htmlFor={`d${c.id}`}>Id del evento existente (si es duplicado)</label><input id={`d${c.id}`} name="eventoId" inputMode="numeric" pattern="\d{1,12}"/></div>
          </FormularioAdmin>
        </div>}
        {(c.estado === "RECHAZADO" || c.estado === "DUPLICADO") && <FormularioAdmin className="admin-acciones" accion={revisarCandidato.bind(null, c.id)} boton="Devolver a pendientes">
          <input type="hidden" name="estado" value="PENDIENTE"/></FormularioAdmin>}
      </details>
    </div>
  </li>;
}

// Bandeja de candidatos: filtros en la URL, revisión individual y operaciones masivas (rechazo con motivo y aprobación solo a
// borrador con confirmación). Nada se publica desde aquí: aprobar crea un borrador que se completa y publica en Agenda.
export default async function Candidatos({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const filtros = { estado: valido(ESTADOS, p.estado) ?? "PENDIENTE", origen: valido(ORIGENES, p.origen), q: (p.q ?? "").trim().slice(0, 100) || undefined,
    municipioId: /^\d{1,9}$/.test(p.municipioId ?? "") ? p.municipioId : undefined, fuenteId: /^\d{1,12}$/.test(p.fuenteId ?? "") ? p.fuenteId : undefined,
    desde: FECHA.test(p.desde ?? "") ? p.desde : undefined, hasta: FECHA.test(p.hasta ?? "") ? p.hasta : undefined,
    calidadMin: calidad(p.calidadMin), calidadMax: calidad(p.calidadMax), clasificacion: valido(CLASIFICACIONES, p.clasificacion), falta: valido(FALTAS, p.falta) };
  const q = new URLSearchParams({ ...Object.fromEntries(Object.entries(filtros).filter((e): e is [string, string] => Boolean(e[1]))),
    pagina: String(leerPagina(p.pagina)), tamano: "25" });
  const [datos, municipios, categorias, fuentes] = await Promise.all([peticionAdmin<Pagina<CandidatoAdmin>>("GET", `/candidatos?${q}`),
    peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaEventoAdmin[]>("GET", "/eventos/categorias"),
    peticionAdmin<FuenteEventoAdmin[]>("GET", "/fuentes")]);
  const o: Opciones = { municipios, categorias, otros: categorias.find(c => c.slug === "otros")?.id };
  const masFiltros = Boolean(filtros.origen || filtros.fuenteId || filtros.desde || filtros.hasta || filtros.calidadMin || filtros.calidadMax);
  const filtrado = masFiltros || Boolean(filtros.q || filtros.municipioId || filtros.clasificacion || filtros.falta || filtros.estado !== "PENDIENTE");
  const pendientes = datos.elementos.some(c => c.estado === "PENDIENTE");
  return <>
    <h1>Ingesta de eventos</h1>
    <Subnavegacion activa="/admin/ingesta"/>
    <p className="admin-nota">Los candidatos llegan de fuentes externas o del público: trátalos como datos no comprobados y abre siempre el original antes de aprobar.
      Las <strong>sugerencias</strong> del clasificador no se aplican solas (la aprobación masiva, que se confirma expresamente, usa la categoría sugerida). Aprobar solo crea un <strong>borrador</strong>; se publica desde Agenda.</p>

    <form className="admin-filtros" role="search" aria-label="Filtrar candidatos">
      <div className="admin-campo admin-campo-ancho"><label htmlFor="q">Buscar</label><input id="q" name="q" type="search" defaultValue={filtros.q} maxLength={100} placeholder="Título, lugar u organizador"/></div>
      <div className="admin-campo"><label htmlFor="estado">Estado</label><select id="estado" name="estado" defaultValue={filtros.estado}>{ESTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="clasificacion">Clasificación</label><select id="clasificacion" name="clasificacion" defaultValue={filtros.clasificacion ?? ""}>
        <option value="">Todas</option>{CLASIFICACIONES.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="falta">Información que falta</label><select id="falta" name="falta" defaultValue={filtros.falta ?? ""}>
        <option value="">Indiferente</option>{FALTAS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={filtros.municipioId ?? ""}>
        <option value="">Todos</option><option value="0">Sin municipio asignado</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
      <details className="admin-mas-filtros" open={masFiltros}><summary>Más filtros</summary><div className="admin-filtros">
        <div className="admin-campo"><label htmlFor="fuenteId">Fuente</label><select id="fuenteId" name="fuenteId" defaultValue={filtros.fuenteId ?? ""}>
          <option value="">Todas</option>{fuentes.map(f => <option key={f.id} value={f.id}>{f.nombre}</option>)}</select></div>
        <div className="admin-campo"><label htmlFor="origen">Origen</label><select id="origen" name="origen" defaultValue={filtros.origen ?? ""}>{ORIGENES.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
        <div className="admin-campo"><label htmlFor="desde">Fecha del evento desde</label><input id="desde" name="desde" type="date" defaultValue={filtros.desde}/></div>
        <div className="admin-campo"><label htmlFor="hasta">hasta</label><input id="hasta" name="hasta" type="date" defaultValue={filtros.hasta}/></div>
        <div className="admin-campo"><label htmlFor="calidadMin">Calidad mínima</label><input id="calidadMin" name="calidadMin" type="number" min={0} max={100} defaultValue={filtros.calidadMin}/></div>
        <div className="admin-campo"><label htmlFor="calidadMax">Calidad máxima</label><input id="calidadMax" name="calidadMax" type="number" min={0} max={100} defaultValue={filtros.calidadMax}/></div>
      </div></details>
      <div className="admin-acciones"><button className="button button-pequeno">Filtrar</button>
        {filtrado && <Link className="button button-outline button-pequeno" href="/admin/ingesta">Quitar filtros</Link>}</div>
    </form>

    <p className="admin-recuento">{datos.total} candidatos{filtrado ? " con estos filtros" : " pendientes"}.</p>

    {pendientes && <FormularioAdmin id="candidatos-masivo" accion={operarCandidatos} className="admin-form admin-barra-masiva" botonClase="button-pequeno" boton="Aplicar a los marcados"
      confirmar="¿«{accion}» para {seleccionados} candidatos? Nada se publica: la aprobación solo crea borradores y los que no cumplan la validación se quedan pendientes con su motivo.">
      <div className="admin-campo"><label htmlFor="accion-candidatos">Operación con los marcados</label><select id="accion-candidatos" name="accion" defaultValue="RECHAZAR">
        <option value="RECHAZAR">Rechazar con motivo</option><option value="APROBAR_BORRADOR">Aprobar como borrador (máx. 25)</option></select></div>
      <div className="admin-campo admin-campo-ancho"><label htmlFor="motivo-masivo">Motivo del rechazo</label><input id="motivo-masivo" name="motivo" maxLength={300} placeholder="p. ej. Aviso administrativo, no es un evento"/></div>
      <div className="admin-campo"><label htmlFor="categoria-masiva">Categoría si no hay sugerida</label><select id="categoria-masiva" name="categoriaId" defaultValue="">
        <option value="">Ninguna (fallarán)</option>{categorias.map(k => <option key={k.id} value={k.id}>{k.nombre}</option>)}</select></div>
      <label className="admin-check"><input type="checkbox" name="confirmacion"/> Confirmo la aprobación: solo se crean borradores, nada se publica</label>
    </FormularioAdmin>}

    {datos.elementos.length === 0 ? <p className="admin-vacio">{filtrado ? "No hay candidatos con estos filtros." : "No hay candidatos pendientes de revisar."}</p> : <>
      {pendientes && <p className="admin-marcar-todas"><label className="admin-check"><MarcarTodas formulario="candidatos-masivo" etiqueta="Marcar todos los pendientes de esta página"/> Marcar todos los pendientes de esta página</label></p>}
      <ol className="admin-candidatos">{datos.elementos.map(c => <Candidato key={c.id} c={c} o={o}/>)}</ol>
    </>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/ingesta" parametros={filtros}/>

    <details className="admin-bloque admin-herramientas"><summary>Reprocesar los pendientes</summary>
      <p className="admin-nota">Vuelve a leer las fechas, horas y lugar escritos en el texto de hasta 500 candidatos de ingesta pendientes, los reclasifica y marca como
        duplicados los equivalentes (se conserva el más completo). No descarga nada ni toca candidatos revisados o eventos; si detecta una incoherencia geográfica, retira el municipio asignado.</p>
      <FormularioAdmin className="admin-acciones" accion={reclasificarCandidatos} boton="Reprocesar pendientes"
        confirmar="Se reprocesarán los candidatos pendientes y los equivalentes quedarán como duplicados. ¿Continuar?"/>
    </details>
  </>;
}
