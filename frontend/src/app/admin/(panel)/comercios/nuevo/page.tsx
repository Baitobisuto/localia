import { peticionAdmin } from "@/lib/api-admin";
import type { CategoriaAdmin, MunicipioAdmin, SolicitudComercioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { CamposComercio, CamposFuente } from "../CamposComercio";
import { crearComercio } from "../acciones";

export const metadata = { title: "Añadir negocio" };

// Alta de una ficha; desde una solicitud se rellenan sus datos y se marca como aprobada al guardar.
export default async function NuevoComercio({ searchParams }: { searchParams: Promise<{ solicitud?: string }> }) {
  const { solicitud } = await searchParams;
  const [municipios, categorias] = await Promise.all([peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaAdmin[]>("GET", "/categorias")]);
  const origen = /^\d{1,12}$/.test(solicitud ?? "") ? await peticionAdmin<SolicitudComercioAdmin>("GET", `/solicitudes/comercio/${solicitud}`) : undefined;
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  const borrador = origen ? { nombre: origen.nombreNegocio, descripcion: origen.descripcion, direccion: origen.direccion, telefono: origen.telefono, web: origen.web,
    instagram: origen.instagram } : undefined;
  return <>
    <h1>Añadir negocio</h1>
    {origen && <p className="admin-aviso">Datos precargados de la solicitud #{origen.id} ({origen.nombreNegocio}). Compruébalos con una fuente antes de publicar.</p>}
    <p className="admin-nota">Los datos desconocidos se dejan vacíos. Nunca inventes horarios, teléfonos ni descripciones.</p>
    <FormularioAdmin accion={crearComercio} boton="Crear negocio">
      {origen && <input type="hidden" name="solicitudId" value={origen.id}/>}
      <CamposComercio c={borrador} municipios={municipios} categorias={categorias} hoy={hoy}/>
      <CamposFuente obligatoria/>
    </FormularioAdmin>
  </>;
}
