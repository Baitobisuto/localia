import Image from "next/image";
import Link from "next/link";
import { crearMetadata, crearSchemaSitio } from "@/lib/seo";
import { obtenerCatalogoLocal } from "@/lib/seo-local";
import { estadoApertura } from "@/lib/enlaces";
import { JsonLd } from "@/components/JsonLd";
import { Buscador } from "@/components/Buscador";
import { Icono } from "@/components/Icono";
import { TarjetaComercio } from "@/components/TarjetaComercio";
import type { ComercioResumen, EventoResumen } from "@/lib/types";
import { obtenerDescubrir, obtenerEventos } from "@/lib/api";
import { Promociones } from "@/components/Promociones";
import { TarjetaEvento } from "@/components/TarjetaEvento";

export const dynamic = "force-dynamic";
export const metadata = crearMetadata("Comercios, bares y servicios en El Molar", "Encuentra comercios, restaurantes, talleres y profesionales de El Molar (Madrid): qué está abierto ahora, horarios publicados, teléfono y cómo llegar.", "/");

// Elige los añadidos más recientes alternando categorías para que la sección no repita un único tipo de negocio.
function recientesVariados(comercios: ComercioResumen[], cantidad: number): ComercioResumen[] {
  const ordenados = [...comercios].filter(c => c.fechaAlta).sort((a, b) => (b.fechaAlta ?? "").localeCompare(a.fechaAlta ?? "") || a.nombre.localeCompare(b.nombre, "es"));
  const elegidos: ComercioResumen[] = [];
  for (const c of ordenados) if (elegidos.length < cantidad && !elegidos.some(e => e.categoria.slug === c.categoria.slug)) elegidos.push(c);
  return elegidos;
}

// Compone la portada con datos reales: búsqueda, accesos rápidos, abiertos ahora, categorías con recuento y novedades.
export default async function Inicio() {
  const { landings, comercios } = await obtenerCatalogoLocal();
  // La agenda es opcional en la portada: si el backend aún no la ofrece o falla, la portada se muestra igual.
  const [planes, descubrir] = await Promise.all([
    obtenerEventos("fin-de-semana", "", "", false, 3).then(p => p.elementos).catch((): EventoResumen[] => []),
    obtenerDescubrir().catch(() => null),
  ]);
  // Solo se muestran listas «más vistos» cuando hay actividad real suficiente; si no, queda la selección editorial.
  const masVistos = descubrir?.criterioComercios === "POPULARIDAD" ? descubrir.comercios.slice(0, 3) : [];
  const eventosVistos = descubrir?.criterioEventos === "POPULARIDAD" ? descubrir.eventos.slice(0, 3) : [];
  const ahora = new Date();
  const conHorario = comercios.filter(c => c.horarios?.length);
  const abiertos = conHorario.filter(c => estadoApertura(c.horarios ?? [], ahora) === "abierto");
  const recientes = recientesVariados(comercios, 3);
  const destacados = comercios.filter(c => c.destacado);
  const accesos = ["restauracion", "motor", "salud", "hogar-y-reparaciones"].map(s => landings.find(l => l.categoria.slug === s)).filter(l => l !== undefined);
  return <div className="inicio">
    <JsonLd datos={crearSchemaSitio()}/>
    <section className="portada"><div className="container portada-rejilla">
      <div className="portada-texto">
        <span className="portada-lugar"><Icono nombre="pin" size={16}/>El Molar · Madrid</span>
        <h1>Lo que buscas en El Molar, <em>a la vuelta de la esquina</em></h1>
        <p>Bares, tiendas, talleres y profesionales del pueblo, con horario publicado, teléfono y cómo llegar. Sin anuncios disfrazados ni reseñas inventadas.</p>
        <Buscador/>
        <nav className="accesos" aria-label="Accesos rápidos">
          <Link href="/el-molar/abierto-ahora" className="acceso acceso-abierto"><span className="estado-punto" aria-hidden="true"/>Abierto ahora{conHorario.length > 0 && ` (${abiertos.length})`}</Link>
          {accesos.map(l => <Link key={l.ruta} href={l.ruta} className="acceso"><Icono nombre={l.categoria.icono ?? "store"} size={16}/>{l.titulo}</Link>)}
        </nav>
      </div>
      <figure className="portada-foto">
        <Image src="/images/el-molar/plaza-mayor-ayuntamiento-2021-1280.webp" alt="Plaza Mayor de El Molar con el Ayuntamiento y las terrazas de los soportales" width={1280} height={722} priority sizes="(max-width: 900px) 100vw, 560px"/>
        <figcaption>Plaza Mayor (2021) · Foto: Zarateman, <a href="https://commons.wikimedia.org/wiki/File:El_Molar_10.jpg" target="_blank" rel="noopener noreferrer">CC0</a></figcaption>
        {comercios.length > 0 && <dl className="portada-cifras">
          <div><dt>Negocios</dt><dd>{comercios.length}</dd></div>
          <div><dt>Categorías</dt><dd>{new Set(comercios.map(c => c.categoria.slug)).size}</dd></div>
          <div><dt>Con horario</dt><dd>{conHorario.length}</dd></div>
        </dl>}
      </figure>
    </div></section>

    {conHorario.length > 0 && <section className="container seccion" aria-labelledby="abiertos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">AHORA MISMO</span><h2 id="abiertos-titulo">{abiertos.length ? `${abiertos.length} ${abiertos.length === 1 ? "negocio abierto" : "negocios abiertos"} ahora` : "Ahora mismo no hay negocios abiertos con horario publicado"}</h2>
        <p>Según el horario publicado por cada negocio. Solo {conHorario.length} de {comercios.length} lo tienen verificado: el resto puede estar abierto.</p></div>
        <Link className="text-link" href="/el-molar/abierto-ahora">Ver qué abre hoy <Icono nombre="arrow" size={18}/></Link></div>
      {abiertos.length > 0 && <div className="business-grid">{abiertos.slice(0, 3).map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>}
    </section>}

    <Promociones ubicacion="INICIO"/>

    {masVistos.length > 0 && <section className="container seccion" aria-labelledby="vistos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">LO MÁS VISTO</span><h2 id="vistos-titulo">Lo que más consultan los vecinos</h2>
        <p>Según las visitas y contactos de los últimos 14 días en ProxiMolar, con más peso para lo reciente. No incluye posiciones promocionadas.</p></div></div>
      <div className="business-grid">{masVistos.map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>
    </section>}

    {descubrir && descubrir.tendencia.length > 0 && <section className="container seccion" aria-labelledby="tendencia-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">TENDENCIA</span><h2 id="tendencia-titulo">Subiendo esta semana</h2>
        <p>Negocios con más consultas esta semana que la anterior.</p></div></div>
      <div className="business-grid">{descubrir.tendencia.slice(0, 3).map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>
    </section>}

    {planes.length > 0 && <section className="container seccion" aria-labelledby="planes-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">AGENDA</span><h2 id="planes-titulo">Este fin de semana</h2>
        <p>Eventos publicados con su fuente en los pueblos de la zona.</p></div>
        <Link className="text-link" href="/agenda/fin-de-semana">Toda la agenda del fin de semana <Icono nombre="arrow" size={18}/></Link></div>
      <div className="agenda-lista">{planes.map(e => <TarjetaEvento key={e.id} evento={e}/>)}</div>
    </section>}

    {eventosVistos.length > 0 && <section className="container seccion" aria-labelledby="eventos-vistos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">AGENDA</span><h2 id="eventos-vistos-titulo">Eventos que más interesan</h2>
        <p>Próximos eventos con más visitas en los últimos 14 días.</p></div>
        <Link className="text-link" href="/agenda">Toda la agenda <Icono nombre="arrow" size={18}/></Link></div>
      <div className="agenda-lista">{eventosVistos.map(e => <TarjetaEvento key={e.id} evento={e}/>)}</div>
    </section>}

    <section id="categorias" className="container seccion" aria-labelledby="categorias-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">EXPLORA POR ACTIVIDAD</span><h2 id="categorias-titulo">¿Qué necesitas hoy?</h2></div>
        <Link className="text-link" href="/comercios">Ver todo el directorio <Icono nombre="arrow" size={18}/></Link></div>
      {landings.length ? <nav className="categorias" aria-label="Categorías en El Molar">{landings.map(l => <Link key={l.ruta} href={l.ruta} className="categoria">
        <span className="categoria-icono"><Icono nombre={l.categoria.icono ?? "store"} size={24}/></span>
        <span className="categoria-nombre">{l.titulo}</span><span className="categoria-total">{l.comercios.length} {l.comercios.length === 1 ? "negocio" : "negocios"}</span>
      </Link>)}</nav> : <p>Las categorías aparecerán a medida que el directorio reúna negocios publicados.</p>}
      {descubrir?.criterioCategorias === "BUSQUEDAS" && descubrir.categorias.length > 0 && <nav className="chips" aria-label="Categorías más buscadas en los últimos 30 días">
        <span className="small-note">Lo más buscado:</span>{descubrir.categorias.map(c => <Link key={c.slug} className="chip" href={landings.find(l => l.categoria.slug === c.slug)?.ruta ?? `/comercios?municipio=el-molar&categoria=${c.slug}`}>{c.nombre}</Link>)}</nav>}
    </section>

    {(destacados.length > 0 || recientes.length > 0) && <section className="container seccion" aria-labelledby="novedades-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">{destacados.length ? "DESTACADOS" : "NOVEDADES"}</span><h2 id="novedades-titulo">{destacados.length ? "Negocios destacados" : "Recién añadidos al directorio"}</h2>
        <p>{destacados.length ? "Selección editorial de ProxiMolar: no depende de visitas ni de pagos." : "Cada ficha indica de dónde salen sus datos y cuándo se consultaron."}</p></div>
        <Link className="text-link" href="/el-molar/comercios">Todos los negocios de El Molar <Icono nombre="arrow" size={18}/></Link></div>
      <div className="business-grid">{(destacados.length ? destacados : recientes).slice(0, 3).map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>
    </section>}

    <section className="container seccion" aria-labelledby="utiles-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">EL DÍA A DÍA</span><h2 id="utiles-titulo">Útil para vecinos</h2></div></div>
      <div className="utiles">
        <a className="util" href="https://www.cofm.es/es/buscador-de-farmacias/" target="_blank" rel="noopener noreferrer"><Icono nombre="heart" size={22}/><strong>Farmacias de guardia</strong><span>Buscador oficial del Colegio de Farmacéuticos de Madrid.</span></a>
        <Link className="util" href="/agenda"><Icono nombre="calendar" size={22}/><strong>Agenda y planes del fin de semana</strong><span>Eventos de la zona con fecha, lugar y la fuente de cada uno.</span></Link>
        <Link className="util" href="/el-molar/abierto-ahora"><Icono nombre="clock" size={22}/><strong>¿Qué abre hoy?</strong><span>Negocios abiertos ahora y los que abren más tarde.</span></Link>
      </div>
    </section>

    <section className="container seccion" aria-labelledby="negocios-titulo"><div className="panel-negocios">
      <div><span className="eyebrow">¿TIENES UN NEGOCIO EN EL MOLAR?</span><h2 id="negocios-titulo">Que te encuentren cuando te buscan</h2>
        <p>Aparecer es gratis. Revisamos cada dato antes de publicarlo y nunca inventamos reseñas ni fotos. Puedes completar tu ficha con horario, fotos propias, menú del día u ofertas.</p></div>
      <div className="panel-acciones"><Link className="button" href="/alta-comercio">Añade tu negocio</Link><Link className="button button-outline" href="/alta-comercio?motivo=fotos"><Icono nombre="camera" size={18}/>Envía tus fotos</Link></div>
    </div></section>
  </div>;
}
