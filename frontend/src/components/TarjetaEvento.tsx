import Image from "next/image";
import Link from "next/link";
import type { EventoResumen } from "@/lib/types";
import { avisoEstado, diaYMes, imagenEvento, rutaEvento, textoFechaEvento, textoPrecio, visualCategoria } from "@/lib/agenda";
import { EscenaEvento, escenaCategoria } from "./EscenaEvento";
import { Icono } from "./Icono";

type MediaProps = { evento: Pick<EventoResumen, "id" | "imagenUrl" | "categoria" | "titulo">; grande?: boolean; prioridad?: boolean; ancha?: boolean };

// Imagen del plan: la propia si está alojada en ProxiMolar (subida con derechos de uso) o, si no, una escena ilustrada
// original de su categoría con variación propia del plan. La ilustración es decorativa y nunca se presenta como foto.
// En la ficha (grande) la imagen propia lleva texto alternativo: puede ser un cartel con información.
export function MediaEvento({ evento, grande = false, prioridad = false, ancha = false }: MediaProps) {
  const imagen = imagenEvento(evento.imagenUrl);
  if (imagen) return <Image className="evento-media-foto" src={imagen} alt={grande ? `Imagen de «${evento.titulo}»` : ""} width={grande ? 1200 : 640}
    height={grande ? 900 : 480} loading={grande || prioridad ? "eager" : "lazy"} sizes={grande ? "(max-width: 900px) 100vw, 640px" : ancha ? "(max-width: 640px) 100vw, 800px" : "(max-width: 700px) 85vw, 380px"}/>;
  const { tipo, variante } = escenaCategoria(evento.categoria.slug);
  return <EscenaEvento className="evento-escena" tipo={tipo} variante={variante} semilla={evento.id * 2654435761} prioridad={grande || prioridad}/>;
}

// Etiqueta de fecha sobre la imagen: día de la semana, día y mes (y el último día si dura varios).
export function EtiquetaFecha({ evento }: { evento: Pick<EventoResumen, "fechaInicio" | "fechaFin"> }) {
  const inicio = diaYMes(evento.fechaInicio);
  const fin = evento.fechaFin && evento.fechaFin !== evento.fechaInicio ? diaYMes(evento.fechaFin) : null;
  return <span className="te-fecha" aria-hidden="true"><small>{inicio.semana}</small><strong>{inicio.dia}</strong><small>{inicio.mes}</small>
    {fin && <em>al {fin.dia}{fin.mes !== inicio.mes ? ` ${fin.mes}` : ""}</em>}</span>;
}

// Tarjeta de plan: imagen dominante con fecha, categoría y «Gratis» integrados; debajo, cuándo, título, lugar y precio
// tal como constan en la fuente. Toda la tarjeta enlaza a la ficha mediante un único enlace accesible (el título).
// «destacada» la amplía con el texto sobre la imagen para abrir una sección.
export function TarjetaEvento({ evento, mostrarMunicipio = true, campana, destacada = false, prioridad = false }:
  { evento: EventoResumen; mostrarMunicipio?: boolean; campana?: number; destacada?: boolean; prioridad?: boolean }) {
  const aviso = avisoEstado(evento);
  const lugar = [evento.lugar, mostrarMunicipio ? evento.municipio.nombre : null].filter(Boolean).join(" · ") || evento.municipio.nombre;
  const visual = visualCategoria(evento.categoria.slug);
  const precio = evento.gratuito !== true && evento.precio ? textoPrecio(evento) : null;
  const clases = ["tarjeta-evento", destacada && "tarjeta-evento-destacada", evento.estadoEvento === "CANCELADO" && "tarjeta-evento-cancelada"].filter(Boolean).join(" ");
  return <article className={clases}>
    <div className="te-media">
      <MediaEvento evento={evento} prioridad={prioridad} ancha={destacada}/>
      <EtiquetaFecha evento={evento}/>
      {evento.gratuito === true && <span className="te-gratis">Gratis</span>}
      <span className="te-categoria"><Icono nombre={visual.icono} size={14}/>{evento.categoria.nombre}</span>
    </div>
    <div className="te-cuerpo">
      <p className="te-cuando"><span className="te-cuando-categoria">{evento.categoria.nombre} · </span>{textoFechaEvento(evento, true)}</p>
      <h3><Link href={`${rutaEvento(evento)}${campana ? `?c=${campana}` : ""}`}>{evento.titulo}</Link></h3>
      {aviso && <p className="te-aviso" role="note">{aviso}</p>}
      <p className="te-lugar"><Icono nombre="pin" size={15}/><span>{lugar}</span></p>
      {precio && <p className="te-precio">{precio}</p>}
    </div>
  </article>;
}
