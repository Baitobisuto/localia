// Etiquetas y formatos compartidos por las páginas de ingesta (fuentes, candidatos y ejecuciones).

export const ESTRATEGIAS = [["ICAL", "Calendario iCal"], ["API_WORDPRESS_EVENTOS", "API de eventos (WordPress)"], ["RSS", "RSS de noticias"],
  ["HTML", "Página HTML"], ["MANUAL", "Revisión manual"]] as const;
export const FRECUENCIAS = [["DIARIA", "Diaria"], ["SEMANAL", "Semanal"], ["MENSUAL", "Mensual"], ["IRREGULAR", "Irregular"]] as const;
export const CONFIANZAS = [["ALTA", "Alta"], ["MEDIA", "Media"], ["BAJA", "Baja"]] as const;
export const RESULTADOS = [["OK", "Aportó candidatos nuevos"], ["SIN_CANDIDATOS", "Sin candidatos nuevos"], ["ERROR", "Con error"], ["NUNCA", "Nunca ejecutada"]] as const;
export const CLASIFICACIONES = [["PROXIMO_EVENTO", "Próximo o en curso"], ["EVENTO_PASADO", "Evento pasado"], ["AVISO_ADMINISTRATIVO", "Aviso administrativo"],
  ["NOTICIA_GENERAL", "Noticia general"], ["FUERA_DE_AREA", "Fuera del área geográfica"], ["REVISION_MANUAL", "Revisión manual"], ["SIN_CLASIFICAR", "Sin clasificar"]] as const;
export const FALTAN: Record<string, string> = { FECHA: "Sin fecha", HORA: "Sin hora", LUGAR: "Sin lugar", MUNICIPIO: "Sin municipio" };
export const RESULTADO_EJECUCION: Record<string, [string, string]> = {
  OK: ["Con candidatos nuevos", "admin-etiqueta-ok"], SIN_CANDIDATOS: ["Sin candidatos nuevos", "admin-etiqueta-neutra"],
  ERROR: ["Error", "admin-etiqueta-alerta"], EN_CURSO: ["En curso", "admin-etiqueta-neutra"], NUNCA: ["Nunca ejecutada", "admin-etiqueta-neutra"],
};

export const fechaHora = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });
const fechaCorta = new Intl.DateTimeFormat("es-ES", { weekday: "short", day: "numeric", month: "short", year: "numeric", timeZone: "UTC" });

// Texto de una opción a partir de su valor (el propio valor si no se conoce).
export function etiqueta(opciones: readonly (readonly [string, string])[], valor: string | null | undefined): string {
  return opciones.find(([v]) => v === valor)?.[1] ?? valor ?? "—";
}

// Fecha AAAA-MM-DD legible, sin desplazamientos de zona horaria.
export function fechaLegible(valor: string): string {
  return /^\d{4}-\d{2}-\d{2}$/.test(valor) ? fechaCorta.format(new Date(`${valor}T12:00:00Z`)) : valor;
}

// Duración en milisegundos como «812 ms», «4,2 s» o «2 min 5 s».
export function duracion(ms: number | null | undefined): string {
  if (ms == null) return "—";
  if (ms < 1000) return `${ms} ms`;
  if (ms < 60000) return `${(ms / 1000).toLocaleString("es-ES", { maximumFractionDigits: 1 })} s`;
  return `${Math.floor(ms / 60000)} min ${Math.round((ms % 60000) / 1000)} s`;
}
