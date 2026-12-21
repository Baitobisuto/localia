#!/usr/bin/env node
// Descubrimiento recurrente de comercios: consulta OpenStreetMap (Overpass, gratuito, ODbL) por municipio y categoría,
// compara cada resultado con los negocios ya publicados (API pública o, sin ella, los lotes datos/comercios-*.json) y con
// las colas anteriores, y escribe una cola de revisión en datos/revision-comercios/. NUNCA escribe en la base de datos,
// publica, modifica ni borra negocios: lo que salga de aquí lo verifica una persona y entra por un lote + migración
// (scripts/generar-migracion-comercios.mjs).
//
// Uso: node scripts/descubrir-comercios.mjs [--municipio=el-molar] [--categoria=belleza] [--api=http://backend:8080]
// Límites: una consulta por municipio y categoría, en serie, con pausa configurable y reintentos con espera creciente.
import { readFileSync, writeFileSync, readdirSync, existsSync, mkdirSync } from "node:fs";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { buscarDuplicado, normalizarDireccion, normalizarTelefono } from "./normalizacion-comercios.mjs";

const RAIZ = new URL("..", import.meta.url).pathname;
const COLAS = join(RAIZ, "datos/revision-comercios");

// Consulta Overpass de los elementos con nombre de unas etiquetas clave=valor dentro del término municipal.
export function construirConsulta(nombreOsm, etiquetas) {
  const filtros = etiquetas.map(e => { const [k, v] = e.split("="); return `nwr(area.m)["${k}"="${v}"]["name"];`; }).join("");
  return `[out:json][timeout:60];area["boundary"="administrative"]["admin_level"="8"]["name"="${nombreOsm.replaceAll('"', "")}"]->.m;(${filtros});out center tags;`;
}

// Convierte un elemento de OSM en candidato con solo los datos presentes (nada se completa ni se deduce).
export function candidatoDesdeOsm(el, municipio, categoria) {
  const t = el.tags ?? {};
  const via = t["addr:street"], numero = t["addr:housenumber"];
  return {
    nombre: t.name, municipio, categoria,
    tipoOsm: Object.entries(t).find(([k]) => ["shop", "amenity", "healthcare", "craft"].includes(k))?.join("=") ?? null,
    direccion: via ? `${via}${numero ? `, ${numero}` : ""}` : null,
    telefono: normalizarTelefono(t.phone ?? t["contact:phone"]),
    web: t.website ?? t["contact:website"] ?? null,
    latitud: el.lat ?? el.center?.lat ?? null, longitud: el.lon ?? el.center?.lon ?? null,
    fuente: `https://www.openstreetmap.org/${el.type}/${el.id}`,
  };
}

// Clasifica candidatos: YA_PUBLICADO (coincide y no aporta diferencias), CONFLICTO (coincide por nombre o teléfono pero
// discrepa la dirección o el teléfono) o NUEVO. Negocios distintos en la misma dirección NO se consideran duplicados.
export function clasificar(candidatos, existentes) {
  return candidatos.map(c => {
    const e = buscarDuplicado(c, existentes);
    if (!e) return { ...c, estado: "NUEVO" };
    const diferencias = [];
    if (c.telefono && e.telefono && normalizarTelefono(e.telefono) !== c.telefono) diferencias.push(`teléfono ${e.telefono} ≠ ${c.telefono}`);
    if (c.direccion && e.direccion && normalizarDireccion(e.direccion) !== normalizarDireccion(c.direccion)) {
      diferencias.push(`dirección «${e.direccion}» ≠ «${c.direccion}»`);
    }
    return { ...c, estado: diferencias.length ? "CONFLICTO" : "YA_PUBLICADO", coincideCon: e.slug ?? e.nombre, diferencias };
  });
}

// Conserva la fecha de primera detección de cada fuente según las colas anteriores (actualización incremental).
export function fusionarConAnteriores(candidatos, anteriores, hoy) {
  const vistos = new Map(anteriores.flatMap(a => a.candidatos ?? []).map(c => [c.fuente, c.primeraDeteccion]));
  return candidatos.map(c => ({ ...c, primeraDeteccion: vistos.get(c.fuente) ?? hoy, ultimaDeteccion: hoy }));
}

const pausa = ms => new Promise(r => setTimeout(r, ms));

// POST a Overpass con reintentos y espera exponencial ante saturación (429/502/503/504).
async function consultarOverpass(config, consulta) {
  for (let intento = 0; intento <= config.reintentos; intento++) {
    const r = await fetch(config.overpass, { method: "POST", headers: { "User-Agent": config.userAgent,
      "Content-Type": "application/x-www-form-urlencoded" }, body: new URLSearchParams({ data: consulta }) });
    if (r.ok) return (await r.json()).elements ?? [];
    if (![429, 502, 503, 504].includes(r.status)) throw new Error(`Overpass respondió ${r.status}`);
    await pausa(config.pausaEntreConsultasMs * 2 ** intento);
  }
  throw new Error("Overpass sigue saturado tras los reintentos");
}

// Negocios publicados del municipio: API pública si responde; si no, los lotes locales versionados.
async function publicados(api, municipio) {
  if (api) {
    try {
      const r = await fetch(`${api}/api/municipios/${municipio}/comercios`);
      if (r.ok) return (await r.json()).map(c => ({ ...c, municipio }));
    } catch { /* se usa la copia local */ }
  }
  return readdirSync(join(RAIZ, "datos")).filter(f => /^comercios-.*\.json$/.test(f))
    .map(f => JSON.parse(readFileSync(join(RAIZ, "datos", f), "utf8")))
    .filter(l => l.municipio === municipio).flatMap(l => l.comercios.map(c => ({ ...c, municipio })));
}

// Ejecuta el descubrimiento según la configuración y escribe una cola por municipio; devuelve el resumen.
async function ejecutar(argumentos) {
  const opcion = n => argumentos.find(a => a.startsWith(`--${n}=`))?.split("=").slice(1).join("=");
  const config = JSON.parse(readFileSync(join(RAIZ, "datos/descubrimiento-comercios.json"), "utf8"));
  const api = opcion("api") ?? process.env.API_URL ?? null;
  const hoy = new Date().toISOString().slice(0, 10);
  const municipios = config.municipios.filter(m => !opcion("municipio") || m.slug === opcion("municipio"));
  const categorias = Object.entries(config.categorias).filter(([c]) => !opcion("categoria") || c === opcion("categoria"));
  if (!existsSync(COLAS)) mkdirSync(COLAS, { recursive: true });
  for (const m of municipios) {
    const existentes = await publicados(api, m.slug);
    const candidatos = [];
    for (const [categoria, etiquetas] of categorias) {
      const elementos = await consultarOverpass(config, construirConsulta(m.nombreOsm, etiquetas));
      candidatos.push(...elementos.filter(e => e.tags?.name).map(e => candidatoDesdeOsm(e, m.slug, categoria)));
      await pausa(config.pausaEntreConsultasMs);
    }
    const anteriores = readdirSync(COLAS).filter(f => f.startsWith(`descubrimiento-${m.slug}-`))
      .map(f => JSON.parse(readFileSync(join(COLAS, f), "utf8")));
    const clasificados = fusionarConAnteriores(clasificar(candidatos, existentes), anteriores, hoy)
      .filter(c => c.estado !== "YA_PUBLICADO");
    const salida = join(COLAS, `descubrimiento-${m.slug}-${hoy}.json`);
    writeFileSync(salida, JSON.stringify({ municipio: m.slug, generado: hoy, fuente: config.licenciaFuente,
      aviso: "Pistas sin verificar: no publicar sin una segunda fuente (ver docs/DESCUBRIMIENTO_COMERCIOS.md).",
      publicadosComparados: existentes.length, candidatos: clasificados }, null, 1) + "\n");
    console.log(`${m.slug}: ${clasificados.filter(c => c.estado === "NUEVO").length} nuevos, `
      + `${clasificados.filter(c => c.estado === "CONFLICTO").length} conflictos -> ${salida}`);
  }
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? "").href) {
  ejecutar(process.argv.slice(2)).catch(e => { console.error(e.message); process.exit(1); });
}
