import { ListadoAgenda, UMBRAL_INDEXACION_AGENDA } from "@/components/ListadoAgenda";
import { obtenerEventos } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Se indexa solo con contenido suficiente.
export async function generateMetadata() {
  const { total } = await obtenerEventos("proximos", "", "", true);
  return crearMetadata("Planes gratis en el norte de Madrid", "Eventos de entrada libre en los pueblos del norte de Madrid, según su organización.", "/agenda/gratis", total >= UMBRAL_INDEXACION_AGENDA);
}

// Solo eventos que la fuente declara gratuitos.
export default function AgendaGratis() {
  return <ListadoAgenda titulo="Planes gratis" intro="Eventos que su organización anuncia como gratuitos." ruta="/agenda/gratis" gratis activa="/agenda/gratis"/>;
}
