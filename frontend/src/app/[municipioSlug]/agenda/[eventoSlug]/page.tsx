import Link from "next/link";
import { MedirVista } from "@/components/Medicion";
import { notFound } from "next/navigation";
import { ErrorApi, obtenerEvento, obtenerEventos } from "@/lib/api";
import { avisoEstado, crearSchemaEvento, enlaceGoogleCalendar, enlaceWhatsApp, imagenEvento, rutaEvento, textoCompartir, textoFechaEvento, textoPrecio } from "@/lib/agenda";
import type { EventoDetalle, EventoResumen } from "@/lib/types";
import { CompartirEvento } from "@/components/CompartirEvento";
import { MediaEvento, TarjetaEvento } from "@/components/TarjetaEvento";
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

// Ficha de evento: imagen o ilustración, fecha, lugar, precio, estado, fuente, acciones para guardar o compartir, planes
// relacionados y enlaces a su pueblo. La imagen solo se muestra si está alojada en ProxiMolar (con derechos de uso).
export default async function FichaEvento({ params }: Props) {
  const { municipioSlug, eventoSlug } = await params;
  const e = await cargarEvento(municipioSlug, eventoSlug);
  // La guía municipal solo se enlaza si existe; un fallo del catálogo no impide mostrar el evento.
  const [conGuia, otros] = await Promise.all([tieneGuiaMunicipal(e.municipio.slug).catch(() => false), relacionados(e)]);
  const aviso = avisoEstado(e);
  const schema = crearSchemaEvento(e);
  const informacion = urlPublica(e.urlInformacion), entradas = urlPublica(e.urlEntradas), fuente = urlPublica(e.fuenteUrl);
  const ruta = rutaEvento(e);
  const imagen = imagenEvento(e.imagenUrl);
  return <div className="container section detalle-evento" data-medir-evento={e.id}>
    <MedirVista tipo="VISTA_EVENTO" eventoId={e.id}/>
    {schema && <JsonLd datos={schema}/>}
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, ...(conGuia ? [{ nombre: e.municipio.nombre, ruta: `/${e.municipio.slug}` }] : []),
      { nombre: conGuia ? "Planes y eventos" : `Planes en ${e.municipio.nombre}`, ruta: `/${e.municipio.slug}/agenda` }, { nombre: e.titulo, ruta }]}/>
    <span className="eyebrow">{e.categoria.nombre}</span>
    <h1>{e.titulo}</h1>
    <div className="evento-portada"><MediaEvento evento={e} grande/></div>
    {e.terminado && <p className="aviso-evento" role="note">Este plan ya se celebró. <Link href={`/${e.municipio.slug}/agenda`}>Ver próximos planes en {e.municipio.nombre}</Link></p>}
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
    </div>}
    {!e.terminado && <CompartirEvento url={new URL(ruta, sitio).href} titulo={e.titulo} texto={textoCompartir(e)} whatsapp={enlaceWhatsApp(e)} eventoId={e.id}/>}
    {e.descripcion && <section aria-labelledby="t-descripcion"><h2 id="t-descripcion">Descripción</h2><p className="evento-descripcion">{e.descripcion}</p></section>}
    {imagen && e.imagenCredito && <p className="fuente-evento">Imagen: {e.imagenCredito}</p>}
    <p className="fuente-evento">Fuente: {fuente ? <a href={fuente} target="_blank" rel="noopener noreferrer">{e.fuenteNombre ?? new URL(fuente).hostname}</a> : e.fuenteNombre ?? "no indicada"}
      {e.fechaConsulta && `, consultada el ${formatearFecha(e.fechaConsulta)}`}. Confirma la información con la organización.</p>
    {otros.length > 0 && <section className="seccion" aria-labelledby="t-relacionados"><h2 id="t-relacionados">Más planes</h2>
      <div className="agenda-lista">{otros.map(o => <TarjetaEvento key={o.id} evento={o}/>)}</div></section>}
    <nav aria-label={`Más sobre ${e.municipio.nombre}`}>
      <p><Link className="text-link" href={`/${e.municipio.slug}/agenda`}>Qué hacer en {e.municipio.nombre}</Link></p>
      {conGuia && <p><Link className="text-link" href={`/${e.municipio.slug}`}>Comercios y servicios en {e.municipio.nombre}</Link></p>}
      <p><Link className="text-link" href="/agenda">Planes y eventos en el norte de Madrid</Link></p>
    </nav>
  </div>;
}
