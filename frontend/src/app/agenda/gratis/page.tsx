import { ListadoAgenda } from "@/components/ListadoAgenda";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Landing permanente enlazada desde la navegación: siempre indexable, con contenido útil aunque no haya planes gratis.
export function generateMetadata() {
  return crearMetadata("Planes gratis en el norte de Madrid", "Eventos de entrada libre en los pueblos del norte de Madrid, según su organización.", "/agenda/gratis");
}

// Solo eventos que la fuente declara gratuitos.
export default function AgendaGratis() {
  return <ListadoAgenda titulo="Planes gratis" intro="Eventos que su organización anuncia como gratuitos." ruta="/agenda/gratis" gratis activa="/agenda/gratis"/>;
}
