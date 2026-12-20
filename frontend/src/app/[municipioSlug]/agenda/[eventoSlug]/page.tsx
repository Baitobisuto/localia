import Link from "next/link";
import { MedirVista } from "@/components/Medicion";
import { notFound } from "next/navigation";
import { ErrorApi, obtenerCarrera, obtenerEvento, obtenerEventos, obtenerMunicipios } from "@/lib/api";
import { schemaCarrera } from "@/lib/carreras";
import { BloqueCarrera } from "@/components/carreras/BloqueCarrera";
import { avisoEstado, diaYMes, crearSchemaEvento, enlaceGoogleCalendar, enlaceWhatsApp, imagenEvento, rutaEvento, textoCompartir, textoFechaEvento, textoPrecio, visualCategoria } from "@/lib/agenda";
import type { EventoDetalle, EventoResumen } from "@/lib/types";
import { CompartirEvento } from "@/components/CompartirEvento";
import { fotoTematicaEvento } from "@/lib/fotos";
import { fotoCarrera } from "@/lib/fotos-carreras";
import { FotoCarrera } from "@/components/carreras/FotoCarrera";
import { EtiquetaFecha, MediaEvento, TarjetaEvento } from "@/components/TarjetaEvento";
import { formatearFecha, urlPublica } from "@/lib/enlaces";
import { crearMetadata, sitio } from "@/lib/seo";
import { tieneGuiaMunicipal } from "@/lib/seo-local";
import { Icono } from "@/components/Icono";
import { JsonLd } from "@/components/JsonLd";
import { MigasPan } from "@/components/MigasPan";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ municipioSlug: string; eventoSlug: string }> };
const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const TREINTA_DIAS = 30 * 86400000;

// Carga el evento publicado; slugs inválidos o ausentes son 404 sin disfrazar fallos de conexión.
async function cargarEvento(municipio: string, slug: string) {
  if (!SLUG.test(municipio) || !SLUG.test(slug) || slug.length > 180 || municipio.length > 120) notFound();
  try { return await obtenerEvento(municipio, slug); }
  catch (error) { if (error instanceof ErrorApi && error.estado === 404) notFound(); throw error; }
}

// Un evento terminado sigue accesible (200) con aviso; deja de indexarse 30 días después de terminar. El estado
// (cancelado, aplazado) se antepone al título para que el resultado no lo presente como vigente.
export async function generateMetadata({ params }: Props) {
  const { municipioSlug, eventoSlug } = await params;
  const e = await cargarEvento(municipioSlug, eventoSlug);
  const indexable = !e.terminado || Date.now() - new Date(e.finEfectivo).getTime() < TREINTA_DIAS;
  const estado = e.estadoEvento === "CANCELADO" ? "Cancelado: " : e.estadoEvento === "APLAZADO" ? "Aplazado: " : "";
  const descripcion = `${textoFechaEvento(e)} en ${[e.lugar, e.municipio.nombre].filter(Boolean).join(", ")}. ${e.resumen ?? ""}`.trim().slice(0, 170);
  const imagen = imagenEvento(e.imagenUrl);
  // Tarjeta social: la imagen propia si la hay o, si no, la generada para el plan (título, fecha y lugar).
  return crearMetadata(`${estado}${e.titulo} · ${e.municipio.nombre}`, descripcion, rutaEvento(e), indexable,
    new URL(imagen ?? `${rutaEvento(e)}/tarjeta.png`, sitio).href);
}

// Hasta tres planes próximos relacionados: primero del mismo pueblo y después de la misma categoría en la zona.
async function relacionados(e: EventoDetalle): Promise<EventoResumen[]> {
  const [mismoPueblo, mismaCategoria] = await Promise.all([obtenerEventos("proximos", e.municipio.slug, "", false, 6).catch(() => null),
    obtenerEventos("proximos", "", e.categoria.slug, false, 6).catch(() => null)]);
  const vistos = new Set([e.id]);
  return [...(mismoPueblo?.elementos ?? []), ...(mismaCategoria?.elementos ?? [])].filter(o => !vistos.has(o.id) && vistos.add(o.id)).slice(0, 3);
}

// Ficha de evento con estructura editorial: cabecera con imagen o escena ilustrada, fecha, título y datos clave; acciones
// (información, compartir, guardar) a la vista; después la descripción, la fuente y planes relacionados. La imagen solo
// se muestra si está alojada en ProxiMolar (con derechos de uso); una carrera sin imagen propia lleva la foto ilustrativa de
// su disciplina (16:9) y un indicador de fecha compacto. En un municipio solo de carreras, migas y enlaces van a
// /carreras (no tiene agenda ni guía) y no hay «Más planes» de la agenda del norte de Madrid.
export default async function FichaEvento({ params }: Props) {
  const { municipioSlug, eventoSlug } = await params;
  const e = await cargarEvento(municipioSlug, eventoSlug);
  // La guía municipal solo se enlaza si existe; un fallo del catálogo no impide mostrar el evento.
  // La capa de carrera es opcional: si la API falla, la ficha se muestra como cualquier otro plan.
  // Un municipio solo de carreras (fuera de /api/municipios) no tiene agenda: sus enlaces llevan a /carreras.
  const [conGuia, conAgenda, carrera] = await Promise.all([tieneGuiaMunicipal(e.municipio.slug).catch(() => false),
    obtenerMunicipios().then(ms => ms.some(m => m.slug === e.municipio.slug)).catch(() => true),
    obtenerCarrera(e.municipio.slug, e.slug).catch(() => undefined)]);
  const otros = conAgenda ? await relacionados(e) : [];
  const provincia = carrera?.provincia ?? null;
  const rutaCarrerasMunicipio = provincia ? `/carreras/${provincia.slug}/${e.municipio.slug}` : "/carreras";
  const migas = conAgenda
    ? [{ nombre: "Inicio", ruta: "/" }, ...(conGuia ? [{ nombre: e.municipio.nombre, ruta: `/${e.municipio.slug}` }] : []),
      { nombre: conGuia ? "Planes y eventos" : `Planes en ${e.municipio.nombre}`, ruta: `/${e.municipio.slug}/agenda` }]
    : [{ nombre: "Inicio", ruta: "/" }, { nombre: "Carreras", ruta: "/carreras" },
      ...(provincia ? [{ nombre: provincia.nombre, ruta: `/carreras/${provincia.slug}` }, { nombre: e.municipio.nombre, ruta: rutaCarrerasMunicipio }] : [])];
  const aviso = avisoEstado(e);
  const base = crearSchemaEvento(e);
  const schema = base && carrera ? schemaCarrera(carrera, base as Record<string, unknown>) : base;
  const informacion = urlPublica(e.urlInformacion), entradas = urlPublica(e.urlEntradas), fuente = urlPublica(e.fuenteUrl);
  const ruta = rutaEvento(e);
  const imagen = imagenEvento(e.imagenUrl);
  const foto = imagen ? undefined : carrera ? fotoCarrera(carrera) : fotoTematicaEvento(e);
  const dia = diaYMes(e.fechaInicio);
  const visual = visualCategoria(e.categoria.slug);
  const vigente = !e.terminado && e.estadoEvento !== "CANCELADO";
  const mapa = e.lugar ? `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent([e.lugar, e.direccion, e.municipio.nombre, provincia?.nombre ?? "Madrid"].filter(Boolean).join(", "))}` : undefined;
  return <article className={`ficha-evento${carrera ? " ficha-carrera" : ""}`} data-medir-evento={e.id}>
    <MedirVista tipo="VISTA_EVENTO" eventoId={e.id}/>
    {schema && <JsonLd datos={schema}/>}
    <header className="fe-hero"><div className="container">
      <MigasPan elementos={[...migas, { nombre: e.titulo, ruta }]}/>
      <div className="fe-hero-grid">
        <div className="fe-media">{carrera && !imagen
          ? <><FotoCarrera carrera={carrera} descriptiva prioridad tamanos="(max-width: 900px) 100vw, 640px"/>
            <span className="cr-fecha" aria-hidden="true"><small>{dia.semana}</small><strong>{dia.dia}</strong><small>{dia.mes}</small></span></>
          : <><MediaEvento evento={e} grande/><EtiquetaFecha evento={e}/></>}
          {e.gratuito === true && <span className="te-gratis">Gratis</span>}</div>
        <div className="fe-intro">
          <Link className="fe-categoria" href={conAgenda ? `/agenda/categoria/${e.categoria.slug}` : "/carreras"}><Icono nombre={visual.icono} size={15}/>{e.categoria.nombre}</Link>
          <h1>{e.titulo}</h1>
          {e.terminado && <p className="aviso-evento" role="note">Este plan ya se celebró. {conAgenda
            ? <Link href={`/${e.municipio.slug}/agenda`}>Ver próximos planes en {e.municipio.nombre}</Link>
            : <Link href={rutaCarrerasMunicipio}>Ver próximas carreras</Link>}</p>}
          {aviso && !e.terminado && <p className={`aviso-evento${e.estadoEvento === "CANCELADO" ? " aviso-evento-cancelado" : ""}`} role="note">
            <strong>{aviso}.</strong>{e.notaEstado && ` ${e.notaEstado}`}</p>}
          {e.resumen && <p className="fe-resumen">{e.resumen}</p>}
          <dl className="fe-claves">
            <div><dt><Icono nombre="calendar" size={20}/><span className="sr-only">Cuándo</span></dt><dd>{textoFechaEvento(e)}</dd></div>
            <div><dt><Icono nombre="pin" size={20}/><span className="sr-only">Dónde</span></dt><dd>{e.lugar ?? e.municipio.nombre}
              {(e.direccion || e.lugar) && <span>{[e.direccion, e.municipio.nombre].filter(Boolean).join(", ")}</span>}</dd></div>
            <div><dt><Icono nombre="ticket" size={20}/><span className="sr-only">Precio</span></dt><dd>{textoPrecio(e)}</dd></div>
          </dl>
          {vigente && (entradas || informacion) && <div className="fe-acciones">
            {entradas && <a className="button" data-medir="CLIC_INSCRIPCION" href={entradas} target="_blank" rel="noopener noreferrer">Entradas e inscripción<Icono nombre="external" size={16}/></a>}
            {informacion && <a className={entradas ? "button button-outline" : "button"} data-medir="CLIC_INSCRIPCION" href={informacion} target="_blank" rel="noopener noreferrer">Más información<Icono nombre="external" size={16}/></a>}
          </div>}
          {!e.terminado && <CompartirEvento url={new URL(ruta, sitio).href} titulo={e.titulo} texto={textoCompartir(e)} whatsapp={enlaceWhatsApp(e)} eventoId={e.id}/>}
        </div>
      </div>
    </div></header>
    <div className="container fe-cuerpo">
      <div className="fe-principal">
        {carrera && <BloqueCarrera carrera={carrera}/>}
        {e.descripcion && <section aria-labelledby="t-descripcion"><h2 id="t-descripcion">Sobre este plan</h2><p className="evento-descripcion">{e.descripcion}</p></section>}
        {(e.organizador || e.accesibilidad) && <dl className="fe-mas-datos">
          {e.organizador && <div><dt>Organiza</dt><dd>{e.organizador}</dd></div>}
          {e.accesibilidad && <div><dt>Accesibilidad</dt><dd>{e.accesibilidad}</dd></div>}
        </dl>}
        <p className="fuente-evento"><Icono nombre="info" size={16}/><span>Fuente: {fuente ? <a href={fuente} target="_blank" rel="noopener noreferrer">{e.fuenteNombre ?? new URL(fuente).hostname}</a> : e.fuenteNombre ?? "no indicada"}
          {e.fechaConsulta && `, consultada el ${formatearFecha(e.fechaConsulta)}`}. Confirma la información con la organización.
          {imagen && e.imagenCredito && ` Imagen: ${e.imagenCredito}.`}</span></p>
        {!imagen && foto && <p className="fuente-evento credito-foto"><Icono nombre="camera" size={16}/><span>Foto ilustrativa, no corresponde a {carrera ? "esta carrera" : "este plan"}:{" "}
          <a href={foto.fuente} target="_blank" rel="noopener noreferrer">{foto.tituloOriginal}</a>, de {foto.autor ?? "autor desconocido"}
          {foto.licenciaUrl ? <>, <a href={foto.licenciaUrl} target="_blank" rel="noopener noreferrer license">{foto.licencia}</a></> : `, ${foto.licencia}`}, vía Wikimedia Commons.
          {" "}<Link href="/creditos-fotos">Créditos de las fotos</Link></span></p>}
      </div>
      <aside className="fe-lateral" aria-label="Guardar y llegar">
        {vigente && <div className="fe-panel"><h2>Guárdalo</h2>
          <a className="fe-enlace" href={`${ruta}/calendario.ics`} download><Icono nombre="download" size={18}/>Añadir al calendario (.ics)</a>
          <a className="fe-enlace" href={enlaceGoogleCalendar(e)} target="_blank" rel="noopener noreferrer"><Icono nombre="calendar" size={18}/>Google Calendar</a></div>}
        {mapa && <div className="fe-panel"><h2>Cómo llegar</h2><p>{[e.lugar, e.direccion, e.municipio.nombre].filter(Boolean).join(", ")}</p>
          <a className="fe-enlace" href={mapa} target="_blank" rel="noopener noreferrer"><Icono nombre="compass" size={18}/>Ver en el mapa</a></div>}
        <nav className="fe-panel" aria-label={`Más sobre ${e.municipio.nombre}`}><h2>{e.municipio.nombre}</h2>
          {conAgenda ? <>
            <Link className="fe-enlace" href={`/${e.municipio.slug}/agenda`}><Icono nombre="calendar" size={18}/>Qué hacer en {e.municipio.nombre}</Link>
            {conGuia && <Link className="fe-enlace" href={`/${e.municipio.slug}`}><Icono nombre="store" size={18}/>Comercios y servicios</Link>}
            <Link className="fe-enlace" href="/agenda"><Icono nombre="compass" size={18}/>Planes en todo el norte de Madrid</Link>
          </> : <>
            {provincia && <Link className="fe-enlace" href={rutaCarrerasMunicipio}><Icono nombre="calendar" size={18}/>Carreras en {e.municipio.nombre}</Link>}
            {provincia && <Link className="fe-enlace" href={`/carreras/${provincia.slug}`}><Icono nombre="calendar" size={18}/>Carreras en {provincia.nombre}</Link>}
            <Link className="fe-enlace" href="/carreras"><Icono nombre="compass" size={18}/>Calendario de carreras de España</Link>
          </>}</nav>
      </aside>
    </div>
    {otros.length > 0 && <section className="container seccion" aria-labelledby="t-relacionados">
      <div className="seccion-cabecera"><div><span className="eyebrow">Sigue descubriendo</span><h2 id="t-relacionados">Más planes</h2></div>
        <Link className="text-link" href="/agenda">Toda la agenda <Icono nombre="arrow" size={18}/></Link></div>
      <div className="carrusel-movil">{otros.map(o => <TarjetaEvento key={o.id} evento={o}/>)}</div></section>}
  </article>;
}
