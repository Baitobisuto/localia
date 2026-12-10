import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { MunicipioAdmin } from "@/lib/tipos-admin";

export const metadata = { title: "Municipios" };

// Municipios con su visibilidad y número de negocios.
export default async function Municipios() {
  const municipios = await peticionAdmin<MunicipioAdmin[]>("GET", "/municipios");
  return <>
    <h1>Municipios</h1>
    <p className="admin-acciones"><Link className="button button-pequeno" href="/admin/municipios/nuevo">Añadir municipio</Link></p>
    <p className="admin-nota">Un municipio inactivo no aparece en la web. Actívalo cuando tenga contenido suficiente.</p>
    <div className="admin-tabla-envoltorio"><table className="admin-tabla admin-tabla-adaptable"><thead><tr><th scope="col">Municipio</th><th scope="col">Estado</th><th scope="col" className="admin-num">Negocios</th><th scope="col" className="admin-num">Publicados</th></tr></thead>
      <tbody>{municipios.map(m => <tr key={m.id}><td data-etiqueta="Municipio"><Link href={`/admin/municipios/${m.id}`}>{m.nombre}</Link></td>
        <td data-etiqueta="Estado"><span className={`admin-etiqueta ${m.activo ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{m.activo ? "Visible" : "Inactivo"}</span></td>
        <td data-etiqueta="Negocios" className="admin-num">{m.comercios}</td><td data-etiqueta="Publicados" className="admin-num">{m.comerciosPublicados}</td></tr>)}</tbody></table></div>
  </>;
}
