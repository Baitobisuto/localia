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

// Cuerpo común de las páginas de planes y eventos: migas, filtros rápidos, resultados y estado vacío. Las migas solo
// enlazan la guía municipal si está publicada (si no, sería un 404); la agenda municipal enlaza a la regional y a Pueblos.
export async function ListadoAgenda({ titulo, intro, ruta, periodo = "proximos", municipio, categoria = "", gratis = false, activa }: Props) {
  const [datos, categorias, conGuia] = await Promise.all([obtenerEventos(periodo, municipio?.slug ?? "", categoria, gratis), obtenerCategoriasEvento(),
    municipio ? tieneGuiaMunicipal(municipio.slug).catch(() => false) : false]);
  const base = municipio ? `/${municipio.slug}/agenda` : "/agenda";
  const filtros = municipio ? [{ ruta: base, titulo: "Próximos" }, { ruta: "/agenda", titulo: "Toda la zona" }, { ruta: "/pueblos", titulo: "Otros pueblos" }] : [
    { ruta: "/agenda", titulo: "Próximos" }, { ruta: "/agenda/hoy", titulo: "Hoy" },
    { ruta: "/agenda/fin-de-semana", titulo: "Este fin de semana" }, { ruta: "/agenda/gratis", titulo: "Gratis" }];
  return <div className="container section agenda">
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, ...(municipio && conGuia ? [{ nombre: municipio.nombre, ruta: `/${municipio.slug}` }] : []),
      { nombre: "Planes y eventos", ruta: base }, ...(ruta !== base ? [{ nombre: titulo, ruta }] : [])]}/>
    <span className="eyebrow">Planes y eventos</span>
    <h1>{titulo}</h1>
    <p className="lead">{intro}</p>
    <nav className="agenda-filtros" aria-label="Filtrar la agenda">
      {filtros.map(f => <Link key={f.ruta} href={f.ruta} aria-current={activa === f.ruta ? "page" : undefined}>{f.titulo}</Link>)}
      {!municipio && categorias.map(c => <Link key={c.slug} href={`/agenda/categoria/${c.slug}`} aria-current={activa === `/agenda/categoria/${c.slug}` ? "page" : undefined}>{c.nombre}</Link>)}
    </nav>
    {activa === "/agenda" && <Promociones ubicacion="AGENDA" contenedor={false}/>}
    {datos.elementos.length ? <>
      <p className="agenda-total" role="status">{datos.total === 1 ? "1 plan" : `${datos.total} planes`}</p>
      <div className="agenda-lista">{datos.elementos.map(e => <TarjetaEvento key={e.id} evento={e} mostrarMunicipio={!municipio}/>)}</div>
      {datos.totalPaginas > 1 && <p className="agenda-total">Se muestran los {datos.elementos.length} más próximos.</p>}
    </> : <div className="empty-state"><h2>No hay planes para estas fechas</h2>
      <p>Vuelve pronto: la agenda se actualiza cada día.</p>
      {activa !== "/agenda" && <Link className="button" href="/agenda">Ver todos los planes</Link>}</div>}
    <p className="agenda-nota">Confirma fechas y horarios con la organización antes de ir. ¿Falta algún plan? <Link className="text-link" href="/agenda/enviar">Propón un plan</Link>.</p>
  </div>;
}
