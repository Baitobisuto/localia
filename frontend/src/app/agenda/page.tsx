import { ListadoAgenda, UMBRAL_INDEXACION_AGENDA } from "@/components/ListadoAgenda";
import { obtenerEventos } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Se indexa solo con contenido suficiente.
export async function generateMetadata() {
  const { total } = await obtenerEventos("proximos");
  return crearMetadata("Agenda de eventos en la Sierra Norte y el norte de Madrid", "Fiestas, conciertos, mercados, rutas y actividades en los pueblos del norte de Madrid, con fecha, lugar y fuente de cada evento.", "/agenda", total >= UMBRAL_INDEXACION_AGENDA);
}

// Próximos eventos de todos los municipios visibles.
export default function Agenda() {
  return <ListadoAgenda titulo="Agenda del norte de Madrid" intro="Qué hacer en los pueblos de la zona: eventos publicados con su fuente, del más próximo al más lejano." ruta="/agenda" activa="/agenda"/>;
}
