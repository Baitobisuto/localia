import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { MunicipioAdmin } from "@/lib/tipos-admin";

export const metadata = { title: "Municipios" };

// Municipios con su visibilidad y número de negocios.
export default async function Municipios() {
  const municipios = await peticionAdmin<MunicipioAdmin[]>("GET", "/municipios");
  return <>
    <h1>Municipios</h1>
    <p className="admin-acciones"><Link className="button" href="/admin/municipios/nuevo">Añadir municipio</Link></p>
    <p className="admin-nota">Un municipio inactivo no aparece en la web. Actívalo cuando tenga contenido suficiente.</p>
    <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th>Municipio</th><th>Estado</th><th>Negocios</th><th>Publicados</th></tr></thead>
      <tbody>{municipios.map(m => <tr key={m.id}><td><Link href={`/admin/municipios/${m.id}`}>{m.nombre}</Link></td>
        <td><span className={`admin-etiqueta ${m.activo ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{m.activo ? "Visible" : "Inactivo"}</span></td>
        <td>{m.comercios}</td><td>{m.comerciosPublicados}</td></tr>)}</tbody></table></div>
  </>;
}
