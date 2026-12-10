import { ErrorApi, obtenerEvento } from "@/lib/api";
import { crearIcs } from "@/lib/agenda";

const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

// Descarga iCalendar de un evento publicado (también si está cancelado, para que el calendario lo refleje).
export async function GET(_peticion: Request, { params }: { params: Promise<{ municipioSlug: string; eventoSlug: string }> }) {
  const { municipioSlug, eventoSlug } = await params;
  if (!SLUG.test(municipioSlug) || !SLUG.test(eventoSlug) || eventoSlug.length > 180 || municipioSlug.length > 120) return new Response("No encontrado", { status: 404 });
  try {
    const evento = await obtenerEvento(municipioSlug, eventoSlug);
    return new Response(crearIcs(evento), { headers: {
      "Content-Type": "text/calendar; charset=utf-8", "Content-Disposition": `attachment; filename="${evento.slug}.ics"`,
      "Cache-Control": "public, max-age=300", "X-Robots-Tag": "noindex" } });
  } catch (error) {
    if (error instanceof ErrorApi && error.estado === 404) return new Response("No encontrado", { status: 404 });
    return new Response("Servicio no disponible", { status: 503 });
  }
}
