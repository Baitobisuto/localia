import Image from "next/image";
import Link from "next/link";
import { esFotoReal, ilustracionCategoria, rutaComercio, urlImagen, varianteImagen } from "@/lib/enlaces";
import type { ComercioResumen } from "@/lib/types";
import { Icono } from "./Icono";

// Presenta un resumen accesible; las fotos reales se priorizan y las ilustraciones se marcan como tales.
export function TarjetaComercio({ comercio: c }: { comercio: ComercioResumen }) {
  const foto = esFotoReal(c.imagenPrincipal) ? c.imagenPrincipal : null;
  return <article className="business-card">
    <Link className="card-image" href={rutaComercio(c)} tabIndex={-1} aria-hidden="true">
      <Image src={foto ? varianteImagen(urlImagen(foto.url), 640) : ilustracionCategoria(c.categoria.slug)} alt="" width={640} height={440} loading="lazy"/>
      {c.destacado && <span className="featured-badge">✦ Destacado</span>}
      {c.demo ? <span className="demo-badge">Ejemplo ficticio</span> : !foto && <span className="demo-badge">Ilustración</span>}
    </Link>
    <div className="card-content">
      {c.destacado && <span className="sr-only">Negocio destacado.</span>}
      {c.demo && <span className="sr-only">Ejemplo ficticio.</span>}
      <span className="eyebrow">{c.subcategoria ?? c.categoria.nombre}</span>
      <h3><Link href={rutaComercio(c)}>{c.nombre}<Icono nombre="arrow" size={20}/></Link></h3>
      <p>{c.descripcion ?? "Descubre la información disponible de este negocio."}</p>
      <div className="card-bottom"><span><Icono nombre="pin" size={15}/>{c.direccion ?? c.municipio.nombre}</span>
        {c.verificado && <span className="verified" title="Datos básicos revisados; no es una certificación de calidad"><Icono nombre="check" size={15}/>Revisado</span>}
      </div>
    </div>
  </article>;
}
