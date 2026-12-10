import Link from "next/link";
import { MedirVista } from "@/components/Medicion";
import { notFound } from "next/navigation";
import { ErrorApi, obtenerEvento } from "@/lib/api";
import { avisoEstado, crearSchemaEvento, enlaceGoogleCalendar, enlaceWhatsApp, rutaEvento, textoFechaEvento, textoPrecio } from "@/lib/agenda";
import { formatearFecha, urlPublica } from "@/lib/enlaces";
import { crearMetadata } from "@/lib/seo";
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

// Un evento terminado sigue accesible (200) con aviso; deja de indexarse 30 días después de terminar.
export async function generateMetadata({ params }: Props) {
  const { municipioSlug, eventoSlug } = await params;
  const e = await cargarEvento(municipioSlug, eventoSlug);
  const indexable = !e.terminado || Date.now() - new Date(e.finEfectivo).getTime() < TREINTA_DIAS;
  const descripcion = `${textoFechaEvento(e)} en ${[e.lugar, e.municipio.nombre].filter(Boolean).join(", ")}. ${e.resumen ?? ""}`.trim().slice(0, 170);
  return crearMetadata(`${e.titulo} · ${e.municipio.nombre}`, descripcion, rutaEvento(e), indexable);
}

// Ficha de evento: fecha, lugar, precio, estado, fuente y acciones para guardar o compartir.
export default async function FichaEvento({ params }: Props) {
  const { municipioSlug, eventoSlug } = await params;
  const e = await cargarEvento(municipioSlug, eventoSlug);
  const aviso = avisoEstado(e);
  const schema = crearSchemaEvento(e);
  const informacion = urlPublica(e.urlInformacion), entradas = urlPublica(e.urlEntradas), fuente = urlPublica(e.fuenteUrl);
  const ruta = rutaEvento(e);
  return <div className="container section detalle-evento" data-medir-evento={e.id}>
    <MedirVista tipo="VISTA_EVENTO" eventoId={e.id}/>
    {schema && <JsonLd datos={schema}/>}
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: e.municipio.nombre, ruta: `/${e.municipio.slug}` },
      { nombre: "Agenda", ruta: `/${e.municipio.slug}/agenda` }, { nombre: e.titulo, ruta }]}/>
    <span className="eyebrow">{e.categoria.nombre}</span>
    <h1>{e.titulo}</h1>
    {e.terminado && <p className="aviso-evento" role="note">Este evento ya se celebró. <Link href={`/${e.municipio.slug}/agenda`}>Ver próximos eventos en {e.municipio.nombre}</Link></p>}
    {aviso && !e.terminado && <p className={`aviso-evento${e.estadoEvento === "CANCELADO" ? " aviso-evento-cancelado" : ""}`} role="note">
      <strong>{aviso}.</strong>{e.notaEstado && ` ${e.notaEstado}`}</p>}
    {e.resumen && <p className="lead">{e.resumen}</p>}
    <dl className="evento-datos">
      <div><dt><Icono nombre="calendar" size={18}/>Cuándo</dt><dd>{textoFechaEvento(e)}</dd></div>
      <div><dt><Icono nombre="pin" size={18}/>Dónde</dt><dd>{[e.lugar, e.direccion, e.municipio.nombre].filter(Boolean).join(", ")}</dd></div>
      <div><dt><Icono nombre="key" size={18}/>Precio</dt><dd>{textoPrecio(e)}</dd></div>
      {e.organizador && <div><dt><Icono nombre="briefcase" size={18}/>Organiza</dt><dd>{e.organizador}</dd></div>}
      {e.accesibilidad && <div><dt><Icono nombre="check" size={18}/>Accesibilidad</dt><dd>{e.accesibilidad}</dd></div>}
    </dl>
    {!e.terminado && e.estadoEvento !== "CANCELADO" && <div className="evento-acciones">
      {entradas && <a className="button" data-medir="CLIC_INSCRIPCION" href={entradas} target="_blank" rel="noopener noreferrer">Entradas e inscripción</a>}
      {informacion && <a className="button button-outline" data-medir="CLIC_INSCRIPCION" href={informacion} target="_blank" rel="noopener noreferrer">Más información</a>}
      <a className="button button-outline" href={`${ruta}/calendario.ics`} download>Añadir al calendario (.ics)</a>
      <a className="button button-outline" href={enlaceGoogleCalendar(e)} target="_blank" rel="noopener noreferrer">Google Calendar</a>
      <a className="button button-outline" data-medir="CLIC_COMPARTIR" href={enlaceWhatsApp(e)} target="_blank" rel="noopener noreferrer"><Icono nombre="chat" size={18}/>Compartir por WhatsApp</a>
    </div>}
    {e.descripcion && <section aria-labelledby="t-descripcion"><h2 id="t-descripcion">Descripción</h2><p className="evento-descripcion">{e.descripcion}</p></section>}
    {e.imagenUrl && urlPublica(e.imagenUrl) && <figure className="evento-imagen">
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src={urlPublica(e.imagenUrl)} alt="" loading="lazy"/>{e.imagenCredito && <figcaption>{e.imagenCredito}</figcaption>}</figure>}
    <p className="fuente-evento">Fuente: {fuente ? <a href={fuente} target="_blank" rel="noopener noreferrer">{e.fuenteNombre ?? new URL(fuente).hostname}</a> : e.fuenteNombre ?? "no indicada"}
      {e.fechaConsulta && `, consultada el ${formatearFecha(e.fechaConsulta)}`}. Confirma la información con la organización.</p>
  </div>;
}
