import type { InformeComercio } from "./tipos-admin";

// Nombre visible y naturaleza de cada métrica del informe de un negocio. Distingue vistas, impresiones e intenciones de contacto.
export const METRICAS_INFORME: Record<string, { nombre: string; clase: "Vista" | "Intención de contacto" | "Difusión" | "Impresión" }> = {
  VISTA_COMERCIO: { nombre: "Vistas de la ficha", clase: "Vista" },
  CLIC_LLAMAR: { nombre: "Pulsaciones en «Llamar»", clase: "Intención de contacto" },
  CLIC_WHATSAPP: { nombre: "Pulsaciones en WhatsApp", clase: "Intención de contacto" },
  CLIC_COMO_LLEGAR: { nombre: "Pulsaciones en «Cómo llegar»", clase: "Intención de contacto" },
  CLIC_WEB: { nombre: "Pulsaciones en «Web»", clase: "Intención de contacto" },
  CLIC_COMPARTIR: { nombre: "Pulsaciones en «Compartir»", clase: "Difusión" },
  IMPRESION_PROMOCION: { nombre: "Impresiones en posiciones promocionadas", clase: "Impresión" },
};

export const CANALES: Record<string, string> = {
  directo: "Directo o buscadores (sin canal declarado)", whatsapp: "WhatsApp", facebook: "Facebook", instagram: "Instagram",
  qr: "Código QR", cartel: "Cartel", boletin: "Boletín", otro: "Otro enlace etiquetado",
};

export const COMPARACIONES = { ANTERIOR: "Periodo anterior de igual duración", ANIO_ANTERIOR: "Mismas fechas del año anterior", NINGUNA: "Sin comparación" } as const;

// Base mínima para expresar la variación en porcentaje; por debajo se da la diferencia absoluta (de 1 a 3 no es «+200 %»).
const BASE_PORCENTAJE = 10;

// Variación respecto al periodo de comparación: porcentaje solo con una base suficiente; si no, diferencia en unidades.
export function variacion(actual: number, anterior: number | null): string {
  if (anterior === null) return "";
  const diferencia = actual - anterior;
  if (diferencia === 0) return `Sin cambios (antes ${anterior})`;
  if (anterior < BASE_PORCENTAJE) return `${diferencia > 0 ? "+" : ""}${diferencia} (antes ${anterior})`;
  const pct = Math.round((diferencia / anterior) * 100);
  return `${pct > 0 ? "+" : ""}${pct} % (antes ${anterior})`;
}

// El periodo llega hasta hoy (en Madrid): el último día aún no está completo y la comparación lo penaliza un poco.
export function periodoAbierto(hasta: string): boolean {
  return hasta >= haceDias(0);
}

// Hay datos si alguna métrica es distinta de cero en el periodo o en la comparación.
export function informeVacio(i: InformeComercio): boolean {
  return i.metricas.every(m => m.total === 0 && !m.anterior);
}

// Escapa un campo CSV y neutraliza fórmulas (=, +, -, @, tabulador o retorno, también tras espacios iniciales) para que una
// hoja de cálculo no ejecute nada. Los números del informe se escriben tal cual.
export function campoCsv(valor: string | number): string {
  let s = String(valor);
  if (typeof valor === "string" && /^\s*[=+\-@\t\r]/.test(s)) s = `'${s}`;
  return /[";\n\r,]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

// CSV del informe (separador «;» y BOM, para que Excel en español lo abra bien): resumen, canales y serie diaria.
// Solo contiene contadores agregados y datos públicos de la ficha.
export function informeCsv(i: InformeComercio): string {
  const generado = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid", dateStyle: "short", timeStyle: "short" }).format(new Date());
  const filas: (string | number)[][] = [
    ["Informe de actividad en ProxiMolar"], ["Negocio", i.nombre], ["Municipio", i.municipio], ["Categoría", i.categoria],
    ["Periodo", `${i.desde} a ${i.hasta}`],
    ["Comparación", i.desdeComparacion ? `${i.desdeComparacion} a ${i.hastaComparacion}` : "Sin comparación"],
    ["Incluye tráfico de prueba", i.incluyePrueba ? "sí (no presentar al negocio)" : "no"],
    ["Generado", generado],
    ["Aviso", "Cifras mínimas medidas sin cookies ni datos personales. Vistas no son personas; las pulsaciones miden intención de contacto, no contactos realizados."],
    ...(periodoAbierto(i.hasta) ? [["Aviso", "El último día del periodo es hoy y aún no está completo."]] : []),
    [], ["Métrica", "Tipo", "Total", "De ellas desde promociones", "Periodo de comparación"],
    ...i.metricas.map(m => [METRICAS_INFORME[m.tipo]?.nombre ?? m.tipo, METRICAS_INFORME[m.tipo]?.clase ?? "", m.total, m.desdePromocion, m.anterior ?? ""]),
    [], ["Canal de llegada (vistas de la ficha)", "Vistas", "Periodo de comparación"],
    ...Object.keys({ ...i.canales, ...i.canalesComparacion }).map(c => [CANALES[c] ?? c, i.canales[c] ?? 0, i.desdeComparacion ? i.canalesComparacion[c] ?? 0 : ""]),
    [], ["Fecha", "Vistas de la ficha", "Intenciones de contacto", "Pulsaciones en «Compartir»"],
    ...i.porDia.map(d => [d.fecha, d.vistas, d.contactos, d.compartidos]),
  ];
  return "﻿" + filas.map(f => f.map(campoCsv).join(";")).join("\r\n") + "\r\n";
}

export type ParametrosInforme = { desde?: string; hasta?: string; comparar?: string; prueba?: string };
const FECHA = /^\d{4}-\d{2}-\d{2}$/;

// Fecha de hace N días en Madrid (AAAA-MM-DD).
export function haceDias(dias: number): string {
  return new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date(Date.now() - dias * 86400000));
}

// Normaliza los filtros del informe (últimos 30 días y comparación con el periodo anterior por defecto) y su consulta al backend.
export function normalizarParametros(p: ParametrosInforme) {
  const hasta = FECHA.test(p.hasta ?? "") ? p.hasta! : haceDias(0);
  const desde = FECHA.test(p.desde ?? "") ? p.desde! : haceDias(29);
  const comparar = p.comparar === "ANIO_ANTERIOR" || p.comparar === "NINGUNA" ? p.comparar : "ANTERIOR";
  const prueba = p.prueba === "1";
  const consulta = new URLSearchParams({ desde, hasta, comparar, incluirPrueba: String(prueba) });
  const enlace = new URLSearchParams({ desde, hasta, comparar, ...(prueba ? { prueba: "1" } : {}) });
  return { desde, hasta, comparar, prueba, consulta, enlace };
}
