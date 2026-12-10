import { peticionAdmin } from "@/lib/api-admin";
import type { CandidatoAdmin, CategoriaEventoAdmin, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { aprobarCandidato, revisarCandidato } from "./acciones";
import { Subnavegacion } from "./Subnavegacion";

export const metadata = { title: "Candidatos de eventos" };
const ESTADOS = [["PENDIENTE", "Pendientes"], ["APROBADO", "Aprobados"], ["RECHAZADO", "Rechazados"], ["DUPLICADO", "Duplicados"], ["CADUCADO", "Caducados"]] as const;
const ORIGENES = [["", "Todos"], ["INGESTA", "Fuentes"], ["PUBLICO", "Propuestas del público"]] as const;
const fechaHora = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });
type Filtros = { estado?: string; origen?: string; pagina?: string };

// Bandeja de candidatos: nada se publica desde aquí; aprobar crea un borrador que se completa y publica en Agenda.
export default async function Candidatos({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const estado = ESTADOS.some(([v]) => v === p.estado) ? p.estado! : "PENDIENTE";
  const origen = ORIGENES.some(([v]) => v === p.origen) ? p.origen! : "";
  const q = new URLSearchParams({ estado, origen, pagina: String(leerPagina(p.pagina)), tamano: "20" });
  const [datos, municipios, categorias] = await Promise.all([peticionAdmin<Pagina<CandidatoAdmin>>("GET", `/candidatos?${q}`),
    peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaEventoAdmin[]>("GET", "/eventos/categorias")]);
  const otros = categorias.find(c => c.slug === "otros")?.id;
  return <>
    <h1>Ingesta de eventos</h1>
    <Subnavegacion activa="/admin/ingesta"/>
    <p>Los datos llegan de fuentes externas o del público: trátalos como no comprobados. Abre siempre el enlace original antes de aprobar.</p>
    <form className="admin-filtros">
      <div className="admin-campo"><label htmlFor="estado">Estado</label><select id="estado" name="estado" defaultValue={estado}>{ESTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="origen">Origen</label><select id="origen" name="origen" defaultValue={origen}>{ORIGENES.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <button className="button">Filtrar</button>
    </form>
    <p>{datos.total} candidatos.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">No hay candidatos con estos filtros.</p> : datos.elementos.map(c => <article key={c.id} className="admin-tarjeta">
      <h2>{c.titulo}</h2>
      <p><span className="admin-etiqueta admin-etiqueta-neutra">{c.origen === "PUBLICO" ? "propuesta del público" : c.fuente}</span>
        <span className={`admin-etiqueta ${c.calidad >= 80 ? "admin-etiqueta-ok" : "admin-etiqueta-alerta"}`}>calidad {c.calidad}</span>
        {c.estadoEvento !== "PROGRAMADO" && <span className="admin-etiqueta admin-etiqueta-alerta">{c.estadoEvento.toLowerCase()}</span>}</p>
      <dl className="admin-datos">
        <dt>Fecha</dt><dd>{c.fechaInicio ?? "sin fecha"}{c.horaInicio && ` · ${c.horaInicio.slice(0, 5)}`}{c.fechaFin && ` → ${c.fechaFin}`}{c.horaFin && ` · ${c.horaFin.slice(0, 5)}`}</dd>
        <dt>Municipio</dt><dd>{c.municipio ?? "sin municipio"}</dd>
        <dt>Lugar</dt><dd>{c.lugar ?? "—"}{c.direccion && ` (${c.direccion})`}</dd>
        <dt>Precio</dt><dd>{c.gratuito === true ? "gratuito" : c.precio ?? (c.gratuito === false ? "de pago" : "no consta")}</dd>
        {c.organizador && <><dt>Organiza</dt><dd>{c.organizador}</dd></>}
        <dt>Enlace original</dt><dd>{c.urlOriginal ? <a href={c.urlOriginal} target="_blank" rel="noopener noreferrer nofollow">{c.urlOriginal}</a> : "—"}</dd>
        {c.contactoEmail && <><dt>Contacto (privado)</dt><dd>{c.contactoNombre} · {c.contactoEmail}</dd></>}
        {c.avisos && <><dt>Avisos</dt><dd>{c.avisos}</dd></>}
        <dt>Recibido</dt><dd>{fechaHora.format(new Date(c.recibidoEn))}{c.revisadoPor && ` · revisado por ${c.revisadoPor}`}</dd>
        {c.motivoRevision && <><dt>Motivo</dt><dd>{c.motivoRevision}</dd></>}
        {c.eventoId && <><dt>Evento</dt><dd><a href={`/admin/eventos/${c.eventoId}`}>#{c.eventoId}</a></dd></>}
      </dl>
      {c.descripcion && <details><summary>Descripción (texto de origen)</summary><p className="admin-texto-largo">{c.descripcion}</p></details>}
      {c.estado === "PENDIENTE" && <div className="admin-rejilla">
        <FormularioAdmin accion={aprobarCandidato.bind(null, c.id)} boton="Crear borrador de evento">
          <div className="admin-campo"><label htmlFor={`m${c.id}`}>Municipio</label><select id={`m${c.id}`} name="municipioId" required defaultValue={c.municipioId ?? ""}>
            <option value="" disabled>Elige</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
          <div className="admin-campo"><label htmlFor={`c${c.id}`}>Categoría</label><select id={`c${c.id}`} name="categoriaId" required defaultValue={otros ?? ""}>
            {categorias.map(k => <option key={k.id} value={k.id}>{k.nombre}</option>)}</select></div>
        </FormularioAdmin>
        <FormularioAdmin accion={revisarCandidato.bind(null, c.id)} boton="Guardar revisión">
          <div className="admin-campo"><label htmlFor={`e${c.id}`}>Marcar como</label><select id={`e${c.id}`} name="estado" defaultValue="RECHAZADO">
            <option value="RECHAZADO">Rechazado</option><option value="DUPLICADO">Duplicado</option></select></div>
          <div className="admin-campo"><label htmlFor={`d${c.id}`}>Id del evento existente (si es duplicado)</label><input id={`d${c.id}`} name="eventoId" inputMode="numeric" pattern="\d{1,12}"/></div>
          <div className="admin-campo"><label htmlFor={`r${c.id}`}>Motivo</label><input id={`r${c.id}`} name="motivo" maxLength={300}/></div>
        </FormularioAdmin>
      </div>}
      {(c.estado === "RECHAZADO" || c.estado === "DUPLICADO") && <FormularioAdmin className="admin-acciones" accion={revisarCandidato.bind(null, c.id)} boton="Devolver a pendientes">
        <input type="hidden" name="estado" value="PENDIENTE"/></FormularioAdmin>}
    </article>)}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/ingesta" parametros={{ estado, origen: origen || undefined }}/>
  </>;
}
