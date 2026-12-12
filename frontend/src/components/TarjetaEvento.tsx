import Image from "next/image";
import Link from "next/link";
import type { EventoResumen } from "@/lib/types";
import { avisoEstado, diaYMes, imagenEvento, rutaEvento, textoFechaEvento, textoPrecio, visualCategoria } from "@/lib/agenda";
import { Icono } from "./Icono";

// Imagen de la tarjeta: la propia del evento si está alojada en ProxiMolar o, si no, la ilustración de su categoría
// (un icono sobre color, que nunca se presenta como fotografía del evento).
// En la ficha (grande) la imagen lleva texto alternativo: puede ser un cartel con información; en las tarjetas es
// decorativa porque el título ya está al lado.
export function MediaEvento({ evento, grande = false }: { evento: Pick<EventoResumen, "imagenUrl" | "categoria" | "titulo">; grande?: boolean }) {
  const imagen = imagenEvento(evento.imagenUrl);
  const visual = visualCategoria(evento.categoria.slug);
  return imagen
    ? <Image className="evento-media-foto" src={imagen} alt={grande ? `Imagen de «${evento.titulo}»` : ""} width={grande ? 1200 : 640} height={grande ? 630 : 360} loading={grande ? "eager" : "lazy"}
        sizes={grande ? "(max-width: 900px) 100vw, 900px" : "(max-width: 700px) 100vw, 360px"}/>
    : <span className={`evento-ilustracion tono-evento-${visual.tono}`} aria-hidden="true"><Icono nombre={visual.icono} size={grande ? 72 : 44}/></span>;
}

// Tarjeta de evento: imagen o ilustración, fecha destacada, título, lugar, categoría y precio tal como constan en la
// fuente. Toda la tarjeta enlaza a la ficha (un único enlace accesible en el título).
export function TarjetaEvento({ evento, mostrarMunicipio = true, campana }: { evento: EventoResumen; mostrarMunicipio?: boolean; campana?: number }) {
  const aviso = avisoEstado(evento);
  const { dia, mes } = diaYMes(evento.fechaInicio);
  const lugar = [evento.lugar, mostrarMunicipio ? evento.municipio.nombre : null].filter(Boolean).join(" · ") || evento.municipio.nombre;
  return <article className={`tarjeta-evento${evento.estadoEvento === "CANCELADO" ? " tarjeta-evento-cancelada" : ""}`}>
    <div className="tarjeta-evento-media">
      <MediaEvento evento={evento}/>
      <span className="tarjeta-evento-dia" aria-hidden="true"><strong>{dia}</strong>{mes}</span>
      {evento.gratuito === true && <span className="tarjeta-evento-gratis">Gratis</span>}
    </div>
    <div className="tarjeta-evento-cuerpo">
      <p className="tarjeta-evento-fecha">{textoFechaEvento(evento, true)}</p>
      <h3><Link href={`${rutaEvento(evento)}${campana ? `?c=${campana}` : ""}`}>{evento.titulo}</Link></h3>
      {aviso && <p className="tarjeta-evento-aviso" role="note">{aviso}</p>}
      <p className="tarjeta-evento-lugar"><Icono nombre="pin" size={14}/>{lugar}</p>
      <p className="tarjeta-evento-meta"><span className="chip-categoria">{evento.categoria.nombre}</span>
        {evento.gratuito !== true && evento.precio && <span>{textoPrecio(evento)}</span>}</p>
    </div>
  </article>;
}
