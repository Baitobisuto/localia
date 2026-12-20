// Verifica, sin rastrear, las fuentes candidatas del calendario de carreras: una petición a robots.txt y otra a la URL
// registrada por fuente, con pausa de 1,5 s entre peticiones y 20 s de límite. Comprueba respuesta, que robots.txt no
// prohíba la ruta y que el <title> identifique al organismo (todas las palabras de «identidad», sin tildes). El contenido
// descargado es dato no fiable: solo se leen el código HTTP, la URL final y el título. No sigue enlaces.
// Uso: node scripts/verificar-fuentes-carreras.mjs datos/carreras/fuentes-carreras-candidatas.json > datos/carreras/fuentes-carreras-verificacion.json
import { readFileSync } from "node:fs";

const AGENTE = "ProxiMolarVerificador/1.0 (comprobación puntual de fuentes; sin rastreo)";
const pausa = ms => new Promise(r => setTimeout(r, ms));
const normalizar = t => t.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();

// Reglas de robots.txt del grupo «*»: devuelve true si la ruta queda prohibida. Admite «*» y «$» (RFC 9309); gana la
// regla más larga y, a igual longitud, Allow.
export function prohibidaPorRobots(robots, ruta) {
  let aplica = false, enGrupo = false, mejor = { largo: -1, permitido: true };
  for (const linea of robots.split(/\r?\n/)) {
    const sinComentario = linea.replace(/#.*$/, "");
    const i = sinComentario.indexOf(":"); if (i < 0) continue;
    const k = sinComentario.slice(0, i).trim().toLowerCase(), valor = sinComentario.slice(i + 1).trim();
    if (k === "user-agent") { aplica = enGrupo ? aplica || valor === "*" : valor === "*"; enGrupo = true; continue; }
    enGrupo = false;
    if (!aplica || (k !== "allow" && k !== "disallow") || !valor) continue;
    const patron = new RegExp("^" + valor.replace(/[.+?^{}()|[\]\\]/g, "\\$&").replace(/\*/g, ".*").replace(/\\\$$/, "$"));
    if (patron.test(ruta) && (valor.length > mejor.largo || (valor.length === mejor.largo && k === "allow"))) mejor = { largo: valor.length, permitido: k === "allow" };
  }
  return !mejor.permitido;
}

async function pedir(url) {
  try {
    const r = await fetch(url, { headers: { "User-Agent": AGENTE }, redirect: "follow", signal: AbortSignal.timeout(20000) });
    const texto = (await r.text()).slice(0, 200000);
    return { estado: r.status, urlFinal: r.url, texto };
  } catch (e) { return { estado: null, error: String(e.cause?.code ?? e.name) }; }
}

async function verificar(c) {
  const fecha = new Date().toISOString().slice(0, 10);
  if (!c.url) return { ...c, resultado: "SIN_URL", fecha, detalle: "No se ha localizado una web oficial verificable" };
  const u = new URL(c.url);
  const robots = await pedir(`${u.origin}/robots.txt`);
  await pausa(1500);
  if (robots.estado === 200 && prohibidaPorRobots(robots.texto, u.pathname)) return { ...c, resultado: "PROHIBIDA_ROBOTS", fecha };
  const p = await pedir(c.url);
  await pausa(1500);
  if (p.estado !== 200) return { ...c, resultado: "SIN_RESPUESTA", fecha, detalle: p.estado ? `HTTP ${p.estado}` : p.error };
  const titulo = (p.texto.match(/<title[^>]*>([\s\S]*?)<\/title>/i)?.[1] ?? "").replace(/\s+/g, " ").trim().slice(0, 160);
  const t = normalizar(titulo + " " + new URL(p.urlFinal).hostname);
  const coincide = c.identidad.every(w => t.includes(normalizar(w)));
  return { ...c, resultado: coincide ? "VERIFICADA" : "IDENTIDAD_NO_CONFIRMADA", fecha, urlFinal: p.urlFinal, titulo,
    robots: robots.estado === 200 ? "permite la ruta" : `robots.txt no disponible (${robots.estado ?? robots.error})` };
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const { candidatas } = JSON.parse(readFileSync(process.argv[2], "utf8"));
  const salida = [];
  for (const c of candidatas) salida.push(await verificar(c));
  console.log(JSON.stringify({ generado: new Date().toISOString(), agente: AGENTE, fuentes: salida }, null, 1));
}
