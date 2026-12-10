import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import { informeCsv, normalizarParametros } from "@/lib/informe-comercio";
import type { InformeComercio } from "@/lib/tipos-admin";

// Descarga el informe de un negocio en CSV. La autorización la aplica el backend con la sesión del panel.
export async function GET(peticion: Request, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,12}$/.test(id)) return new Response("No encontrado", { status: 404 });
  const p = normalizarParametros(Object.fromEntries(new URL(peticion.url).searchParams));
  let informe: InformeComercio;
  try { informe = await peticionAdmin<InformeComercio>("GET", `/analitica/comercios/${id}?${p.consulta}`); }
  catch (error) {
    if (error instanceof ErrorAdmin) return new Response(error.message, { status: error.estado, headers: { "Cache-Control": "no-store" } });
    throw error;
  }
  return new Response(informeCsv(informe), { headers: {
    "Content-Type": "text/csv; charset=utf-8", "Cache-Control": "no-store", "X-Robots-Tag": "noindex",
    "Content-Disposition": `attachment; filename="informe-${informe.slug.replace(/[^a-z0-9-]/g, "")}-${p.desde}-${p.hasta}.csv"`,
  } });
}
