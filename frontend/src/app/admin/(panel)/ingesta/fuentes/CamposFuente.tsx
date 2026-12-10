import type { FuenteEventoAdmin, MunicipioAdmin } from "@/lib/tipos-admin";
import { CONFIANZAS, ESTRATEGIAS, FRECUENCIAS } from "../etiquetas";

// Campos de una fuente agrupados en origen, revisión y estado de ingesta. La habilitación la valida el backend (fuente
// activa, verificada, no manual, con feed y sin riesgo de seguridad anotado); aquí solo se avisa del motivo antes de enviar.
// La publicación automática exige además INGESTA_PUBLICACION_AUTOMATICA=true en el servidor.
export function CamposFuente({ f, municipios }: { f?: FuenteEventoAdmin; municipios: MunicipioAdmin[] }) {
  const id = f?.id ?? "nueva";
  const sel = (nombre: string, texto: string, opciones: readonly (readonly [string, string])[], valor?: string) => <div className="admin-campo">
    <label htmlFor={`${nombre}${id}`}>{texto}</label>
    <select id={`${nombre}${id}`} name={nombre} defaultValue={valor ?? opciones[0][0]}>{opciones.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>;
  const txt = (nombre: string, texto: string, valor?: string | null, props: Record<string, unknown> = {}) => <div className="admin-campo">
    <label htmlFor={`${nombre}${id}`}>{texto}</label><input id={`${nombre}${id}`} name={nombre} defaultValue={valor ?? ""} {...props}/></div>;
  const caja = (nombre: string, texto: string, valor?: boolean, ayuda?: string | null) => <div className="admin-campo">
    <label className="admin-check"><input type="checkbox" name={nombre} defaultChecked={valor} aria-describedby={ayuda ? `ayuda-${nombre}${id}` : undefined}/> {texto}</label>
    {ayuda && <small id={`ayuda-${nombre}${id}`}>{ayuda}</small>}</div>;
  return <>
    <fieldset><legend>Origen</legend><div className="admin-rejilla">
      {txt("nombre", "Nombre", f?.nombre, { required: true, maxLength: 200 })}
      <div className="admin-campo"><label htmlFor={`municipioId${id}`}>Municipio</label><select id={`municipioId${id}`} name="municipioId" defaultValue={f?.municipioId ?? ""}>
        <option value="">Comarcal o regional</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
      {txt("tipo", "Tipo (AYUNTAMIENTO, ASOCIACION…)", f?.tipo, { required: true, pattern: "[A-Z_]{2,40}" })}
      {sel("grupo", "Grupo", [["EVENTOS", "Eventos"], ["DEPORTES", "Deportes"]], f?.grupo)}
      {txt("url", "Web de la fuente", f?.url, { type: "url", required: true, maxLength: 2000 })}
      {sel("estrategia", "Estrategia de extracción", ESTRATEGIAS, f?.estrategia ?? "MANUAL")}
      {txt("urlFeed", "URL del feed o API", f?.urlFeed, { type: "url", maxLength: 2000 })}
      {sel("frecuencia", "Frecuencia", FRECUENCIAS, f?.frecuencia ?? "SEMANAL")}
    </div></fieldset>
    <fieldset><legend>Revisión y restricciones</legend><div className="admin-rejilla">
      {sel("confianza", "Confianza", CONFIANZAS, f?.confianza ?? "MEDIA")}
      {txt("fechaRevision", "Fecha de revisión", f?.fechaRevision, { type: "date" })}
      {txt("restricciones", "Restricciones (robots, términos, riesgos…)", f?.restricciones, { maxLength: 1000 })}
      {txt("evidencia", "Evidencia de la revisión", f?.evidencia, { maxLength: 1000 })}
      {caja("verificada", "Fuente verificada", f?.verificada)}
    </div></fieldset>
    <fieldset><legend>Estado de ingesta</legend><div className="admin-rejilla">
      {caja("activa", "Activa", f?.activa ?? true)}
      {caja("ingestaHabilitada", "Ingesta automática habilitada", f?.ingestaHabilitada, f?.bloqueoHabilitacion ? `No se puede habilitar: ${f.bloqueoHabilitacion}` : null)}
      {caja("publicacionAutomatica", "Permitir publicación automática", f?.publicacionAutomatica, "Solo confianza alta y verificada; además debe estar activada en el servidor (desactivada por defecto).")}
    </div></fieldset>
  </>;
}
