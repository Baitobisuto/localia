import Link from "next/link";
import type { EventoResumen } from "@/lib/types";
import { avisoEstado, rutaEvento, textoFechaEvento, textoPrecio } from "@/lib/agenda";
import { Icono } from "./Icono";

// Tarjeta de evento: fecha, lugar, precio y estado tal como constan en la fuente.
export function TarjetaEvento({ evento, mostrarMunicipio = true, campana }: { evento: EventoResumen; mostrarMunicipio?: boolean; campana?: number }) {
  const aviso = avisoEstado(evento);
  return <article className={`tarjeta-evento${evento.estadoEvento === "CANCELADO" ? " tarjeta-evento-cancelada" : ""}`}>
    <p className="tarjeta-evento-fecha"><Icono nombre="calendar" size={16}/>{textoFechaEvento(evento, true)}</p>
    <h3><Link href={`${rutaEvento(evento)}${campana ? `?c=${campana}` : ""}`}>{evento.titulo}</Link></h3>
    {aviso && <p className="tarjeta-evento-aviso" role="note">{aviso}</p>}
    {evento.resumen && <p className="tarjeta-evento-resumen">{evento.resumen}</p>}
    <p className="tarjeta-evento-meta">
      <span><Icono nombre="pin" size={14}/>{[evento.lugar, mostrarMunicipio ? evento.municipio.nombre : null].filter(Boolean).join(" · ") || evento.municipio.nombre}</span>
      <span>{evento.categoria.nombre}</span>
      <span className={evento.gratuito ? "etiqueta-gratis" : undefined}>{textoPrecio(evento)}</span>
    </p>
  </article>;
}
