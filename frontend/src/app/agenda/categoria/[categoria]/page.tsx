import { notFound } from "next/navigation";
import { ListadoAgenda, UMBRAL_INDEXACION_AGENDA } from "@/components/ListadoAgenda";
import { obtenerCategoriasEvento, obtenerEventos } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ categoria: string }> };

// Busca la categoría entre las activas; cualquier otro valor es 404.
async function cargarCategoria(slug: string) {
  const categoria = (await obtenerCategoriasEvento()).find(c => c.slug === slug);
  if (!categoria) notFound();
  return categoria;
}

// Se indexa solo con contenido suficiente.
export async function generateMetadata({ params }: Props) {
  const categoria = await cargarCategoria((await params).categoria);
  const { total } = await obtenerEventos("proximos", "", categoria.slug);
  return crearMetadata(`${categoria.nombre} en el norte de Madrid`, `Próximos eventos de ${categoria.nombre.toLowerCase()} en los pueblos del norte de Madrid.`, `/agenda/categoria/${categoria.slug}`, total >= UMBRAL_INDEXACION_AGENDA);
}

// Próximos eventos de una categoría.
export default async function AgendaCategoria({ params }: Props) {
  const categoria = await cargarCategoria((await params).categoria);
  return <ListadoAgenda titulo={categoria.nombre} intro={`Próximos eventos de ${categoria.nombre.toLowerCase()} en la zona.`} ruta={`/agenda/categoria/${categoria.slug}`}
    categoria={categoria.slug} activa={`/agenda/categoria/${categoria.slug}`}/>;
}
