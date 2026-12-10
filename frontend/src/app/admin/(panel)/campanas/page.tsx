import { peticionAdmin } from "@/lib/api-admin";
import type { CampanaAdmin, CategoriaAdmin, ComercioFila, EventoFila, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { guardarCampana } from "./acciones";

export const metadata = { title: "Campañas" };
const TIPOS = [["EDITORIAL", "Editorial (recomendación propia)"], ["PROMOCION", "Promoción gratuita"], ["PATROCINADO", "Patrocinado (se etiqueta siempre así)"]] as const;
const UBICACIONES = [["INICIO", "Portada"], ["MUNICIPIO", "Página del municipio"], ["CATEGORIA", "Página de categoría"], ["AGENDA", "Agenda (solo eventos)"]] as const;

type Opciones = { comercios: ComercioFila[]; eventos: EventoFila[]; municipios: MunicipioAdmin[]; categorias: CategoriaAdmin[] };

// Campos de una campaña; sin importes, cobros ni contratos.
function CamposCampana({ c, o }: { c?: CampanaAdmin; o: Opciones }) {
  const id = c?.id ?? "nueva";
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  return <div className="admin-rejilla">
    <div className="admin-campo"><label htmlFor={`nombre${id}`}>Nombre interno</label><input id={`nombre${id}`} name="nombre" required maxLength={160} defaultValue={c?.nombre}/></div>
    <div className="admin-campo"><label htmlFor={`tipo${id}`}>Tipo</label><select id={`tipo${id}`} name="tipo" defaultValue={c?.tipo ?? "EDITORIAL"}>
      {TIPOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
    <div className="admin-campo"><label htmlFor={`objetivo${id}`}>Negocio o evento</label><select id={`objetivo${id}`} name="objetivo" required
      defaultValue={c?.comercioId ? `c:${c.comercioId}` : c?.eventoId ? `e:${c.eventoId}` : ""}>
      <option value="" disabled>Elige</option>
      <optgroup label="Negocios publicados">{o.comercios.map(x => <option key={x.id} value={`c:${x.id}`}>{x.nombre} ({x.municipio})</option>)}</optgroup>
      <optgroup label="Próximos eventos">{o.eventos.map(x => <option key={x.id} value={`e:${x.id}`}>{x.titulo} ({x.fechaInicio})</option>)}</optgroup>
      {c?.comercioId && !o.comercios.some(x => x.id === c.comercioId) && <option value={`c:${c.comercioId}`}>{c.comercio}</option>}
      {c?.eventoId && !o.eventos.some(x => x.id === c.eventoId) && <option value={`e:${c.eventoId}`}>{c.evento}</option>}
    </select></div>
    <div className="admin-campo"><label htmlFor={`ubicacion${id}`}>Ubicación</label><select id={`ubicacion${id}`} name="ubicacion" defaultValue={c?.ubicacion ?? "INICIO"}>
      {UBICACIONES.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
    <div className="admin-campo"><label htmlFor={`municipioId${id}`}>Municipio (ámbito)</label><select id={`municipioId${id}`} name="municipioId" defaultValue={c?.municipioId ?? ""}>
      <option value="">Todos</option>{o.municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
    <div className="admin-campo"><label htmlFor={`categoriaId${id}`}>Categoría (ámbito)</label><select id={`categoriaId${id}`} name="categoriaId" defaultValue={c?.categoriaId ?? ""}>
      <option value="">Todas</option>{o.categorias.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
    <div className="admin-campo"><label htmlFor={`prioridad${id}`}>Prioridad (0–100)</label><input id={`prioridad${id}`} name="prioridad" type="number" min={0} max={100} defaultValue={c?.prioridad ?? 50}/></div>
    <div className="admin-campo"><label htmlFor={`fechaInicio${id}`}>Desde</label><input id={`fechaInicio${id}`} name="fechaInicio" type="date" required defaultValue={c?.fechaInicio ?? hoy}/></div>
    <div className="admin-campo"><label htmlFor={`fechaFin${id}`}>Hasta (incluido)</label><input id={`fechaFin${id}`} name="fechaFin" type="date" required defaultValue={c?.fechaFin}/></div>
    <div className="admin-campo"><label htmlFor={`notas${id}`}>Notas internas</label><textarea id={`notas${id}`} name="notas" rows={2} maxLength={1000} defaultValue={c?.notas ?? ""}/></div>
    <label className="admin-check"><input type="checkbox" name="activa" defaultChecked={c?.activa ?? false}/> Activa (desmarca para pausarla)</label>
  </div>;
}

// Campañas de promoción sin cobro: posición, ámbito, fechas, prioridad y resultados medidos (solo tráfico de producción).
export default async function Campanas() {
  const [campanas, comercios, eventos, municipios, categorias] = await Promise.all([
    peticionAdmin<CampanaAdmin[]>("GET", "/campanas"),
    peticionAdmin<Pagina<ComercioFila>>("GET", "/comercios?estado=PUBLICADOS&tamano=100"),
    peticionAdmin<Pagina<EventoFila>>("GET", "/eventos?estado=PROXIMOS&tamano=100"),
    peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaAdmin[]>("GET", "/categorias")]);
  const o: Opciones = { comercios: comercios.elementos, eventos: eventos.elementos.filter(e => e.estadoPublicacion === "PUBLICADO"), municipios, categorias };
  return <>
    <h1>Campañas de promoción</h1>
    <p>Sin pagos ni facturación. Cada posición se muestra con su etiqueta («Recomendado por ProxiMolar», «Promocionado» o «Patrocinado») y nunca cuenta como popularidad orgánica.
      Una campaña caduca sola al pasar su fecha de fin.</p>
    {comercios.total > comercios.elementos.length && <p className="admin-aviso">Solo se listan los 100 primeros negocios publicados.</p>}
    {campanas.length === 0 ? <p className="admin-vacio">Todavía no hay campañas.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th scope="col">Campaña</th><th scope="col">Objetivo</th><th scope="col">Ubicación</th><th scope="col">Fechas</th><th scope="col">Estado</th><th scope="col">Impresiones / actividad desde la campaña</th></tr></thead>
        <tbody>{campanas.map(c => <tr key={c.id}><td><a href={`#campana-${c.id}`}>{c.nombre}</a><br/><small>{c.tipo.toLowerCase()} · prioridad {c.prioridad}</small></td>
          <td>{c.comercio ?? c.evento}</td><td>{c.ubicacion.toLowerCase()}{c.municipio && ` · ${c.municipio}`}{c.categoria && ` · ${c.categoria}`}</td>
          <td>{c.fechaInicio} → {c.fechaFin}</td>
          <td><span className={`admin-etiqueta ${c.vigente ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{c.vigente ? "en curso" : c.activa ? "fuera de fechas" : "pausada"}</span></td>
          <td>{c.impresiones} / {c.interacciones}</td></tr>)}</tbody></table></div>}
    {campanas.length > 0 && <p className="admin-nota">Totales acumulados de toda la campaña, sin tráfico de prueba. Impresión: la posición se mostró (no implica que se viera).
      Actividad: vistas y pulsaciones de quien llegó desde la campaña (enlace con <code>?c=</code> o bloque promocionado); no son personas ni contactos realizados.</p>}
    {campanas.map(c => <details key={c.id} id={`campana-${c.id}`} className="admin-tarjeta"><summary>{c.nombre}</summary>
      <FormularioAdmin accion={guardarCampana.bind(null, c.id)} boton="Guardar campaña"><CamposCampana c={c} o={o}/></FormularioAdmin></details>)}
    <h2>Nueva campaña</h2>
    <FormularioAdmin accion={guardarCampana.bind(null, null)} boton="Crear campaña"><CamposCampana o={o}/></FormularioAdmin>
  </>;
}
