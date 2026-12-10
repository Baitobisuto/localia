import Link from "next/link";
import { connection } from "next/server";
import { obtenerCatalogoLocal } from "@/lib/seo-local";

const PREFERIDAS = ["restauracion", "motor", "hogar-y-reparaciones", "salud"];

// Enlaza en el pie hasta cuatro categorías con landing publicada (nunca URLs de filtro ni páginas 404). Si la API falla
// o se trata de la instancia del panel, no pinta nada y el resto de la página sigue funcionando. connection() hace
// explícito que se resuelve en cada petición, nunca con datos del momento del build.
export async function PieCategorias() {
  if (process.env.ADMIN_HABILITADO === "true") return null;
  await connection();
  let landings: Awaited<ReturnType<typeof obtenerCatalogoLocal>>["landings"] = [];
  try { landings = (await obtenerCatalogoLocal()).landings; } catch { return null; }
  const orden = (slug: string) => { const i = PREFERIDAS.indexOf(slug); return i === -1 ? PREFERIDAS.length : i; };
  const elegidas = [...landings].sort((a, b) => orden(a.categoria.slug) - orden(b.categoria.slug)).slice(0, 4);
  if (!elegidas.length) return null;
  return <nav aria-labelledby="pie-categorias"><h2 id="pie-categorias">Categorías</h2>
    <ul>{elegidas.map(l => <li key={l.ruta}><Link href={l.ruta}>{l.titulo}</Link></li>)}</ul></nav>;
}
