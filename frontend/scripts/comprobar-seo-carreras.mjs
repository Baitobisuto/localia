// Comprobación SEO automatizada de la vertical de carreras contra una URL base (local o staging; nunca sustituye a la
// prueba de resultados enriquecidos ni a Search Console). Revisa el HTML inicial del servidor: estado HTTP, un único H1,
// title único, canonical, meta robots, JSON-LD válido y coherente, enlaces de paginación y el sitemap de carreras.
// Uso: node scripts/comprobar-seo-carreras.mjs http://127.0.0.1:3100 [--indexable]
const base = process.argv[2] ?? "http://127.0.0.1:3100";
const debeIndexar = process.argv.includes("--indexable");
const sitio = process.env.SITIO ?? "https://proximolar.es";
const fallos = [];
const titulos = new Map();
const indexables = new Map();
const falla = (ruta, motivo) => fallos.push(`${ruta}: ${motivo}`);

async function pedir(ruta, opciones = {}) {
  const r = await fetch(new URL(ruta, base), { redirect: "manual", ...opciones });
  return { estado: r.status, destino: r.headers.get("location"), tipo: r.headers.get("content-type") ?? "", cuerpo: await r.text(), cabeceras: r.headers };
}

const extraer = (html, re) => [...html.matchAll(re)].map(m => m[1]);
const meta = (html, nombre) => html.match(new RegExp(`<meta name="${nombre}" content="([^"]*)"`))?.[1];

// Página indexable o no: comprueba lo común y la política esperada.
async function comprobarPagina(ruta, { indexar, canonical = ruta, jsonld = [] }) {
  const r = await pedir(ruta);
  if (r.estado !== 200) return falla(ruta, `HTTP ${r.estado}`);
  const h1 = extraer(r.cuerpo, /<h1[^>]*>([\s\S]*?)<\/h1>/g);
  if (h1.length !== 1) falla(ruta, `${h1.length} H1`);
  const titulo = r.cuerpo.match(/<title>([^<]*)<\/title>/)?.[1];
  if (!titulo) falla(ruta, "sin title");
  else if (titulos.has(titulo) && titulos.get(titulo) !== ruta) falla(ruta, `title repetido con ${titulos.get(titulo)}`); else titulos.set(titulo, ruta);
  const can = r.cuerpo.match(/<link rel="canonical" href="([^"]+)"/)?.[1];
  if (can !== new URL(canonical, sitio).href) falla(ruta, `canonical ${can} (esperado ${new URL(canonical, sitio).href})`);
  const robots = meta(r.cuerpo, "robots") ?? "";
  const esIndex = /(^|,\s*)index/.test(robots) && !/noindex/.test(robots);
  indexables.set(ruta, esIndex);
  if (indexar !== undefined && esIndex !== indexar) falla(ruta, `robots «${robots}» (se esperaba ${indexar ? "index" : "noindex"})`);
  const bloques = extraer(r.cuerpo, /<script type="application\/ld\+json">([\s\S]*?)<\/script>/g);
  const tipos = [];
  for (const b of bloques) { try { const j = JSON.parse(b); tipos.push(j["@type"]); } catch { falla(ruta, "JSON-LD inválido"); } }
  for (const t of jsonld) if (!tipos.includes(t)) falla(ruta, `falta JSON-LD ${t}`);
  return r;
}

const comprobaciones = [];
const anotar = (nombre, ok) => comprobaciones.push(`${ok ? "OK " : "ERR"} ${nombre}`);

// 1. Landings curadas con contenido (indexables en producción) y sin contenido suficiente (noindex).
const nacional = await comprobarPagina("/carreras", { indexar: debeIndexar });
anotar("/carreras tiene tarjetas de carrera en el HTML del servidor", /class="cr-tarjeta"/.test(nacional?.cuerpo ?? ""));
const provincia = await comprobarPagina("/carreras/madrid", { indexar: debeIndexar, jsonld: ["BreadcrumbList"] });
anotar("/carreras/madrid enlaza a las fichas con <a href>", /<a href="\/[a-z0-9-]+\/agenda\/[a-z0-9-]+"/.test(provincia?.cuerpo ?? ""));
// Las facetas solo se indexan si acotan su ámbito: aquí no se presupone, se contrasta después con el sitemap.
await comprobarPagina("/carreras/trail", {});
await comprobarPagina("/carreras/madrid/trail", {});
await comprobarPagina("/carreras/circuito/iberika-trail", {});
// «En y cerca de»: Torrelaguna tiene una carrera propia y otras a 25 km o menos; Patones/El Atazar sin propias no se indexan.
await comprobarPagina("/carreras/madrid/torrelaguna", {});
await comprobarPagina("/carreras/madrid/el-atazar", { indexar: false });
await comprobarPagina("/carreras/san-silvestre", {});
await comprobarPagina("/carreras/este-fin-de-semana", {});
await comprobarPagina("/carreras/2027", {});
await comprobarPagina("/carreras/madrid/2027/enero", {});
await comprobarPagina("/carreras/andalucia", { indexar: false });
await comprobarPagina("/carreras/10k", { indexar: false });

// 2. Búsquedas libres, comparador y mis carreras: noindex y canonical a la portada o a sí mismas.
await comprobarPagina("/carreras/buscar?lugar=m%3Ael-molar&radio=25", { indexar: false, canonical: "/carreras" });
await comprobarPagina("/carreras/comparar", { indexar: false });
await comprobarPagina("/carreras/mis-carreras", { indexar: false });

// 3. Estados HTTP: 404 para rutas desconocidas y páginas inválidas; redirecciones a la URL limpia o a la landing curada.
for (const ruta of ["/carreras/no-existe", "/carreras/madrid/no-existe", "/carreras/madrid/torrelaguna/extra", "/carreras/madrid?pagina=0", "/carreras/madrid?pagina=9", "/carreras/2026/noviembre", "/carreras/2031", "/carreras/madrid/trail/2027"]) {
  const r = await pedir(ruta);
  anotar(`${ruta} → 404`, r.estado === 404);
}
const curada = await pedir("/carreras/buscar?lugar=p%3Amadrid");
anotar("búsqueda equivalente a una landing → 308 a /carreras/madrid", curada.estado === 308 && curada.destino?.endsWith("/carreras/madrid"));
const sucia = await pedir("/carreras/buscar?lugar=m%3Ael-molar&radio=25&desde=&utm=x");
anotar("parámetros vacíos o desconocidos → redirección a la URL limpia", [307, 308].includes(sucia.estado) && sucia.destino?.includes("/carreras/buscar?lugar=m%3Ael-molar&radio=25") && !sucia.destino.includes("utm"));

// 4. Fichas de edición (URL ya existente): la primera con recorridos tiene SportsEvent con subEvent por recorrido, igual a
// lo visible; la primera sin recorridos (detectada) sigue siendo SportsEvent y dice «Distancia pendiente de confirmar».
const fichas = [...new Set(extraer(provincia?.cuerpo ?? "", /<a href="(\/[a-z0-9-]+\/agenda\/[a-z0-9-]+)"/g))];
let fichaRuta, ficha, ld, sinRecorridos;
for (const ruta of fichas) {
  const f = await comprobarPagina(ruta, { indexar: debeIndexar });
  const j = extraer(f?.cuerpo ?? "", /<script type="application\/ld\+json">([\s\S]*?)<\/script>/g).map(b => JSON.parse(b)).find(x => x["@type"] === "SportsEvent");
  if (j?.subEvent?.length && !fichaRuta) { fichaRuta = ruta; ficha = f; ld = j; }
  if (j && !j.subEvent && !sinRecorridos) {
    sinRecorridos = ruta;
    anotar(`${ruta} (sin recorridos): SportsEvent y «Distancia pendiente de confirmar»`, f.cuerpo.includes("Distancia pendiente de confirmar"));
  }
  if (fichaRuta && sinRecorridos) break;
}
if (fichaRuta) {
  anotar(`${fichaRuta} tiene SportsEvent con subEvent`, Boolean(ld?.subEvent?.length));
  for (const s of ld?.subEvent ?? []) {
    const nombre = s.name.split(" · ").at(-1);
    if (!ficha.cuerpo.includes(`<h4>${nombre}</h4>`)) falla(fichaRuta, `subEvent «${nombre}» no visible`);
  }
  const id = ld?.subEvent?.[0]?.["@id"]?.split("#recorrido-")[1];
  const ics = await pedir(`${fichaRuta}/calendario.ics?recorrido=${id}`);
  anotar("ICS del recorrido: 200, text/calendar y UID del recorrido", ics.estado === 200 && ics.tipo.startsWith("text/calendar") && ics.cuerpo.includes(`UID:recorrido-${id}@`));
  anotar("ICS de un recorrido inexistente → 404", (await pedir(`${fichaRuta}/calendario.ics?recorrido=999999999`)).estado === 404);
} else falla("/carreras/madrid", "sin enlaces a fichas");

// 5. Sitemap de carreras: XML, URLs absolutas que responden 200, indexables y con canonical a sí mismas.
const sm = await pedir("/carreras/sitemap.xml");
if (debeIndexar) {
  anotar("sitemap de carreras: 200 y XML", sm.estado === 200 && sm.tipo.includes("xml") && sm.cuerpo.startsWith("<?xml"));
  const locs = extraer(sm.cuerpo, /<loc>([^<]+)<\/loc>/g);
  anotar(`sitemap con ${locs.length} URL`, locs.length > 0);
  for (const loc of locs) { const ruta = new URL(loc).pathname; await comprobarPagina(ruta, { indexar: true }); }
  anotar("sitemap sin búsquedas, comparador ni páginas personales", !locs.some(l => /buscar|comparar|mis-carreras|\?/.test(l)));
  const enSitemap = new Set(locs.map(l => new URL(l).pathname));
  for (const [ruta, index] of indexables) {
    if (ruta.startsWith("/carreras") && !ruta.includes("?") && index !== enSitemap.has(ruta)) falla(ruta, index ? "indexable pero fuera del sitemap" : "noindex pero en el sitemap");
  }
  const robots = await pedir("/robots.txt");
  anotar("robots.txt declara el sitemap de carreras", robots.cuerpo.includes("/carreras/sitemap.xml"));
} else anotar("sitemap de carreras fuera de producción → 404", sm.estado === 404);

console.log(comprobaciones.join("\n"));
if (fallos.length) { console.log(`\n${fallos.length} fallos:\n${fallos.join("\n")}`); process.exitCode = 1; }
else console.log(`\nSin fallos (${titulos.size} páginas con title único).`);
