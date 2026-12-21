import Link from "next/link";
import { crearMetadata, crearSchemaSitio } from "@/lib/seo";
import { obtenerCatalogoLocal } from "@/lib/seo-local";
import { JsonLd } from "@/components/JsonLd";
import { Buscador } from "@/components/Buscador";
import { Icono } from "@/components/Icono";
import { TarjetaComercio } from "@/components/TarjetaComercio";
import type { ComercioResumen, EventoResumen } from "@/lib/types";
import { ErrorApi, obtenerCategoriasEvento, obtenerDescubrir, obtenerEventos, obtenerMunicipios, obtenerResumenAgenda } from "@/lib/api";
import { Promociones } from "@/components/Promociones";
import { TarjetaEvento } from "@/components/TarjetaEvento";
import { TarjetaPueblo } from "@/components/TarjetaPueblo";
import { EscenaEvento, escenaCategoria, semillaTexto } from "@/components/EscenaEvento";
import { FotoLocal } from "@/components/FotoLocal";
import { FOTOS, fotoCategoria } from "@/lib/fotos";

export const dynamic = "force-dynamic";
const TITULO = "ProxiMolar · Planes, eventos y comercios del norte de Madrid";
export const metadata = { ...crearMetadata(TITULO, "Qué hacer hoy y este fin de semana en los pueblos del norte de Madrid y la Sierra Norte: fiestas, mercados, conciertos, planes con niños y gratis, y los comercios y servicios de cada pueblo.", "/"),
  title: { absolute: TITULO } };

// Accesos a categorías de la agenda que más se buscan para salir (solo si la categoría existe y está activa).
const CATEGORIAS_PORTADA = [["infantil", "Con niños"], ["mercados-y-ferias", "Mercados"], ["musica", "Música"], ["fiestas", "Fiestas"],
  ["teatro-y-danza", "Teatro"], ["exposiciones", "Exposiciones"], ["deporte", "Deporte"], ["naturaleza", "Naturaleza"]] as const;

// Elige los añadidos más recientes alternando categorías para que la sección no repita un único tipo de negocio.
function recientesVariados(comercios: ComercioResumen[], cantidad: number): ComercioResumen[] {
  const ordenados = [...comercios].filter(c => c.fechaAlta).sort((a, b) => (b.fechaAlta ?? "").localeCompare(a.fechaAlta ?? "") || a.nombre.localeCompare(b.nombre, "es"));
  const elegidos: ComercioResumen[] = [];
  for (const c of ordenados) if (elegidos.length < cantidad && !elegidos.some(e => e.categoria.slug === c.categoria.slug)) elegidos.push(c);
  return elegidos;
}

// Portada: cabecera ilustrada con el plan destacado y accesos rápidos; después fin de semana, tipos de plan, próximos
// planes y pueblos; al final, los comercios y servicios. Cada bloque es opcional: si falla una parte de la agenda o del
// directorio, la portada se muestra con lo que haya; si fallan todas las consultas (backend caído y sin copia en
// memoria), responde con la página de error (5xx) en vez de una portada vacía con 200.
export default async function Inicio() {
  const vacio = { elementos: [] as EventoResumen[], total: 0 };
  let fallos = 0;
  const tolerar = <T, D>(consulta: Promise<T>, defecto: D): Promise<T | D> => consulta.catch(() => { fallos++; return defecto; });
  const [{ landings, comercios }, finDeSemana, proximos, resumen, municipios, categoriasEvento, descubrir] = await Promise.all([
    tolerar(obtenerCatalogoLocal(), { landings: [], comercios: [] as ComercioResumen[] }),
    tolerar(obtenerEventos("fin-de-semana", "", "", false, 6), vacio),
    tolerar(obtenerEventos("proximos", "", "", false, 12), vacio),
    tolerar(obtenerResumenAgenda(), []), tolerar(obtenerMunicipios(), []), tolerar(obtenerCategoriasEvento(), []),
    tolerar(obtenerDescubrir(), null),
  ]);
  if (fallos === 7) throw new ErrorApi(503);
  const fotoPortada = FOTOS.find(f => f.id === "fiestas-3");
  const enFinDeSemana = new Set(finDeSemana.elementos.map(e => e.id));
  // Plan de portada: el destacado por la redacción o, si no hay, el primero del fin de semana o el más próximo.
  const portada = proximos.elementos.find(e => e.destacado) ?? finDeSemana.elementos[0] ?? proximos.elementos[0];
  const finde = finDeSemana.elementos.filter(e => e.id !== portada?.id);
  const siguientes = proximos.elementos.filter(e => !enFinDeSemana.has(e.id) && e.id !== portada?.id).slice(0, 6);
  const pueblos = resumen.filter(r => r.proximos > 0).map(r => ({ ...r, nombre: municipios.find(m => m.slug === r.municipio)?.nombre }))
    .filter((r): r is typeof r & { nombre: string } => Boolean(r.nombre)).sort((a, b) => b.proximos - a.proximos || a.nombre.localeCompare(b.nombre, "es"));
  const categorias = CATEGORIAS_PORTADA.filter(([slug]) => categoriasEvento.some(c => c.slug === slug));
  // Solo se muestran listas «más vistos» cuando hay actividad real suficiente.
  const masVistos = descubrir?.criterioComercios === "POPULARIDAD" ? descubrir.comercios.slice(0, 3) : [];
  const eventosVistos = descubrir?.criterioEventos === "POPULARIDAD" ? descubrir.eventos.slice(0, 3) : [];
  const ahora = new Date();
  const recientes = recientesVariados(comercios, 3);
  const destacados = comercios.filter(c => c.destacado);
  return <div className="inicio">
    <JsonLd datos={crearSchemaSitio()}/>
    <section className="portada-hero" aria-labelledby="portada-titulo">
      {fotoPortada ? <FotoLocal className="portada-hero-fondo" foto={fotoPortada} prioridad/> : <EscenaEvento className="portada-hero-fondo" tipo="pueblo" variante={0} semilla={11} prioridad/>}
      <div className="container portada-hero-grid">
        <div className="portada-hero-texto">
          <span className="eyebrow">Norte de Madrid · Sierra Norte</span>
          <h1 id="portada-titulo">Qué hacer en los pueblos del norte de Madrid</h1>
          <p className="lead">Fiestas, mercados, conciertos y planes para todas las edades, cerca de casa.</p>
          <nav aria-label="Buscar planes"><ul className="chips-portada">
            <li><Link href="/agenda/hoy"><Icono nombre="sun" size={16}/>Hoy</Link></li>
            <li><Link href="/agenda/fin-de-semana"><Icono nombre="calendar" size={16}/>Este finde</Link></li>
            <li><Link href="/agenda/gratis"><Icono nombre="ticket" size={16}/>Gratis</Link></li>
            {categorias.some(([slug]) => slug === "infantil") && <li><Link href="/agenda/categoria/infantil"><Icono nombre="child" size={16}/>Con niños</Link></li>}
          </ul></nav>
          {proximos.total > 0 && <p className="portada-hero-dato"><strong>{proximos.total}</strong> {proximos.total === 1 ? "plan próximo" : "planes próximos"}
            {pueblos.length > 1 && <> en <strong>{pueblos.length}</strong> pueblos</>} · <Link href="/agenda">Ver la agenda</Link></p>}
        </div>
        {portada && <div className="portada-hero-destacado"><h2 className="portada-hero-etiqueta">{portada.destacado ? "Destacado" : enFinDeSemana.has(portada.id) ? "Este fin de semana" : "Próximo plan"}</h2>
          <TarjetaEvento evento={portada} destacada prioridad/></div>}
      </div>
    </section>

    {finde.length > 0 && <section className="container seccion" aria-labelledby="finde-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">Este fin de semana</span><h2 id="finde-titulo">Planes para el finde</h2></div>
        <Link className="text-link" href="/agenda/fin-de-semana">Ver todos <Icono nombre="arrow" size={18}/></Link></div>
      <div className="carrusel-movil">{finde.map(e => <TarjetaEvento key={e.id} evento={e}/>)}</div>
    </section>}

    {categorias.length > 0 && <section className="container seccion" aria-labelledby="tipos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">Explora</span><h2 id="tipos-titulo">¿Qué te apetece?</h2></div>
        <Link className="text-link" href="/agenda">Todos los planes <Icono nombre="arrow" size={18}/></Link></div>
      <ul className="tipos-portada">{categorias.map(([slug, texto]) => { const e = escenaCategoria(slug); const foto = fotoCategoria(slug);
        return <li key={slug}><Link href={`/agenda/categoria/${slug}`}>{foto ? <FotoLocal foto={foto} tamanos="(max-width: 700px) 50vw, 300px"/>
          : <EscenaEvento tipo={e.tipo} variante={e.variante} semilla={semillaTexto(slug)}/>}<span>{texto}</span></Link></li>; })}</ul>
    </section>}

    {siguientes.length > 0 ? <section className="container seccion" aria-labelledby="proximos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">Próximamente</span><h2 id="proximos-titulo">Próximos planes</h2></div>
        <Link className="text-link" href="/agenda">Toda la agenda <Icono nombre="arrow" size={18}/></Link></div>
      <div className="agenda-lista">{siguientes.map(e => <TarjetaEvento key={e.id} evento={e}/>)}</div>
      <p className="boton-agenda"><Link className="button" href="/agenda"><Icono nombre="calendar" size={18}/>Ver todos los planes{proximos.total > 0 && ` (${proximos.total})`}</Link></p>
    </section> : !portada && <section className="container seccion"><div className="vacio-planes">
      <EscenaEvento className="vacio-planes-escena" tipo="sierra" variante={1} semilla={3}/>
      <div><h2>No hay planes para estas fechas</h2><p>Vuelve pronto: la agenda se actualiza cada día.</p>
        <p className="vacio-planes-acciones"><Link className="button" href="/agenda/enviar">Propón un plan</Link></p></div></div></section>}

    {pueblos.length > 0 && <section className="seccion seccion-pueblos" aria-labelledby="pueblos-titulo"><div className="container">
      <div className="seccion-cabecera"><div><span className="eyebrow">Pueblos</span><h2 id="pueblos-titulo">Planes pueblo a pueblo</h2>
        <p>Elige tu pueblo o el de al lado.</p></div>
        <Link className="text-link" href="/pueblos">Todos los pueblos <Icono nombre="arrow" size={18}/></Link></div>
      <div className="pueblos-carrusel">{pueblos.map(p => <TarjetaPueblo key={p.municipio} slug={p.municipio} nombre={p.nombre} proximos={p.proximos}/>)}</div>
    </div></section>}

    <Promociones ubicacion="INICIO"/>

    {eventosVistos.length > 0 && <section className="container seccion" aria-labelledby="eventos-vistos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">Lo más visto</span><h2 id="eventos-vistos-titulo">Planes que más interesan</h2></div>
        <Link className="text-link" href="/agenda">Toda la agenda <Icono nombre="arrow" size={18}/></Link></div>
      <div className="agenda-lista">{eventosVistos.map(e => <TarjetaEvento key={e.id} evento={e}/>)}</div>
    </section>}

    <section id="categorias" className="container seccion" aria-labelledby="categorias-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">Comercios y servicios</span><h2 id="categorias-titulo">Comercios y servicios de El Molar</h2>
        <p>Bares, tiendas, talleres y profesionales, con teléfono y cómo llegar.</p></div>
        <Link className="text-link" href="/comercios">Ver todo el directorio <Icono nombre="arrow" size={18}/></Link></div>
      <Buscador/>
      <nav className="accesos" aria-label="Accesos rápidos al directorio">
        <Link href="/el-molar/abierto-ahora" className="acceso acceso-abierto"><span className="estado-punto" aria-hidden="true"/>Abierto ahora</Link>
      </nav>
      {landings.length > 0 && <nav className="categorias" aria-label="Categorías en El Molar">{landings.map(l => <Link key={l.ruta} href={l.ruta} className="categoria">
        <span className="categoria-icono"><Icono nombre={l.categoria.icono ?? "store"} size={24}/></span>
        <span className="categoria-nombre">{l.titulo}</span><span className="categoria-total">{l.comercios.length} {l.comercios.length === 1 ? "negocio" : "negocios"}</span>
      </Link>)}</nav>}
      {descubrir?.criterioCategorias === "BUSQUEDAS" && descubrir.categorias.length > 0 && <nav className="chips" aria-label="Categorías más buscadas">
        <span className="small-note">Lo más buscado:</span>{descubrir.categorias.map(c => <Link key={c.slug} className="chip" href={landings.find(l => l.categoria.slug === c.slug)?.ruta ?? `/comercios?municipio=el-molar&categoria=${c.slug}`}>{c.nombre}</Link>)}</nav>}
    </section>

    {masVistos.length > 0 && <section className="container seccion" aria-labelledby="vistos-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">Lo más visto</span><h2 id="vistos-titulo">Lo que más consultan los vecinos</h2>
        <p className="small-note">Según las visitas de las últimas dos semanas; no incluye posiciones promocionadas.</p></div></div>
      <div className="business-grid">{masVistos.map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>
    </section>}

    {(destacados.length > 0 || recientes.length > 0) && <section className="container seccion" aria-labelledby="novedades-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">{destacados.length ? "Destacados" : "Novedades"}</span><h2 id="novedades-titulo">{destacados.length ? "Negocios destacados" : "Recién añadidos"}</h2>
        {destacados.length > 0 && <p className="small-note">Selección de ProxiMolar, sin pago de por medio.</p>}</div>
        <Link className="text-link" href="/el-molar/comercios">Todos los negocios de El Molar <Icono nombre="arrow" size={18}/></Link></div>
      <div className="business-grid">{(destacados.length ? destacados : recientes).slice(0, 3).map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>
    </section>}

    <section className="container seccion" aria-labelledby="utiles-titulo">
      <div className="seccion-cabecera"><div><span className="eyebrow">El día a día</span><h2 id="utiles-titulo">Útil para vecinos</h2></div></div>
      <div className="utiles">
        <a className="util" href="https://www.cofm.es/es/buscador-de-farmacias/" target="_blank" rel="noopener noreferrer"><Icono nombre="heart" size={22}/><strong>Farmacias de guardia</strong><span>Buscador oficial del Colegio de Farmacéuticos de Madrid.</span></a>
        <Link className="util" href="/el-molar/abierto-ahora"><Icono nombre="clock" size={22}/><strong>¿Qué abre hoy?</strong><span>Negocios abiertos ahora y los que abren más tarde.</span></Link>
        <Link className="util" href="/agenda/enviar"><Icono nombre="sparkle" size={22}/><strong>Propón un plan</strong><span>¿Organizas algo en tu pueblo? Cuéntanoslo.</span></Link>
      </div>
    </section>

    <section className="container seccion" aria-labelledby="negocios-titulo"><div className="panel-negocios">
      <div><span className="eyebrow">¿Tienes un negocio?</span><h2 id="negocios-titulo">Que te encuentren cuando te buscan</h2>
        <p>Aparecer es gratis. Puedes completar tu ficha con horario, fotos propias, menú del día u ofertas.</p></div>
      <div className="panel-acciones"><Link className="button" href="/alta-comercio">Añade tu negocio</Link><Link className="button button-outline" href="/alta-comercio?motivo=fotos"><Icono nombre="camera" size={18}/>Envía tus fotos</Link></div>
    </div></section>
  </div>;
}
