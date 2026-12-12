import { ListadoAgenda, UMBRAL_INDEXACION_AGENDA } from "@/components/ListadoAgenda";
import { obtenerEventos } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Se indexa solo con contenido suficiente.
export async function generateMetadata() {
  const { total } = await obtenerEventos("fin-de-semana");
  return crearMetadata("Qué hacer este fin de semana en el norte de Madrid", "Planes de viernes a domingo en los pueblos del norte de Madrid: fiestas, conciertos, mercados y rutas.", "/agenda/fin-de-semana", total >= UMBRAL_INDEXACION_AGENDA);
}

// Eventos de viernes a domingo.
export default function AgendaFinDeSemana() {
  return <ListadoAgenda titulo="Planes para este fin de semana" intro="De viernes a domingo en los pueblos del norte de Madrid." ruta="/agenda/fin-de-semana" periodo="fin-de-semana" activa="/agenda/fin-de-semana"/>;
}
