import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { PosibleDuplicado } from "@/lib/tipos-admin";

export const metadata = { title: "Posibles duplicados" };

// Parejas de fichas con el mismo nombre normalizado o teléfono en el mismo municipio, para fusionarlas a mano.
export default async function Duplicados() {
  const parejas = await peticionAdmin<PosibleDuplicado[]>("GET", "/comercios/duplicados");
  return <>
    <p><Link href="/admin/comercios">← Negocios</Link></p>
    <h1>Posibles duplicados</h1>
    <p className="admin-nota">Revisa cada pareja: si son el mismo negocio, abre el que sobra y usa «Fusionar en otro negocio» con el ID del que se conserva.</p>
    {parejas.length === 0 ? <p className="admin-vacio">No se han detectado posibles duplicados.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th>Motivo</th><th>Ficha A</th><th>Ficha B</th></tr></thead>
        <tbody>{parejas.map(p => <tr key={`${p.a.id}-${p.b.id}`}><td>{p.motivo}</td>
          <td><Link href={`/admin/comercios/${p.a.id}`}>{p.a.nombre}</Link> (ID {p.a.id}, {p.a.municipio})</td>
          <td><Link href={`/admin/comercios/${p.b.id}`}>{p.b.nombre}</Link> (ID {p.b.id}, {p.b.municipio})</td></tr>)}</tbody></table></div>}
  </>;
}
