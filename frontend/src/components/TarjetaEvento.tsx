import Image from "next/image";
import Link from "next/link";
import type { EventoResumen } from "@/lib/types";
import { avisoEstado, diaYMes, imagenEvento, rutaEvento, textoFechaEvento, textoPrecio, visualCategoria } from "@/lib/agenda";
import { fotoTematicaEvento, srcSetFoto } from "@/lib/fotos";
import { EscenaEvento, escenaCategoria } from "./EscenaEvento";
import { Icono } from "./Icono";

type MediaProps = { evento: Pick<EventoResumen, "id" | "slug" | "imagenUrl" | "categoria" | "titulo" | "resumen">; grande?: boolean; prioridad?: boolean; ancha?: boolean };

// Imagen del plan, por este orden: 1) la propia alojada en ProxiMolar con derechos de uso (cartel oficial autorizado o
// foto del organizador); 2) una fotografía temática real de su subtipo, marcada como «Foto ilustrativa» porque no es del
// evento; 3) como último recurso, la escena ilustrada de su categoría. En la ficha (grande) la imagen lleva texto
// alternativo; en las tarjetas es decorativa porque el título va al lado.
export function MediaEvento({ evento, grande = false, prioridad = false, ancha = false }: MediaProps) {
  const imagen = imagenEvento(evento.imagenUrl);
  const tamanos = grande ? "(max-width: 900px) 100vw, 640px" : ancha ? "(max-width: 640px) 100vw, 800px" : "(max-width: 700px) 85vw, 380px";
  if (imagen) return <Image className="evento-media-foto" src={imagen} alt={grande ? `Imagen de «${evento.titulo}»` : ""} width={grande ? 1200 : 640}
    height={grande ? 900 : 480} loading={grande || prioridad ? "eager" : "lazy"} sizes={tamanos}/>;
  const foto = fotoTematicaEvento(evento);
  if (foto) return <>
    {/* eslint-disable-next-line @next/next/no-img-element -- WebP local ya optimizado en 640 y 1280 px. */}
    <img className="evento-media-foto" src={foto.archivo} srcSet={srcSetFoto(foto)} sizes={tamanos} alt={grande ? `Foto ilustrativa: ${foto.alt}` : ""}
      width={1280} height={853} loading={grande || prioridad ? "eager" : "lazy"} decoding="async" fetchPriority={grande ? "high" : undefined}/>
    <span className="te-ilustrativa">Foto ilustrativa</span></>;
  const { tipo, variante } = escenaCategoria(evento.categoria.slug);
  return <><EscenaEvento className="evento-escena" tipo={tipo} variante={variante} semilla={evento.id * 2654435761} prioridad={grande || prioridad}/>
    {grande && <span className="te-ilustrativa">Ilustración</span>}</>;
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
