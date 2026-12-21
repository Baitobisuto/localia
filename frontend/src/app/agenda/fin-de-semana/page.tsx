import { ListadoAgenda } from "@/components/ListadoAgenda";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";

// Landing permanente: siempre indexable, también las semanas sin planes (muestra planes recientes y alternativas).
export function generateMetadata() {
  return crearMetadata("Qué hacer este fin de semana en el norte de Madrid", "Planes de viernes a domingo en los pueblos del norte de Madrid: fiestas, conciertos, mercados y rutas.", "/agenda/fin-de-semana");
}

// Eventos de viernes a domingo.
export default function AgendaFinDeSemana() {
  return <ListadoAgenda titulo="Planes para este fin de semana" intro="De viernes a domingo en los pueblos del norte de Madrid." ruta="/agenda/fin-de-semana" periodo="fin-de-semana" activa="/agenda/fin-de-semana"/>;
}
