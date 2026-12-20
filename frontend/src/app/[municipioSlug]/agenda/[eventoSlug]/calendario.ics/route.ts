import { ErrorApi, obtenerCarrera, obtenerEvento } from "@/lib/api";
import { crearIcs } from "@/lib/agenda";
import { crearIcsCarrera } from "@/lib/carreras";

const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const CABECERAS = { "Content-Type": "text/calendar; charset=utf-8", "Cache-Control": "public, max-age=300", "X-Robots-Tag": "noindex" };

// Descarga iCalendar de un evento publicado (también si está cancelado, para que el calendario lo refleje). Con
// ?recorrido={id} genera el de ese recorrido de la carrera (su hora de salida y su zona horaria) y con &avisos=1 añade
// avisos 7 días y 1 día antes.
export async function GET(peticion: Request, { params }: { params: Promise<{ municipioSlug: string; eventoSlug: string }> }) {
  const { municipioSlug, eventoSlug } = await params;
  if (!SLUG.test(municipioSlug) || !SLUG.test(eventoSlug) || eventoSlug.length > 180 || municipioSlug.length > 120) return new Response("No encontrado", { status: 404 });
  const consulta = new URL(peticion.url).searchParams;
  const recorrido = consulta.get("recorrido");
  if (recorrido !== null && !/^\d{1,12}$/.test(recorrido)) return new Response("No encontrado", { status: 404 });
  try {
    if (recorrido !== null) {
      const carrera = await obtenerCarrera(municipioSlug, eventoSlug);
      const r = carrera?.recorridos.find(x => x.id === Number(recorrido));
      if (!carrera || !r) return new Response("No encontrado", { status: 404 });
      return new Response(crearIcsCarrera(carrera, r, { avisos: consulta.get("avisos") === "1" }), { headers: {
        ...CABECERAS, "Content-Disposition": `attachment; filename="${carrera.slug}-${r.id}.ics"` } });
    }
    const evento = await obtenerEvento(municipioSlug, eventoSlug);
    return new Response(crearIcs(evento), { headers: { ...CABECERAS, "Content-Disposition": `attachment; filename="${evento.slug}.ics"` } });
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 404) return new Response("No encontrado", { status: 404 });
    return new Response("Servicio no disponible", { status: 503 });
  }
}
