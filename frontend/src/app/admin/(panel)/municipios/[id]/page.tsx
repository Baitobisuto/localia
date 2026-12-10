import Link from "next/link";
import { notFound } from "next/navigation";
import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import type { MunicipioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { CamposMunicipio } from "../CamposMunicipio";
import { actualizarMunicipio } from "../acciones";

export const metadata = { title: "Editar municipio" };

// Edición de un municipio.
export default async function EditarMunicipio({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,12}$/.test(id)) notFound();
  let m: MunicipioAdmin;
  try { m = await peticionAdmin<MunicipioAdmin>("GET", `/municipios/${id}`); }
  catch (error) { if (error instanceof ErrorAdmin && error.estado === 404) notFound(); throw error; }
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  return <>
    <p><Link href="/admin/municipios">← Municipios</Link></p>
    <h1>{m.nombre}</h1>
    <p>{m.comercios} negocios ({m.comerciosPublicados} publicados). <Link href={`/admin/comercios?municipioId=${m.id}`}>Ver negocios</Link></p>
    <FormularioAdmin accion={actualizarMunicipio.bind(null, m.id)} boton="Guardar municipio"><CamposMunicipio m={m} hoy={hoy}/></FormularioAdmin>
  </>;
}
