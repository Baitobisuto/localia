import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { FuenteEventoAdmin, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { MarcarTodas } from "@/components/admin/MarcarTodas";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { operarFuentes } from "../acciones";
import { CONFIANZAS, ESTRATEGIAS, FRECUENCIAS, RESULTADOS, fechaHora } from "../etiquetas";
import { Subnavegacion } from "../Subnavegacion";
import { EstadoIngesta, Salud } from "./Distintivos";

export const metadata = { title: "Fuentes de eventos" };
type Filtros = { q?: string; municipioId?: string; estrategia?: string; confianza?: string; verificada?: string; ingesta?: string; resultado?: string; pagina?: string };
const SI_NO = (v?: string) => (v === "true" || v === "false" ? v : undefined);
const DE = (opciones: readonly (readonly [string, string])[], v?: string) => (opciones.some(([o]) => o === v) ? v : undefined);

// Registro de fuentes: lista compacta con búsqueda y filtros en la URL, selección masiva (ingesta y frecuencia) y acceso a
// la ficha de cada fuente para editarla, ejecutarla y ver su historial. Ninguna fuente se consulta sin ingesta habilitada.
export default async function Fuentes({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const filtros = { q: (p.q ?? "").trim().slice(0, 100) || undefined, municipioId: /^\d{1,9}$/.test(p.municipioId ?? "") ? p.municipioId : undefined,
    estrategia: DE(ESTRATEGIAS, p.estrategia), confianza: DE(CONFIANZAS, p.confianza), verificada: SI_NO(p.verificada), ingesta: SI_NO(p.ingesta),
    resultado: DE(RESULTADOS, p.resultado) };
  const q = new URLSearchParams({ ...Object.fromEntries(Object.entries(filtros).filter((e): e is [string, string] => Boolean(e[1]))),
    pagina: String(leerPagina(p.pagina)), tamano: "25" });
  const [datos, municipios] = await Promise.all([peticionAdmin<Pagina<FuenteEventoAdmin>>("GET", `/fuentes/busqueda?${q}`),
    peticionAdmin<MunicipioAdmin[]>("GET", "/municipios")]);
  const improductivas = datos.elementos.filter(f => f.improductiva).length;
  const filtrado = Object.values(filtros).some(Boolean);
  return <>
    <div className="admin-cabecera"><h1>Fuentes de eventos</h1><Link className="button button-pequeno" href="/admin/ingesta/fuentes/nueva">Añadir fuente</Link></div>
    <Subnavegacion activa="/admin/ingesta/fuentes"/>
    <p className="admin-nota">La <strong>estrategia</strong> dice cómo se extrae una fuente; el <strong>estado de ingesta</strong>, si la ingesta programada la consulta.
      Ninguna fuente se consulta hasta que habilitas su ingesta, y solo se puede habilitar si está verificada y sin riesgos de seguridad anotados.</p>

    <form className="admin-filtros" role="search" aria-label="Filtrar fuentes">
      <div className="admin-campo admin-campo-ancho"><label htmlFor="q">Buscar</label><input id="q" name="q" type="search" defaultValue={filtros.q} maxLength={100} placeholder="Nombre o URL"/></div>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={filtros.municipioId ?? ""}>
        <option value="">Todos</option><option value="0">Comarcales o regionales</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="estrategia">Estrategia</label><select id="estrategia" name="estrategia" defaultValue={filtros.estrategia ?? ""}>
        <option value="">Todas</option>{ESTRATEGIAS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="ingesta">Ingesta</label><select id="ingesta" name="ingesta" defaultValue={filtros.ingesta ?? ""}>
        <option value="">Todas</option><option value="true">Habilitada</option><option value="false">Deshabilitada</option></select></div>
      <div className="admin-campo"><label htmlFor="resultado">Último resultado</label><select id="resultado" name="resultado" defaultValue={filtros.resultado ?? ""}>
        <option value="">Todos</option>{RESULTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="verificada">Verificación</label><select id="verificada" name="verificada" defaultValue={filtros.verificada ?? ""}>
        <option value="">Todas</option><option value="true">Verificadas</option><option value="false">Sin verificar</option></select></div>
      <div className="admin-campo"><label htmlFor="confianza">Confianza</label><select id="confianza" name="confianza" defaultValue={filtros.confianza ?? ""}>
        <option value="">Todas</option>{CONFIANZAS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-acciones"><button className="button button-pequeno">Filtrar</button>
        {filtrado && <Link className="button button-outline button-pequeno" href="/admin/ingesta/fuentes">Quitar filtros</Link>}</div>
    </form>

    <p className="admin-recuento">{datos.total} fuentes{filtrado ? " con estos filtros" : " registradas"}
      {improductivas > 0 && <> · <span className="admin-etiqueta admin-etiqueta-alerta">{improductivas} improductivas en esta página</span></>}</p>

    {datos.elementos.length === 0 ? <p className="admin-vacio">{filtrado ? "Ninguna fuente cumple estos filtros." : "No hay fuentes registradas."}</p> : <>
      <FormularioAdmin id="fuentes-masivo" accion={operarFuentes} className="admin-form admin-barra-masiva" botonClase="button-pequeno" boton="Aplicar a las marcadas"
        confirmar="¿Aplicar «{accion}» a {seleccionados} fuentes? Cada una se valida por separado y el cambio queda en la auditoría.">
        <div className="admin-campo"><label htmlFor="accion-fuentes">Operación con las marcadas</label><select id="accion-fuentes" name="accion" defaultValue="HABILITAR_INGESTA">
          <option value="HABILITAR_INGESTA">Habilitar la ingesta</option><option value="DESHABILITAR_INGESTA">Deshabilitar la ingesta</option>
          <option value="CAMBIAR_FRECUENCIA">Cambiar la frecuencia</option></select></div>
        <div className="admin-campo"><label htmlFor="frecuencia-fuentes">Nueva frecuencia</label><select id="frecuencia-fuentes" name="frecuencia" defaultValue=""
          aria-describedby="frecuencia-ayuda"><option value="">—</option>{FRECUENCIAS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select>
          <small id="frecuencia-ayuda">Solo para «Cambiar la frecuencia».</small></div>
      </FormularioAdmin>

      <div className="admin-tabla-envoltorio"><table className="admin-tabla admin-tabla-adaptable">
        <caption className="visually-hidden">Fuentes de eventos</caption>
        <thead><tr><th scope="col" className="admin-col-marca"><MarcarTodas formulario="fuentes-masivo" etiqueta="Marcar todas las fuentes de esta página"/></th>
          <th scope="col">Fuente y acciones</th><th scope="col">Extracción</th><th scope="col">Ingesta</th><th scope="col">Revisión</th><th scope="col">Salud y candidatos</th></tr></thead>
        <tbody>{datos.elementos.map(f => {
          const ejecutable = f.ingestaHabilitada && f.estrategia !== "MANUAL";
          return <tr key={f.id} className={f.improductiva ? "admin-fila-aviso" : undefined}>
            <td data-etiqueta="Marcar" className="admin-col-marca"><input type="checkbox" name="ids" value={f.id} form="fuentes-masivo" aria-label={`Marcar ${f.nombre}`}/></td>
            <td data-etiqueta="Fuente"><Link href={`/admin/ingesta/fuentes/${f.id}`} className="admin-enlace-fuerte">{f.nombre}</Link>
              <small className="admin-sub">{f.municipio ?? "Comarcal o regional"} · <span className="admin-recorte" title={f.url}>{f.url.replace(/^https?:\/\//, "")}</span></small>
              <div className="admin-acciones-fila admin-acciones-fuente">
                <Link href={`/admin/ingesta/fuentes/${f.id}`} aria-label={`Detalles de ${f.nombre}`}>Detalles</Link>
                <Link href={`/admin/ingesta/fuentes/${f.id}#editar`} aria-label={`Editar ${f.nombre}`}>Editar</Link>
                {ejecutable && <Link href={`/admin/ingesta/fuentes/${f.id}#ejecutar`} aria-label={`Ejecutar ${f.nombre}`}>Ejecutar…</Link>}
              </div></td>
            <td data-etiqueta="Extracción"><span className="admin-etiqueta admin-etiqueta-contorno">{f.estrategiaEtiqueta}</span>
              <small className="admin-sub">{FRECUENCIAS.find(([v]) => v === f.frecuencia)?.[1] ?? f.frecuencia}</small></td>
            <td data-etiqueta="Ingesta"><EstadoIngesta f={f}/>{f.bloqueoHabilitacion && !f.ingestaHabilitada &&
              <small className="admin-sub admin-recorte" title={f.bloqueoHabilitacion}>{f.bloqueoHabilitacion}</small>}</td>
            <td data-etiqueta="Revisión">{f.verificada ? <span className="admin-etiqueta admin-etiqueta-ok">Verificada</span> : <span className="admin-etiqueta admin-etiqueta-neutra">Sin verificar</span>}
              {f.riesgoSeguridad && <span className="admin-etiqueta admin-etiqueta-alerta" title={f.restricciones ?? undefined}>Riesgo de seguridad</span>}
              {f.tieneRestricciones && !f.riesgoSeguridad && <span className="admin-etiqueta admin-etiqueta-aviso" title={f.restricciones ?? undefined}>Restricciones</span>}
              <small className="admin-sub">Confianza {f.confianza.toLowerCase()}</small></td>
            <td data-etiqueta="Salud"><Salud f={f}/><small className="admin-sub">{f.ultimaEjecucion ? fechaHora.format(new Date(f.ultimaEjecucion)) : "Nunca ejecutada"}</small>
              <small className="admin-sub">{f.estadisticas.candidatosNuevos} candidatos nuevos en total
                {f.estadisticas.candidatosPendientes > 0 && <> · <Link href={`/admin/ingesta?fuenteId=${f.id}`}>{f.estadisticas.candidatosPendientes} pendientes</Link></>}</small></td>
          </tr>;
        })}</tbody></table></div>
    </>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/ingesta/fuentes" parametros={filtros}/>
  </>;
}
