import Image from "next/image";
import Link from "next/link";
import { detalleApertura, esFotoHistorica, esFotoReal, estadoApertura, ilustracionCategoria, iniciales, numeroContacto, rutaComercio, tonoComercio, urlImagen, varianteImagen } from "@/lib/enlaces";
import type { ComercioResumen } from "@/lib/types";
import { Icono } from "./Icono";

// Presenta un resumen accesible: foto real si existe (marcada si es histórica), si no una ilustración variada y etiquetada,
// estado de apertura solo con horario publicado y acceso directo a llamar.
// Con «campana», el enlace lleva ?c= para atribuir la visita a la promoción (sin contarla como popularidad orgánica).
export function TarjetaComercio({ comercio: c, ahora, campana }: { comercio: ComercioResumen; ahora?: Date; campana?: number }) {
  const foto = esFotoReal(c.imagenPrincipal) ? c.imagenPrincipal : null;
  const horarios = c.horarios ?? [];
  const apertura = estadoApertura(horarios, ahora);
  const detalle = apertura ? detalleApertura(horarios, ahora) : null;
  const telefono = numeroContacto(c.telefono);
  const ruta = `${rutaComercio(c)}${campana ? `?c=${campana}` : ""}`;
  return <article className="tarjeta" data-medir-comercio={c.id}>
    <Link className={`tarjeta-media${foto ? "" : ` tono-${tonoComercio(c.slug)}`}`} href={ruta} tabIndex={-1} aria-hidden="true">
      {foto
        ? <Image src={varianteImagen(urlImagen(foto.url), 640)} alt="" width={640} height={440} loading="lazy"/>
        : <><Image src={ilustracionCategoria(c.categoria.slug)} alt="" width={640} height={440} loading="lazy"/><span className="tarjeta-monograma">{iniciales(c.nombre)}</span></>}
      {c.destacado && <span className="etiqueta etiqueta-destacado">✦ Destacado</span>}
      {c.demo ? <span className="etiqueta etiqueta-media">Ejemplo ficticio</span>
        : foto ? esFotoHistorica(foto) && <span className="etiqueta etiqueta-media">Foto histórica</span>
        : <span className="etiqueta etiqueta-media">Ilustración</span>}
    </Link>
    <div className="tarjeta-cuerpo">
      {c.destacado && <span className="sr-only">Negocio destacado.</span>}
      {c.demo && <span className="sr-only">Ejemplo ficticio.</span>}
      <div className="tarjeta-meta"><span>{c.subcategoria ?? c.categoria.nombre}</span>
        {apertura && <span className={`estado estado-${apertura}`}><span className="estado-punto" aria-hidden="true"/>{apertura === "abierto" ? "Abierto" : "Cerrado"}{detalle && <span className="estado-detalle"> · {detalle}</span>}</span>}</div>
      <h3><Link href={ruta}>{c.nombre}</Link></h3>
      {c.descripcion && <p>{c.descripcion}</p>}
      <div className="tarjeta-pie">
        <span className="tarjeta-lugar"><Icono nombre="pin" size={15}/>{c.direccion ?? c.municipio.nombre}</span>
        {c.verificado && <span className="revisado" title="Datos básicos revisados; no es una certificación de calidad"><Icono nombre="check" size={14}/>Revisado</span>}
      </div>
    </div>
    {telefono && !c.demo && <a className="tarjeta-llamar" data-medir="CLIC_LLAMAR" href={`tel:${telefono}`} aria-label={`Llamar a ${c.nombre}`}><Icono nombre="phone" size={16}/>Llamar</a>}
  </article>;
}
