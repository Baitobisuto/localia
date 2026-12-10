import Link from "next/link";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { CamposMunicipio } from "../CamposMunicipio";
import { crearMunicipio } from "../acciones";

export const metadata = { title: "Añadir municipio" };

// Alta de un municipio, inactivo por defecto.
export default function NuevoMunicipio() {
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  return <>
    <p><Link href="/admin/municipios">← Municipios</Link></p>
    <h1>Añadir municipio</h1>
    <FormularioAdmin accion={crearMunicipio} boton="Crear municipio"><CamposMunicipio hoy={hoy}/></FormularioAdmin>
  </>;
}
