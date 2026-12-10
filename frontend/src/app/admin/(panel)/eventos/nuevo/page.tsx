import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { CategoriaEventoAdmin, MunicipioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { CamposEvento } from "../CamposEvento";
import { crearEvento } from "../acciones";

export const metadata = { title: "Añadir evento" };

// Alta de un evento como borrador.
export default async function NuevoEvento() {
  const [municipios, categorias] = await Promise.all([peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaEventoAdmin[]>("GET", "/eventos/categorias")]);
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  return <>
    <p><Link href="/admin/eventos">← Agenda</Link></p>
    <h1>Añadir evento</h1>
    <p className="admin-nota">Se guarda como borrador. Para publicarlo necesitas la fuente y la fecha en que la consultaste. No inventes horarios ni precios: si no constan, déjalos vacíos.</p>
    <FormularioAdmin accion={crearEvento} boton="Crear borrador"><CamposEvento municipios={municipios} categorias={categorias} hoy={hoy}/></FormularioAdmin>
  </>;
}
