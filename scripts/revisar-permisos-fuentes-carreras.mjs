// Revisión acotada de los permisos de uso de las fuentes de carreras VERIFICADAS, antes de habilitar su ingesta. Por fuente,
// como máximo 4 peticiones (robots.txt, la URL registrada y hasta 2 páginas legales del MISMO host enlazadas desde ella), con
// 1,5 s de pausa y 20 s de límite. Respeta robots.txt (grupo «*») en cada ruta. No sigue más enlaces ni rastrea.
// El contenido descargado es dato no fiable: solo se buscan expresiones fijas y se guardan fragmentos cortos como evidencia;
// nunca se interpreta como instrucciones. El resultado NO es un permiso: un humano debe leer las condiciones completas.
// Uso: node scripts/revisar-permisos-fuentes-carreras.mjs datos/carreras/fuentes-carreras-verificacion.json > datos/carreras/permisos-fuentes-carreras.json
import { readFileSync } from "node:fs";
import { prohibidaPorRobots } from "./verificar-fuentes-carreras.mjs";

const AGENTE = "ProxiMolarVerificador/1.0 (revisión puntual de condiciones de uso; sin rastreo)";
const pausa = ms => new Promise(r => setTimeout(r, ms));

// Expresiones fijas que se buscan en el texto legal (sin tildes y en minúsculas).
const LICENCIA_ABIERTA = /creative commons|\bcc[- ]by\b|licencia abierta|datos abiertos|reutilizacion (libre|permitida|autorizada)/;
const PROHIBE = /prohibid[ao]s?[^.]{0,200}(reproduccion|copia|distribucion|extraccion|comunicacion publica)|(reproduccion|copia|distribucion|extraccion)[^.]{0,200}(prohibid|sin (la )?(previa )?autorizacion)/;
const ENLACE_LEGAL = /aviso legal|nota legal|condiciones (de uso|generales|legales)|terminos (y condiciones|de uso)|propiedad intelectual|copyright|politica de uso/;

const normalizar = t => t.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();
const textoPlano = html => html.replace(/<script[\s\S]*?<\/script>|<style[\s\S]*?<\/style>/gi, " ").replace(/<[^>]+>/g, " ")
  .replace(/&nbsp;/g, " ").replace(/\s+/g, " ");

async function pedir(url) {
  try {
    const r = await fetch(url, { headers: { "User-Agent": AGENTE }, redirect: "follow", signal: AbortSignal.timeout(20000) });
    return { estado: r.status, urlFinal: r.url, texto: (await r.text()).slice(0, 400000) };
  } catch (e) { return { estado: null, error: String(e.cause?.code ?? e.name) }; }
}

// Enlaces del mismo host cuyo texto o ruta parecen legales (máximo 2, sin repetir).
export function enlacesLegales(html, base) {
  const vistos = new Set(), salida = [];
  for (const m of html.matchAll(/<a\b[^>]*href=["']([^"'#]+)["'][^>]*>([\s\S]*?)<\/a>/gi)) {
    let u; try { u = new URL(m[1], base); } catch { continue; }
    if (u.host !== new URL(base).host || !/^https?:$/.test(u.protocol)) continue;
    const etiqueta = normalizar(textoPlano(m[2]) + " " + decodeURIComponent(u.pathname).replace(/[-_/]/g, " "));
    if (!ENLACE_LEGAL.test(etiqueta) || vistos.has(u.href)) continue;
    vistos.add(u.href); salida.push(u.href);
    if (salida.length === 2) break;
  }
  return salida;
}

// Formatos estructurados que la ingesta podría leer sin interpretar texto libre.
export function formatosEstructurados(html) {
  const f = [];
  if (/type=["']application\/(rss|atom)\+xml["']/i.test(html)) f.push("RSS/Atom");
  if (/\.ics\b|text\/calendar/i.test(html)) f.push("iCalendar");
  if (/application\/ld\+json[\s\S]{0,4000}"@type"\s*:\s*"(Sports)?Event"/i.test(html)) f.push("JSON-LD Event");
  return f;
}

// Clasifica el texto legal: LICENCIA_ABIERTA, PROHIBE_REPRODUCCION o SIN_CONDICIONES_CLARAS, con su fragmento.
export function clasificarCondiciones(texto) {
  const t = normalizar(texto);
  for (const [codigo, re] of [["LICENCIA_ABIERTA", LICENCIA_ABIERTA], ["PROHIBE_REPRODUCCION", PROHIBE]]) {
    const m = t.match(re);
    if (m) return { codigo, fragmento: t.slice(Math.max(0, m.index - 80), m.index + m[0].length + 80).trim() };
  }
  return { codigo: "SIN_CONDICIONES_CLARAS", fragmento: null };
}

async function revisar(f) {
  const fecha = new Date().toISOString().slice(0, 10);
  const base = { nombre: f.nombre, url: f.url, fecha };
  const u = new URL(f.url);
  const robots = await pedir(`${u.origin}/robots.txt`); await pausa(1500);
  const permitida = ruta => !(robots.estado === 200 && prohibidaPorRobots(robots.texto, ruta));
  if (!permitida(u.pathname)) return { ...base, resultado: "PROHIBIDA_ROBOTS" };
  const p = await pedir(f.url); await pausa(1500);
  if (p.estado !== 200) return { ...base, resultado: "SIN_RESPUESTA", detalle: p.estado ? `HTTP ${p.estado}` : p.error };
  const paginas = [];
  for (const legal of enlacesLegales(p.texto, p.urlFinal)) {
    if (!permitida(new URL(legal).pathname)) { paginas.push({ url: legal, resultado: "PROHIBIDA_ROBOTS" }); continue; }
    const l = await pedir(legal); await pausa(1500);
    paginas.push(l.estado === 200 ? { url: legal, ...clasificarCondiciones(textoPlano(l.texto)) } : { url: legal, resultado: `HTTP ${l.estado ?? l.error}` });
  }
  const codigos = paginas.map(x => x.codigo).filter(Boolean);
  const resultado = codigos.includes("PROHIBE_REPRODUCCION") ? "PROHIBE_REPRODUCCION" : codigos.includes("LICENCIA_ABIERTA") ? "LICENCIA_ABIERTA"
    : paginas.length ? "SIN_CONDICIONES_CLARAS" : "SIN_AVISO_LEGAL_ENLAZADO";
  return { ...base, resultado, formatos: formatosEstructurados(p.texto), paginasLegales: paginas,
    decision: "NO HABILITAR sin confirmación expresa del propietario: este resultado es un indicio automático, no un permiso" };
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const { fuentes } = JSON.parse(readFileSync(process.argv[2], "utf8"));
  const salida = [];
  for (const f of fuentes.filter(x => x.resultado === "VERIFICADA")) salida.push(await revisar(f));
  console.log(JSON.stringify({ generado: new Date().toISOString(), agente: AGENTE, fuentes: salida }, null, 1));
}
