import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { MunicipioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { guardarFuente } from "../../acciones";
import { Subnavegacion } from "../../Subnavegacion";
import { CamposFuente } from "../CamposFuente";

export const metadata = { title: "Nueva fuente de eventos" };

// Alta de una fuente. Se crea sin ingesta salvo que se habilite y cumpla la regla del backend; al guardar lleva a su ficha.
export default async function NuevaFuente() {
  const municipios = await peticionAdmin<MunicipioAdmin[]>("GET", "/municipios");
  return <>
    <p className="admin-migas"><Link href="/admin/ingesta/fuentes">← Fuentes</Link></p>
    <h1>Nueva fuente de eventos</h1>
    <Subnavegacion activa="/admin/ingesta/fuentes"/>
    <p className="admin-nota">Revisa antes las condiciones de uso y robots.txt de la web. Un sitio accesible no implica permiso para extraer o reutilizar su contenido.</p>
    <FormularioAdmin accion={guardarFuente.bind(null, null)} boton="Crear fuente"><CamposFuente municipios={municipios}/></FormularioAdmin>
  </>;
}
