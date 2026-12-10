import { headers } from "next/headers";
import { registrarMetrica } from "@/lib/api";

const TIPOS = /^(VISTA_PAGINA|VISTA_COMERCIO|VISTA_EVENTO|VISTA_MUNICIPIO|BUSQUEDA|CLIC_LLAMAR|CLIC_WHATSAPP|CLIC_COMO_LLEGAR|CLIC_WEB|CLIC_INSCRIPCION|CLIC_COMPARTIR|IMPRESION_PROMOCION)$/;
const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const ORIGEN = /^(directo|whatsapp|facebook|instagram|qr|cartel|boletin|otro)$/;
const BOTS = /bot|crawl|spider|slurp|preview|facebookexternalhit|whatsapp|headless|lighthouse|pingdom|uptime|curl|wget|python|java\//i;

// Normaliza el evento a los campos admitidos; cualquier otro dato (texto libre, rutas, identificadores) se descarta.
function limpiar(d: unknown): Record<string, string | number> | null {
  if (!d || typeof d !== "object") return null;
  const e = d as Record<string, unknown>;
  if (typeof e.tipo !== "string" || !TIPOS.test(e.tipo)) return null;
  const r: Record<string, string | number> = { tipo: e.tipo };
  for (const k of ["comercioId", "eventoId", "campanaId"]) if (Number.isSafeInteger(e[k]) && (e[k] as number) > 0) r[k] = e[k] as number;
  for (const k of ["municipio", "categoria"]) if (typeof e[k] === "string" && (e[k] as string).length <= 120 && SLUG.test(e[k] as string)) r[k] = e[k] as string;
  if (typeof e.origen === "string" && ORIGEN.test(e.origen)) r.origen = e.origen;
  return r;
}

// Recibe la medición del navegador y la reenvía al backend con la IP solo para el límite de abuso (nunca se guarda).
// Ignora robots y peticiones de otros sitios. Fuera de producción y en la instancia del panel (las páginas públicas que abre el
// administrador desde el homelab) marca el tráfico como prueba, para que nunca cuente en informes ni rankings.
export async function POST(peticion: Request): Promise<Response> {
  const vacio = new Response(null, { status: 204, headers: { "Cache-Control": "no-store" } });
  const cabeceras = await headers();
  const sitio = cabeceras.get("sec-fetch-site");
  if (sitio && sitio !== "same-origin") return vacio;
  if (BOTS.test(cabeceras.get("user-agent") ?? "bot")) return vacio;
  const texto = await peticion.text();
  if (texto.length > 1024) return vacio;
  let datos: Record<string, string | number> | null = null;
  try { datos = limpiar(JSON.parse(texto)); } catch { return vacio; }
  if (!datos) return vacio;
  const ip = cabeceras.get("x-real-ip") ?? cabeceras.get("x-forwarded-for")?.split(",")[0]?.trim();
  const produccion = process.env.ADMIN_HABILITADO !== "true"
    && (process.env.VERCEL_ENV ? process.env.VERCEL_ENV === "production" : process.env.NODE_ENV === "production");
  await registrarMetrica(datos, ip && /^[0-9a-fA-F:.]{2,45}$/.test(ip) ? ip : undefined, !produccion).catch(() => undefined);
  return vacio;
}
