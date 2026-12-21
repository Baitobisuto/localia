import { notFound } from "next/navigation";
import { ListadoAgenda } from "@/components/ListadoAgenda";
import { obtenerMunicipios } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ municipioSlug: string }> };

// Solo municipios visibles; cualquier otro valor es 404.
async function cargarMunicipio(slug: string) {
  const municipio = (await obtenerMunicipios()).find(m => m.slug === slug);
  if (!municipio) notFound();
  return municipio;
}

// La agenda de cada municipio visible es una landing permanente: siempre indexable y en el sitemap, sin alternar noindex
// según el número de planes (en los periodos sin planes muestra los recientes, los pueblos cercanos y cómo proponer uno).
export async function generateMetadata({ params }: Props) {
  const municipio = await cargarMunicipio((await params).municipioSlug);
  return crearMetadata(`Qué hacer en ${municipio.nombre}: planes y eventos`, `Agenda de ${municipio.nombre} (Madrid): próximas fiestas, mercados, cultura y actividades, con fecha, lugar y enlace a la fuente.`, `/${municipio.slug}/agenda`);
}

// Próximos eventos de un municipio.
export default async function AgendaMunicipio({ params }: Props) {
  const municipio = await cargarMunicipio((await params).municipioSlug);
  return <ListadoAgenda titulo={`Qué hacer en ${municipio.nombre}`} intro={`Próximos planes y eventos en ${municipio.nombre}.`}
    ruta={`/${municipio.slug}/agenda`} municipio={municipio} activa={`/${municipio.slug}/agenda`}/>;
}
