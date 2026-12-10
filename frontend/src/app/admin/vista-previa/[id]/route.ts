import { cookies } from "next/headers";
import { apiUrl } from "@/lib/api";
import { COOKIE_SESION, adminHabilitado } from "@/lib/api-admin";

// Vista previa privada de una foto subida (incluidas las pendientes): reenvía la sesión del panel al backend, que autoriza.
export async function GET(_peticion: Request, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const token = (await cookies()).get(COOKIE_SESION)?.value;
  if (!adminHabilitado() || !token || !/^\d{1,12}$/.test(id)) return new Response(null, { status: 404 });
  try {
    const respuesta = await fetch(`${apiUrl}/admin/imagenes-subidas/${id}/vista`, { cache: "no-store", headers: { Authorization: `Bearer ${token}` }, signal: AbortSignal.timeout(15000) });
    if (!respuesta.ok) return new Response(null, { status: respuesta.status === 401 ? 401 : 404 });
    return new Response(await respuesta.arrayBuffer(), { headers: { "Content-Type": "image/webp", "Cache-Control": "private, no-store", "X-Robots-Tag": "noindex" } });
  } catch {
    return new Response(null, { status: 503 });
  }
}
