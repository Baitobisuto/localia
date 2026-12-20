import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import { buscarMunicipiosOficiales } from "@/lib/api";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { altaMunicipioOficial } from "./acciones";

export const metadata = { title: "Carreras: cobertura" };

type Conteo = { clave: string; nombre: string; proximas: number; revisadas: number; conDistancia: number };
type Pendiente = { eventoId: number; titulo: string; municipio: string; fecha: string; motivo: string };
type Fuente = { id: number; nombre: string; url: string; ambito: string | null; activa: boolean; ingestaHabilitada: boolean;
  ultimaEjecucion: string | null; ultimoResultado: string | null; erroresConsecutivos: number; estado: string };
type Informe = { generado: string; proximas: number; revisadas: number; detectadas: number; conDistancia: number; porComunidad: Conteo[];
  porProvincia: Conteo[]; porMunicipio: Conteo[]; porDisciplina: Record<string, number>; porDistancia: Record<string, number>;
  municipiosOficiales: number; municipiosConCarreras: number; revalidar: Pendiente[]; posiblesDuplicados: Pendiente[]; fuentes: Fuente[]; advertencia: string };

function Tabla({ titulo, filas }: { titulo: string; filas: Conteo[] }) {
  return <section><h2>{titulo}</h2>{filas.length === 0 ? <p>Sin carreras próximas.</p> :
    <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th scope="col">Ámbito</th><th scope="col">Próximas</th><th scope="col">Revisadas</th><th scope="col">Con distancia</th></tr></thead>
      <tbody>{filas.map(f => <tr key={f.clave}><th scope="row">{f.nombre}</th><td>{f.proximas}</td><td>{f.revisadas}</td><td>{f.conDistancia}</td></tr>)}</tbody></table></div>}</section>;
}

function Lista({ titulo, filas, vacio }: { titulo: string; filas: Pendiente[]; vacio: string }) {
  return <section><h2>{titulo}</h2>{filas.length === 0 ? <p>{vacio}</p> : <ul>{filas.map((p, i) =>
    <li key={`${p.eventoId}-${i}`}><Link href={`/admin/eventos/${p.eventoId}/carrera`}>{p.titulo}</Link> · {p.municipio} · {p.fecha} — {p.motivo}</li>)}</ul>}</section>;
}

// Cobertura real de carreras (sin extrapolar), fichas por revalidar, posibles duplicados, salud de las fuentes de
// carreras y alta guiada de municipios oficiales del INE.
export default async function CoberturaCarreras({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  const informe = await peticionAdmin<Informe>("GET", "/carreras/cobertura");
  const q = ((await searchParams).q ?? "").trim().slice(0, 80);
  const oficiales = q.length >= 2 ? await buscarMunicipiosOficiales(q).catch(() => []) : [];
  return <>
    <h1>Carreras: cobertura</h1>
    <p className="admin-nota" role="note">{informe.advertencia}</p>
    <p>{informe.proximas} carreras próximas: {informe.revisadas} con datos revisados y {informe.detectadas} detectadas por el título; {informe.conDistancia} con
      distancia publicada. Municipios con carreras: {informe.municipiosConCarreras} de {informe.municipiosOficiales} oficiales.</p>
    <Tabla titulo="Por comunidad" filas={informe.porComunidad}/>
    <Tabla titulo="Por provincia" filas={informe.porProvincia}/>
    <Tabla titulo="Por municipio" filas={informe.porMunicipio}/>
    <section><h2>Por tipo y distancia</h2>
      <p>{Object.entries(informe.porDisciplina).map(([k, v]) => `${k === "SIN_TIPO_PUBLICADO" ? "Sin tipo publicado" : k.toLowerCase()}: ${v}`).join(" · ") || "—"}</p>
      <p>{Object.entries(informe.porDistancia).map(([k, v]) => `${k}: ${v}`).join(" · ") || "—"}</p></section>
    <Lista titulo="Por revisar o revalidar" filas={informe.revalidar} vacio="Nada pendiente."/>
    <Lista titulo="Posibles duplicados (mismo municipio y día, títulos parecidos)" filas={informe.posiblesDuplicados} vacio="Sin posibles duplicados."/>
    <section><h2>Fuentes de carreras</h2>
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th scope="col">Fuente</th><th scope="col">Ámbito</th><th scope="col">Estado</th><th scope="col">Última ejecución</th></tr></thead>
        <tbody>{informe.fuentes.map(f => <tr key={f.id}><th scope="row"><a href={f.url} target="_blank" rel="noopener noreferrer">{f.nombre}</a></th>
          <td>{f.ambito ?? "—"}</td><td>{f.estado.toLowerCase().replaceAll("_", " ")}{f.erroresConsecutivos > 0 && ` (${f.erroresConsecutivos} errores seguidos)`}</td>
          <td>{f.ultimaEjecucion ? new Date(f.ultimaEjecucion).toLocaleString("es-ES", { timeZone: "Europe/Madrid" }) : "nunca"}</td></tr>)}</tbody></table></div></section>
    <section aria-labelledby="t-ine"><h2 id="t-ine">Alta guiada de un municipio oficial (INE)</h2>
      <form method="get" className="admin-form"><div className="admin-campo"><label htmlFor="q">Buscar población</label>
        <input id="q" name="q" type="search" defaultValue={q} minLength={2} maxLength={80}/></div><button className="button button-pequeno" type="submit">Buscar</button></form>
      {q && (oficiales.length === 0 ? <p>Sin resultados para «{q}».</p> : <ul>{oficiales.map(m => <li key={m.codigoIne}>{m.nombre} ({m.provincia}, {m.comunidad}) · INE {m.codigoIne}
        {m.slugPublicado ? <> · ya existe: <Link href="/admin/municipios">{m.slugPublicado}</Link></> :
          <FormularioAdmin accion={altaMunicipioOficial} boton="Dar de alta (inactivo)" className="admin-acciones"><input type="hidden" name="codigoIne" value={m.codigoIne}/></FormularioAdmin>}</li>)}</ul>)}
    </section>
  </>;
}
