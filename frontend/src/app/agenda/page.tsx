import { ListadoAgenda, UMBRAL_INDEXACION_AGENDA } from "@/components/ListadoAgenda";
import { obtenerEventos } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Se indexa solo con contenido suficiente.
export async function generateMetadata() {
  const { total } = await obtenerEventos("proximos");
  return crearMetadata("Planes y eventos en la Sierra Norte y el norte de Madrid", "Qué hacer en los pueblos del norte de Madrid: fiestas, conciertos, mercados, rutas y actividades, con fecha, lugar y enlace a la fuente de cada plan.", "/agenda", total >= UMBRAL_INDEXACION_AGENDA);
}

// Próximos eventos de todos los municipios visibles.
export default function Agenda() {
  return <ListadoAgenda titulo="Planes y eventos en el norte de Madrid" intro="Qué hacer en los pueblos de la zona, del plan más próximo al más lejano." ruta="/agenda" activa="/agenda"/>;
}
