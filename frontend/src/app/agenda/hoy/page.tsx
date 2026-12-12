import { ListadoAgenda } from "@/components/ListadoAgenda";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";
// Cambia cada día: nunca se indexa.
export const metadata = crearMetadata("Qué hacer hoy en el norte de Madrid", "Eventos de hoy en los pueblos del norte de Madrid.", "/agenda/hoy", false);

// Eventos en curso o que empiezan hoy.
export default function AgendaHoy() {
  return <ListadoAgenda titulo="Qué hacer hoy" intro="Planes de hoy y los que siguen en curso." ruta="/agenda/hoy" periodo="hoy" activa="/agenda/hoy"/>;
}
