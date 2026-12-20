import { PaginaLanding, metadataLanding } from "@/components/carreras/PaginaLanding";
import { obtenerIndiceCarreras } from "@/lib/api";
import { leerPagina, type Landing } from "@/lib/carreras";
import { notFound } from "next/navigation";

export const dynamic = "force-dynamic";
type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };
const NACIONAL: Landing = { ruta: "/carreras", tipo: "nacional", ambito: "España", filtros: {}, migas: [{ nombre: "Carreras", ruta: "/carreras" }] };

export async function generateMetadata({ searchParams }: Props) {
  const pagina = leerPagina((await searchParams).pagina);
  if (!pagina) notFound();
  return metadataLanding(NACIONAL, pagina);
}

// Portada de la vertical: buscador y todas las próximas carreras verificadas, con enlaces a cada ámbito.
export default async function Carreras({ searchParams }: Props) {
  const pagina = leerPagina((await searchParams).pagina);
  if (!pagina) notFound();
  return <PaginaLanding landing={NACIONAL} indice={await obtenerIndiceCarreras()} pagina={pagina}/>;
}
