import Link from "next/link";
import { Promociones } from "@/components/Promociones";
import { obtenerCategoriasEvento, obtenerEventos } from "@/lib/api";
import { tieneGuiaMunicipal } from "@/lib/seo-local";
import type { PeriodoAgenda } from "@/lib/types";
import { MigasPan } from "./MigasPan";
import { TarjetaEvento } from "./TarjetaEvento";

type Props = { titulo: string; intro: string; ruta: string; periodo?: PeriodoAgenda; municipio?: { nombre: string; slug: string };
  categoria?: string; gratis?: boolean; activa: string };

export { UMBRAL_INDEXACION_AGENDA } from "@/lib/agenda";

// Cuerpo común de las páginas de agenda: migas, filtros rápidos, resultados y estado vacío honesto. Las migas solo
// enlazan la guía municipal si está publicada (si no, sería un 404); la agenda municipal enlaza a la regional.
export async function ListadoAgenda({ titulo, intro, ruta, periodo = "proximos", municipio, categoria = "", gratis = false, activa }: Props) {
  const [datos, categorias, conGuia] = await Promise.all([obtenerEventos(periodo, municipio?.slug ?? "", categoria, gratis), obtenerCategoriasEvento(),
    municipio ? tieneGuiaMunicipal(municipio.slug).catch(() => false) : false]);
  const base = municipio ? `/${municipio.slug}/agenda` : "/agenda";
  const filtros = municipio ? [{ ruta: base, titulo: "Próximos" }, { ruta: "/agenda", titulo: "Toda la zona" }] : [
    { ruta: "/agenda", titulo: "Próximos" }, { ruta: "/agenda/hoy", titulo: "Hoy" },
    { ruta: "/agenda/fin-de-semana", titulo: "Este fin de semana" }, { ruta: "/agenda/gratis", titulo: "Gratis" }];
  return <div className="container section agenda">
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, ...(municipio && conGuia ? [{ nombre: municipio.nombre, ruta: `/${municipio.slug}` }] : []),
      { nombre: "Agenda", ruta: base }, ...(ruta !== base ? [{ nombre: titulo, ruta }] : [])]}/>
    <span className="eyebrow">AGENDA</span>
    <h1>{titulo}</h1>
    <p className="lead">{intro}</p>
    <nav className="agenda-filtros" aria-label="Filtrar la agenda">
      {filtros.map(f => <Link key={f.ruta} href={f.ruta} aria-current={activa === f.ruta ? "page" : undefined}>{f.titulo}</Link>)}
      {!municipio && categorias.map(c => <Link key={c.slug} href={`/agenda/categoria/${c.slug}`} aria-current={activa === `/agenda/categoria/${c.slug}` ? "page" : undefined}>{c.nombre}</Link>)}
    </nav>
    {activa === "/agenda" && <Promociones ubicacion="AGENDA" contenedor={false}/>}
    {datos.elementos.length ? <>
      <p className="agenda-total" role="status">{datos.total === 1 ? "1 evento" : `${datos.total} eventos`}</p>
      <div className="agenda-lista">{datos.elementos.map(e => <TarjetaEvento key={e.id} evento={e} mostrarMunicipio={!municipio}/>)}</div>
      {datos.totalPaginas > 1 && <p className="agenda-total">Se muestran los {datos.elementos.length} más próximos.</p>}
    </> : <div className="empty-state"><h2>No hay eventos publicados para esta selección</h2>
      <p>Solo publicamos eventos con fuente comprobada (ayuntamientos, organizadores y entidades). Vuelve pronto o consulta la agenda completa.</p>
      {activa !== "/agenda" && <Link className="button" href="/agenda">Ver toda la agenda</Link>}</div>}
    <p className="agenda-nota">Fechas y horarios según la fuente indicada en cada evento. Confírmalos con la organización antes de desplazarte.
      ¿Falta algún evento? <Link className="text-link" href="/agenda/enviar">Propón un evento</Link>.</p>
  </div>;
}
