import { notFound } from "next/navigation";
import { ListadoAgenda, UMBRAL_INDEXACION_AGENDA } from "@/components/ListadoAgenda";
import { obtenerEventos, obtenerMunicipios } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ municipioSlug: string }> };

// Solo municipios visibles; cualquier otro valor es 404.
async function cargarMunicipio(slug: string) {
  const municipio = (await obtenerMunicipios()).find(m => m.slug === slug);
  if (!municipio) notFound();
  return municipio;
}

// La agenda municipal se indexa con al menos tres eventos próximos.
export async function generateMetadata({ params }: Props) {
  const municipio = await cargarMunicipio((await params).municipioSlug);
  const { total } = await obtenerEventos("proximos", municipio.slug);
  return crearMetadata(`Agenda de ${municipio.nombre}: fiestas y eventos`, `Próximos eventos en ${municipio.nombre} (Madrid): fiestas, cultura, mercados y actividades con fecha, lugar y fuente.`, `/${municipio.slug}/agenda`, total >= UMBRAL_INDEXACION_AGENDA);
}

// Próximos eventos de un municipio.
export default async function AgendaMunicipio({ params }: Props) {
  const municipio = await cargarMunicipio((await params).municipioSlug);
  return <ListadoAgenda titulo={`Agenda de ${municipio.nombre}`} intro={`Próximos eventos en ${municipio.nombre}, con la fuente de cada uno.`}
    ruta={`/${municipio.slug}/agenda`} municipio={municipio} activa={`/${municipio.slug}/agenda`}/>;
}
