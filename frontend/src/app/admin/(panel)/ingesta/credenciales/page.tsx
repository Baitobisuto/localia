import { peticionAdmin } from "@/lib/api-admin";
import type { CredencialIngesta } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { crearCredencial, revocarCredencial } from "../acciones";
import { Subnavegacion } from "../Subnavegacion";

export const metadata = { title: "Credenciales de ingesta" };
const fecha = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });
const AMBITOS = [["EJECUTAR", "Ejecutar fuentes"], ["CANDIDATOS", "Enviar candidatos"], ["LEER_INFORMES", "Leer informes"]] as const;

// Credenciales de ámbito restringido para n8n: nunca dan acceso al panel ni a datos personales.
export default async function Credenciales() {
  const lista = await peticionAdmin<CredencialIngesta[]>("GET", "/credenciales-ingesta");
  return <>
    <h1>Credenciales de ingesta</h1>
    <Subnavegacion activa="/admin/ingesta/credenciales"/>
    <p>Crea una credencial por flujo de n8n con solo los ámbitos que necesita. El token se muestra una única vez; guárdalo en las credenciales de n8n.</p>
    {lista.length === 0 ? <p className="admin-vacio">No hay credenciales.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th>Nombre</th><th>Ámbitos</th><th>Último uso</th><th>Estado</th></tr></thead>
        <tbody>{lista.map(c => <tr key={c.id}><td>{c.nombre}</td><td>{c.ambitos.join(", ")}</td><td>{c.ultimoUso ? fecha.format(new Date(c.ultimoUso)) : "nunca"}</td>
          <td>{c.activa ? <FormularioAdmin className="admin-acciones" accion={revocarCredencial.bind(null, c.id)} boton="Revocar" peligro
            confirmar={`¿Revocar la credencial «${c.nombre}»? Los flujos que la usen dejarán de funcionar.`}/> : <span className="admin-etiqueta admin-etiqueta-neutra">revocada</span>}</td>
        </tr>)}</tbody></table></div>}
    <h2>Nueva credencial</h2>
    <FormularioAdmin accion={crearCredencial} boton="Crear credencial">
      <div className="admin-campo"><label htmlFor="nombre">Nombre</label><input id="nombre" name="nombre" required maxLength={80} placeholder="n8n-ingesta-diaria"/></div>
      <fieldset><legend>Ámbitos</legend>{AMBITOS.map(([v, t]) => <label className="admin-check" key={v}><input type="checkbox" name={v}/> {t}</label>)}</fieldset>
    </FormularioAdmin>
  </>;
}
