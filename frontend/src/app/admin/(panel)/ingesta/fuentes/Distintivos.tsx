import type { FuenteEventoAdmin } from "@/lib/tipos-admin";

const SALUD: Record<FuenteEventoAdmin["salud"], [string, string]> = {
  CORRECTA: ["Correcta", "admin-etiqueta-ok"], IMPRODUCTIVA: ["Improductiva", "admin-etiqueta-alerta"],
  CON_ERRORES: ["Con errores", "admin-etiqueta-alerta"], SIN_EJECUTAR: ["Sin ejecutar", "admin-etiqueta-neutra"],
};

// Estado de ingesta (si la ingesta programada consulta la fuente), separado de la estrategia de extracción.
export function EstadoIngesta({ f }: { f: FuenteEventoAdmin }) {
  return <>
    <span className={`admin-etiqueta ${f.estadoIngesta === "HABILITADA" ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{f.estadoIngestaEtiqueta}</span>
    {f.publicacionAutomatica && <span className="admin-etiqueta admin-etiqueta-alerta">Publica sola</span>}
  </>;
}

// Salud de la fuente con su explicación completa accesible (title y texto oculto) y los errores consecutivos.
export function Salud({ f }: { f: FuenteEventoAdmin }) {
  const [texto, clase] = SALUD[f.salud] ?? [f.salud, "admin-etiqueta-neutra"];
  return <span className={`admin-etiqueta ${clase}`} title={f.saludEtiqueta}>{texto}{f.erroresConsecutivos > 0 && ` (${f.erroresConsecutivos})`}
    {f.saludEtiqueta !== texto && <span className="visually-hidden">: {f.saludEtiqueta}</span>}</span>;
}
