import Link from "next/link";
import { MigasPan } from "@/components/MigasPan";
import { TarjetaPueblo } from "@/components/TarjetaPueblo";
import { crearMetadata } from "@/lib/seo";
import { obtenerPueblos, pueblosIndexable } from "@/lib/seo-local";

export const dynamic = "force-dynamic";

// Pueblos visibles con sus planes próximos y su guía; si la API falla, lista vacía (la página muestra un aviso).
const cargarPueblos = () => obtenerPueblos().catch(() => []);

// Se indexa con el mismo criterio que usa el sitemap (pueblosIndexable).
export async function generateMetadata() {
  const pueblos = await cargarPueblos();
  return crearMetadata("Pueblos del norte de Madrid: qué hacer en cada uno", "Planes, eventos y comercios de cada pueblo del norte de Madrid y la Sierra Norte, con los próximos planes de cada uno.",
    "/pueblos", pueblosIndexable(pueblos));
}

// Índice de pueblos: primero los que tienen planes próximos.
export default async function Pueblos() {
  const pueblos = await cargarPueblos();
  const conPlanes = pueblos.filter(p => p.proximos > 0), resto = pueblos.filter(p => p.proximos === 0);
  return <div className="container section">
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: "Pueblos", ruta: "/pueblos" }]}/>
    <span className="eyebrow">Pueblos</span>
    <h1>Qué hacer en cada pueblo del norte de Madrid</h1>
    <p className="lead">Elige un pueblo para ver sus próximos planes y, donde ya los tenemos, sus comercios y servicios.</p>
    {pueblos.length === 0 && <div className="empty-state" role="status"><h2>No se ha podido cargar la lista de pueblos</h2>
      <p>Inténtalo de nuevo en unos minutos o consulta todos los planes.</p><Link className="button" href="/agenda">Ver todos los planes</Link></div>}
    {conPlanes.length > 0 && <section className="seccion" aria-labelledby="con-planes"><h2 id="con-planes">Con planes próximos</h2>
      <div className="pueblos-rejilla">{conPlanes.map(p => <TarjetaPueblo key={p.slug} slug={p.slug} nombre={p.nombre} proximos={p.proximos} guia={p.guia}/>)}</div></section>}
    {resto.length > 0 && <section className="seccion" aria-labelledby="sin-planes"><h2 id="sin-planes">Más pueblos</h2>
      <p>Ahora mismo no tienen planes publicados. <Link className="text-link" href="/agenda/enviar">¿Conoces alguno? Propónlo</Link>.</p>
      <div className="pueblos-rejilla">{resto.map(p => <TarjetaPueblo key={p.slug} slug={p.slug} nombre={p.nombre} proximos={0} guia={p.guia}/>)}</div></section>}
  </div>;
}
