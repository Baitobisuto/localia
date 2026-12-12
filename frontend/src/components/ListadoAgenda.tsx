import Link from "next/link";
import { Promociones } from "@/components/Promociones";
import { obtenerCategoriasEvento, obtenerEventos, obtenerMunicipios, obtenerResumenAgenda } from "@/lib/api";
import { agruparPlanes, pueblosCercanos } from "@/lib/agenda";
import { tieneGuiaMunicipal } from "@/lib/seo-local";
import type { PeriodoAgenda } from "@/lib/types";
import { EscenaEvento, escenaCategoria, semillaTexto } from "./EscenaEvento";
import { FotoLocal } from "./FotoLocal";
import { FOTOS, fotoCategoria } from "@/lib/fotos";
import { fotoPueblo } from "@/lib/fotos-pueblos";
import { MigasPan } from "./MigasPan";
import { TarjetaEvento } from "./TarjetaEvento";

type Props = { titulo: string; intro: string; ruta: string; periodo?: PeriodoAgenda; municipio?: { nombre: string; slug: string };
  categoria?: string; gratis?: boolean; activa: string };

export { UMBRAL_INDEXACION_AGENDA } from "@/lib/agenda";

// Cuerpo común de las páginas de planes y eventos: cabecera ilustrada con migas y filtros, exploración por tipo,
// resultados agrupados, estado vacío útil y, en la agenda de un pueblo, los pueblos cercanos con planes. Las migas solo enlazan la guía municipal si está publicada (si no, sería un
// 404); la agenda municipal enlaza a la regional y a Pueblos.
export async function ListadoAgenda({ titulo, intro, ruta, periodo = "proximos", municipio, categoria = "", gratis = false, activa }: Props) {
  const [datos, categorias, conGuia, cercanos] = await Promise.all([obtenerEventos(periodo, municipio?.slug ?? "", categoria, gratis), obtenerCategoriasEvento(),
    municipio ? tieneGuiaMunicipal(municipio.slug).catch(() => false) : false,
    municipio ? Promise.all([obtenerMunicipios(), obtenerResumenAgenda()]).then(([m, r]) => pueblosCercanos(municipio.slug, m, r)).catch(() => []) : []]);
  const base = municipio ? `/${municipio.slug}/agenda` : "/agenda";
  const filtros = municipio ? [{ ruta: base, titulo: "Próximos" }, { ruta: "/agenda", titulo: "Toda la zona" }, { ruta: "/pueblos", titulo: "Otros pueblos" }] : [
    { ruta: "/agenda", titulo: "Próximos" }, { ruta: "/agenda/hoy", titulo: "Hoy" },
    { ruta: "/agenda/fin-de-semana", titulo: "Este fin de semana" }, { ruta: "/agenda/gratis", titulo: "Gratis" },
    { ruta: "/agenda/categoria/infantil", titulo: "Con niños" }];
  const escena = municipio ? { tipo: "pueblo" as const, variante: 0, semilla: semillaTexto(municipio.slug) }
    : categoria ? { ...escenaCategoria(categoria), semilla: semillaTexto(categoria) } : { tipo: "sierra" as const, variante: 2, semilla: 7 };
  // Cabecera: foto real del pueblo o de la categoría (o de la sierra en la agenda general); la escena, solo si no hay foto.
  const fotoCabecera = municipio ? fotoPueblo(municipio.slug) : categoria ? fotoCategoria(categoria) : FOTOS.find(f => f.id === "senderismo-3");
  const grupos = agruparPlanes(datos.elementos, periodo);
  return <>
    <header className="agenda-hero">
      {fotoCabecera ? <FotoLocal className="agenda-hero-fondo" foto={fotoCabecera} prioridad/>
        : <EscenaEvento className="agenda-hero-fondo" tipo={escena.tipo} variante={escena.variante} semilla={escena.semilla} prioridad/>}
      <div className="container agenda-hero-contenido">
        <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, ...(municipio && conGuia ? [{ nombre: municipio.nombre, ruta: `/${municipio.slug}` }] : []),
          { nombre: "Planes y eventos", ruta: base }, ...(ruta !== base ? [{ nombre: titulo, ruta }] : [])]}/>
        <span className="eyebrow">Planes y eventos</span>
        <h1>{titulo}</h1>
        <p className="lead">{intro}</p>
        {datos.total > 0 && <p className="agenda-total"><strong>{datos.total}</strong> {datos.total === 1 ? "plan" : "planes"}</p>}
        <nav className="agenda-filtros" aria-label="Filtrar la agenda">
          {filtros.map(f => <Link key={f.ruta} href={f.ruta} aria-current={activa === f.ruta ? "page" : undefined}>{f.titulo}</Link>)}
        </nav>
      </div>
    </header>
    <div className="container agenda">
      {!municipio && categorias.length > 0 && <nav className="tipos-plan" aria-label="Planes por tipo">
        <ul>{categorias.map(c => { const e = escenaCategoria(c.slug); const ruta = `/agenda/categoria/${c.slug}`; const foto = fotoCategoria(c.slug);
          return <li key={c.slug}><Link href={ruta} aria-current={activa === ruta ? "page" : undefined}>
            {foto ? <FotoLocal foto={foto} tamanos="150px"/> : <EscenaEvento tipo={e.tipo} variante={e.variante} semilla={semillaTexto(c.slug)}/>}<span>{c.nombre}</span></Link></li>; })}</ul>
      </nav>}
      {activa === "/agenda" && <Promociones ubicacion="AGENDA" contenedor={false}/>}
      {datos.elementos.length ? grupos.map((g, i) => <section key={g.titulo ?? i} className="agenda-grupo" aria-labelledby={g.titulo ? `grupo-${i}` : undefined}>
        {g.titulo ? <h2 id={`grupo-${i}`} className="agenda-grupo-titulo">{g.titulo}<span>{g.eventos.length === 1 ? "1 plan" : `${g.eventos.length} planes`}</span></h2>
          : <h2 className="sr-only">Planes</h2>}
        <div className="agenda-lista">{g.eventos.map((e, j) => <TarjetaEvento key={e.id} evento={e} mostrarMunicipio={!municipio}
          destacada={activa === "/agenda" && i === 0 && j === 0} prioridad={i === 0 && j < 2}/>)}</div>
      </section>) : <div className="vacio-planes">
        <EscenaEvento className="vacio-planes-escena" tipo="sierra" variante={1} semilla={3}/>
        <div><h2>No hay planes para estas fechas</h2>
          <p>La agenda se actualiza cada día con lo que publican ayuntamientos y organizadores. Mientras tanto, echa un vistazo a esto:</p>
          <p className="vacio-planes-acciones">{activa !== "/agenda" && <Link className="button" href="/agenda">Ver todos los planes</Link>}
            {activa !== "/agenda/fin-de-semana" && !municipio && <Link className="button button-outline" href="/agenda/fin-de-semana">Este fin de semana</Link>}
            <Link className="button button-outline" href="/pueblos">Planes por pueblo</Link></p></div>
      </div>}
      {datos.totalPaginas > 1 && <p className="agenda-nota">Se muestran los {datos.elementos.length} planes más próximos.</p>}
      {municipio && cercanos.length > 0 && <nav className="vacio-planes-acciones" aria-labelledby="planes-cerca">
        <h2 id="planes-cerca" className="agenda-grupo-titulo">Planes cerca de {municipio.nombre}</h2>
        {cercanos.map(c => <Link key={c.slug} className="button button-outline" href={`/${c.slug}/agenda`}>{c.nombre} · {c.proximos === 1 ? "1 plan" : `${c.proximos} planes`}</Link>)}
      </nav>}
      <section className="propon-plan"><div><h2>¿Organizas algo en tu pueblo?</h2><p>Cuéntanoslo y lo revisamos para añadirlo a la agenda. Es gratis.</p></div>
        <Link className="button" href="/agenda/enviar">Propón un plan</Link></section>
      <p className="agenda-nota">Fechas y horarios según la fuente de cada plan: confírmalos con la organización antes de ir.</p>
    </div>
  </>;
}
