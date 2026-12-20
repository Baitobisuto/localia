import { notFound } from "next/navigation";
import { PaginaLanding, metadataLanding } from "@/components/carreras/PaginaLanding";
import { obtenerIndiceCarreras } from "@/lib/api";
import { leerPagina, resolverLanding } from "@/lib/carreras";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ ruta: string[] }>; searchParams: Promise<Record<string, string | string[] | undefined>> };

// Resuelve la landing curada o responde 404 (rutas desconocidas, páginas inválidas).
async function cargar({ params, searchParams }: Props) {
  const [{ ruta }, q] = await Promise.all([params, searchParams]);
  const landing = resolverLanding(ruta, await obtenerIndiceCarreras());
  const pagina = leerPagina(q.pagina);
  if (!landing || !pagina) notFound();
  return { landing, pagina };
}

export async function generateMetadata(props: Props) {
  const { landing, pagina } = await cargar(props);
  return metadataLanding(landing, pagina);
}

// Landing de comunidad, provincia, municipio, disciplina, distancia o circuito.
export default async function LandingCarreras(props: Props) {
  const { landing, pagina } = await cargar(props);
  return <PaginaLanding landing={landing} indice={await obtenerIndiceCarreras()} pagina={pagina}/>;
}
