import type { Carrera, ComunidadIndice, Disciplina, EstadoInscripcion, IndiceCarreras, MunicipioIndice, ProvinciaIndice, Recorrido } from "./types";
import { plegar, textoIcs } from "./agenda";
import { sitio } from "./seo";

// Vertical de carreras: contrato de URLs e indexación, filtros normalizados, formato de los datos y calendario por recorrido.
// Lógica pura (sin llamadas a la API) para poder probarla con node:test.

// Mínimo de próximas carreras para que una landing sea indexable y entre en el sitemap (mismo criterio que la agenda).
export const UMBRAL_INDEXACION_CARRERAS = 3;
export const TAMANO_PAGINA_CARRERAS = 24;
export const RADIOS_KM = [25, 50, 100] as const;

export const DISCIPLINAS: { slug: string; valor: Disciplina; nombre: string; titulo: string }[] = [
  { slug: "asfalto", valor: "ASFALTO", nombre: "Asfalto", titulo: "Carreras populares en asfalto" },
  { slug: "trail", valor: "TRAIL", nombre: "Trail y montaña", titulo: "Carreras de trail y montaña" },
  { slug: "cross", valor: "CROSS", nombre: "Cross", titulo: "Carreras de cross" },
  { slug: "obstaculos", valor: "OBSTACULOS", nombre: "Obstáculos", titulo: "Carreras de obstáculos" },
  { slug: "pista", valor: "PISTA", nombre: "Pista", titulo: "Carreras en pista" },
  { slug: "mixta", valor: "MIXTA", nombre: "Mixta", titulo: "Carreras mixtas" },
];
// Tramos de distancia con landing propia (los mismos que cuenta /api/carreras/indice).
export const DISTANCIAS: { slug: string; nombre: string; titulo: string }[] = [
  { slug: "5k", nombre: "5 km", titulo: "Carreras de 5 km" },
  { slug: "10k", nombre: "10 km", titulo: "Carreras de 10 km" },
  { slug: "media-maraton", nombre: "Media maratón", titulo: "Medias maratones" },
  { slug: "maraton", nombre: "Maratón", titulo: "Maratones" },
  { slug: "ultra", nombre: "Ultra (más de 42 km)", titulo: "Ultras y carreras de más de 42 km" },
];
export const TEMATICAS: { slug: string; nombre: string }[] = [
  { slug: "nocturna", nombre: "Nocturna" }, { slug: "solidaria", nombre: "Solidaria" }, { slug: "infantil", nombre: "Infantil" },
  { slug: "san-silvestre", nombre: "San Silvestre" },
];
export const PERIODOS: { slug: string; nombre: string }[] = [
  { slug: "fin-de-semana", nombre: "Este fin de semana" }, { slug: "7-dias", nombre: "Próximos 7 días" }, { slug: "30-dias", nombre: "Próximos 30 días" },
];
// Temáticas con landing propia (slug en plural, valor del filtro de la API).
export const TEMATICAS_LANDING: { slug: string; valor: string; titulo: string }[] = [
  { slug: "san-silvestre", valor: "san-silvestre", titulo: "Carreras de San Silvestre" },
  { slug: "nocturnas", valor: "nocturna", titulo: "Carreras nocturnas" },
  { slug: "solidarias", valor: "solidaria", titulo: "Carreras solidarias" },
  { slug: "infantiles", valor: "infantil", titulo: "Carreras infantiles" },
];
export const FIN_DE_SEMANA = "este-fin-de-semana";
export const MESES = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"];
const FACETAS = new Set([...DISCIPLINAS.map(d => d.slug), ...DISTANCIAS.map(d => d.slug), ...TEMATICAS_LANDING.map(t => t.slug), FIN_DE_SEMANA]);
// Segmentos reservados bajo /carreras: rutas propias que no pueden ser geografía ni faceta.
export const RESERVADOS = new Set(["buscar", "comparar", "mis-carreras", "circuito", "sitemap.xml", "recordatorios"]);
const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

export type FiltrosLanding = { comunidad?: string; provincia?: string; municipio?: string; disciplina?: string; distancia?: string; serie?: string;
  tematica?: string; cuando?: string; desde?: string; hasta?: string };
type TipoFaceta = "disciplina" | "distancia" | "tematica" | "periodo";
export type Landing = {
  ruta: string; tipo: "nacional" | "comunidad" | "provincia" | "municipio" | "faceta" | "circuito";
  ambito: string; faceta?: { slug: string; titulo: string; tipo?: TipoFaceta }; filtros: FiltrosLanding; migas: { nombre: string; ruta: string }[];
  proximas?: number;
  // Próximas carreras del ámbito sin la faceta (solo en landings de tipo o distancia): si la faceta no acota, no se indexa.
  totalPadre?: number;
  // Filtros de la landing padre cuyo total hay que superar (un mes frente a su año): si coinciden, el mes duplica al año.
  filtrosPadre?: FiltrosLanding;
};

// Busca una provincia por slug con su comunidad.
function provincia(indice: IndiceCarreras, slug: string): { p: ProvinciaIndice; c: ComunidadIndice } | undefined {
  for (const c of indice.comunidades) for (const p of c.provincias) if (p.slug === slug) return { p, c };
  return undefined;
}

// Comunidad con varias provincias por slug (las uniprovinciales tienen el slug de su provincia y una sola página: la de la provincia).
function comunidadMultiprovincial(indice: IndiceCarreras, slug: string): ComunidadIndice | undefined {
  return indice.comunidades.find(c => c.slug === slug && c.provincias.length > 1);
}

type Faceta = { slug: string; titulo: string; tipo: TipoFaceta; filtros: FiltrosLanding; proximasNacional?: (i: IndiceCarreras) => number | undefined };

// Faceta de un segmento: tipo, distancia, temática o fin de semana (un año o un mes se resuelven aparte).
function faceta(slug: string): Faceta | undefined {
  const d = DISCIPLINAS.find(x => x.slug === slug);
  if (d) return { slug, titulo: d.titulo, tipo: "disciplina", filtros: { disciplina: slug }, proximasNacional: i => i.disciplinas[d.valor] };
  const t = DISTANCIAS.find(x => x.slug === slug);
  if (t) return { slug, titulo: t.titulo, tipo: "distancia", filtros: { distancia: slug }, proximasNacional: i => i.distancias[slug] };
  const te = TEMATICAS_LANDING.find(x => x.slug === slug);
  if (te) return { slug, titulo: te.titulo, tipo: "tematica", filtros: { tematica: te.valor }, proximasNacional: i => i.tematicas?.[te.valor] };
  if (slug === FIN_DE_SEMANA) return { slug, titulo: "Carreras este fin de semana", tipo: "periodo", filtros: { cuando: "fin-de-semana" } };
  return undefined;
}

// Año o mes de calendario como faceta de periodo: solo años entre el actual y dos más, y meses que no han terminado
// (un mes pasado no tiene próximas carreras: 404 en vez de una página vacía).
function periodo(ano: string, mes: string | undefined, hoy: string): Faceta | undefined {
  if (!/^20[0-9]{2}$/.test(ano)) return undefined;
  const a = Number(ano), actual = Number(hoy.slice(0, 4));
  if (a < actual || a > actual + 2) return undefined;
  if (mes === undefined) return { slug: ano, titulo: `Calendario de carreras ${ano}`, tipo: "periodo", filtros: { desde: `${ano}-01-01`, hasta: `${ano}-12-31` },
    proximasNacional: i => Object.entries(i.meses ?? {}).filter(([k]) => k.startsWith(ano)).reduce((n, [, v]) => n + v, 0) };
  const m = MESES.indexOf(mes);
  if (m < 0) return undefined;
  const mm = String(m + 1).padStart(2, "0"), ultimo = new Date(Date.UTC(a, m + 1, 0)).getUTCDate();
  const hasta = `${ano}-${mm}-${String(ultimo).padStart(2, "0")}`;
  if (hasta < hoy) return undefined;
  return { slug: `${ano}/${mes}`, titulo: `Carreras en ${mes} de ${ano}`, tipo: "periodo", filtros: { desde: `${ano}-${mm}-01`, hasta },
    proximasNacional: i => i.meses?.[`${ano}-${mm}`] ?? 0 };
}

// Hoy en Madrid (AAAA-MM-DD), para validar periodos.
export function hoyMadrid(ahora = new Date()): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "Europe/Madrid" }).format(ahora);
}

// Resuelve una ruta /carreras/... a su landing curada, o undefined (404). Contrato:
//   /carreras/{provincia | comunidad con varias provincias | faceta | año}      faceta = tipo, distancia, temática o este-fin-de-semana
//   /carreras/{año}/{mes}
//   /carreras/{provincia}/{municipio | faceta | año} y /carreras/{comunidad}/{faceta | año}
//   /carreras/{provincia o comunidad}/{año}/{mes}
//   /carreras/circuito/{serie}
// Las facetas se resuelven antes que los municipios; un test comprueba que ningún slug de municipio colisiona con ellas.
export function resolverLanding(segmentos: string[], indice: IndiceCarreras, hoy = hoyMadrid()): Landing | undefined {
  if (segmentos.length === 0 || segmentos.length > 3 || segmentos.some(s => !SLUG.test(s) || s.length > 120)) return undefined;
  const base = { nombre: "Carreras", ruta: "/carreras" };
  const [a, b, c] = segmentos;
  if (a === "circuito") {
    const s = b && !c ? indice.series.find(x => x.slug === b) : undefined;
    return s && { ruta: `/carreras/circuito/${s.slug}`, tipo: "circuito", ambito: s.nombre, filtros: { serie: s.slug }, proximas: s.proximas,
      migas: [base, { nombre: s.nombre, ruta: `/carreras/circuito/${s.slug}` }] };
  }
  const nacional = /^20[0-9]{2}$/.test(a) ? periodo(a, b, hoy) : (b ? undefined : faceta(a));
  if (nacional) {
    if (c || (b && !/^20[0-9]{2}$/.test(a))) return undefined;
    const ruta = `/carreras/${nacional.slug}`;
    const anoPadre = b ? [{ nombre: `Calendario ${a}`, ruta: `/carreras/${a}` }] : [];
    return { ruta, tipo: "faceta", ambito: "España", faceta: nacional, filtros: nacional.filtros, totalPadre: indice.proximas,
      ...(b ? { filtrosPadre: periodo(a, undefined, hoy)!.filtros } : {}),
      proximas: nacional.proximasNacional?.(indice), migas: [base, ...anoPadre, { nombre: nacional.titulo, ruta }] };
  }
  const pr = provincia(indice, a);
  const ca = pr ? undefined : comunidadMultiprovincial(indice, a);
  if (!pr && !ca) return undefined;
  const ambito = pr ? pr.p.nombre : ca!.nombre;
  const filtroAmbito: FiltrosLanding = pr ? { provincia: a } : { comunidad: a };
  const migasAmbito = [base, ...(pr && pr.c.provincias.length > 1 ? [{ nombre: pr.c.nombre, ruta: `/carreras/${pr.c.slug}` }] : []),
    { nombre: pr ? pr.p.nombre : ca!.nombre, ruta: `/carreras/${a}` }];
  const totalAmbito = pr ? pr.p.proximas : ca!.proximas;
  if (!b) return { ruta: `/carreras/${a}`, tipo: pr ? "provincia" : "comunidad", ambito, filtros: filtroAmbito, migas: migasAmbito, proximas: totalAmbito };
  const fb = /^20[0-9]{2}$/.test(b) ? periodo(b, c, hoy) : (c ? undefined : faceta(b));
  if (fb) {
    const ruta = `/carreras/${a}/${fb.slug}`;
    const anoPadre = c ? [{ nombre: `Calendario ${b}`, ruta: `/carreras/${a}/${b}` }] : [];
    return { ruta, tipo: "faceta", ambito, faceta: fb, filtros: { ...filtroAmbito, ...fb.filtros }, totalPadre: totalAmbito,
      ...(c ? { filtrosPadre: { ...filtroAmbito, ...periodo(b, undefined, hoy)!.filtros } } : {}),
      migas: [...migasAmbito, ...anoPadre, { nombre: fb.titulo, ruta }] };
  }
  if (c) return undefined;
  const m = pr?.p.municipios.find(x => x.slug === b);
  if (!m) return undefined;
  return { ruta: `/carreras/${a}/${b}`, tipo: "municipio", ambito: m.nombre, filtros: { provincia: a, municipio: b }, proximas: m.proximas,
    migas: [...migasAmbito, { nombre: m.nombre, ruta: `/carreras/${a}/${b}` }] };
}

// Una landing nacional de faceta o una comunidad solo aportan algo propio si sus carreras están en al menos dos provincias;
// si no, repiten la landing de esa provincia (que es la respuesta más precisa) y no se indexan.
export function requiereVariasProvincias(l: Landing): boolean {
  return l.tipo === "comunidad" || (l.tipo === "faceta" && l.ambito === "España");
}

// Consulta de la API para una landing (solo filtros conocidos, en orden estable).
export function consultaLanding(l: Landing | { filtros: FiltrosLanding }, pagina = 1, tamano = TAMANO_PAGINA_CARRERAS): string {
  const q = new URLSearchParams();
  for (const clave of ["comunidad", "provincia", "municipio", "serie", "disciplina", "distancia", "tematica", "cuando", "desde", "hasta"] as const) {
    if (l.filtros[clave]) q.set(clave, l.filtros[clave]!);
  }
  q.set("pagina", String(pagina - 1));
  q.set("tamano", String(tamano));
  return q.toString();
}

// Política de indexación de una landing curada: suficientes carreras próximas, una página existente y, si es una faceta
// (tipo o distancia), que acote de verdad su ámbito (si muestra lo mismo que el padre sería contenido duplicado). Las
// búsquedas arbitrarias (/carreras/buscar) nunca se indexan.
// Un municipio («carreras en y cerca de») es indexable con al menos una carrera propia y, sumando las cercanas, el umbral.
export function landingIndexable(total: number, pagina: number, totalPaginas: number, totalPadre?: number, propias?: number): boolean {
  return total >= UMBRAL_INDEXACION_CARRERAS && pagina >= 1 && pagina <= Math.max(1, totalPaginas)
    && (totalPadre === undefined || total < totalPadre) && (propias === undefined || propias >= 1);
}

// Página pedida (?pagina=N): entero positivo; cualquier otro valor es inválido (la página responde 404 en vez de duplicar).
export function leerPagina(valor: string | string[] | undefined): number | undefined {
  if (valor === undefined) return 1;
  if (typeof valor !== "string" || !/^[1-9][0-9]{0,3}$/.test(valor)) return undefined;
  return Number(valor);
}

// Búsqueda libre: parámetros admitidos y normalizados. lugar = c:{comunidad} | p:{provincia} | m:{municipio}.
export type Busqueda = { lugar?: string; radio?: number; lat?: number; lon?: number; cuando?: string; desde?: string; hasta?: string;
  disciplina?: string; distancia?: string; tematica?: string; abierta?: boolean; orden?: "fecha" | "distancia"; pagina: number };

const FECHA = /^\d{4}-\d{2}-\d{2}$/;
// Lee y valida los parámetros de /carreras/buscar; lo desconocido o inválido se ignora (nunca llega a la API).
export function leerBusqueda(p: Record<string, string | string[] | undefined>): Busqueda {
  const v = (k: string) => typeof p[k] === "string" ? (p[k] as string).trim() : undefined;
  const b: Busqueda = { pagina: leerPagina(v("pagina")) ?? 1 };
  const lugar = v("lugar");
  if (lugar && /^[cpm]:[a-z0-9]+(?:-[a-z0-9]+)*$/.test(lugar) && lugar.length <= 122) b.lugar = lugar;
  const radio = Number(v("radio"));
  if ((RADIOS_KM as readonly number[]).includes(radio)) b.radio = radio;
  const lat = Number(v("lat")), lon = Number(v("lon"));
  if (v("lat") && v("lon") && lat >= 27 && lat <= 44 && lon >= -19 && lon <= 5) { b.lat = Math.round(lat * 100) / 100; b.lon = Math.round(lon * 100) / 100; }
  const cuando = v("cuando");
  if (cuando && PERIODOS.some(x => x.slug === cuando)) b.cuando = cuando;
  const desde = v("desde"), hasta = v("hasta");
  if (!b.cuando && desde && FECHA.test(desde)) b.desde = desde;
  if (!b.cuando && hasta && FECHA.test(hasta)) b.hasta = hasta;
  if (b.desde && b.hasta && b.hasta < b.desde) delete b.hasta;
  const disciplina = v("disciplina");
  if (disciplina && DISCIPLINAS.some(x => x.slug === disciplina)) b.disciplina = disciplina;
  const distancia = v("distancia");
  if (distancia && DISTANCIAS.some(x => x.slug === distancia)) b.distancia = distancia;
  const tematica = v("tematica");
  if (tematica && TEMATICAS.some(x => x.slug === tematica)) b.tematica = tematica;
  if (v("abierta") === "1") b.abierta = true;
  if (v("orden") === "distancia") b.orden = "distancia";
  return b;
}

// Resuelve el texto libre de «Dónde» (sin JavaScript o sin coincidencia en la lista): primero un lugar con carreras del
// índice (nombre exacto o coincidencia única) y si no, una población oficial del INE de la lista dada (coincidencia exacta
// o única): su municipio publicado si lo hay, o su provincia. Nunca inventa ubicación: sin coincidencia clara, nada.
export function resolverTextoLugar(texto: string, opciones: OpcionLugar[], oficiales: { nombre: string; provincia: string; provinciaSlug: string; slugPublicado: string | null }[] = []):
  { lugar?: string; aviso?: string } {
  const t = normalizarTexto(texto);
  if (t.length < 2) return {};
  const exacta = opciones.filter(o => normalizarTexto(o.nombre) === t);
  const parciales = opciones.filter(o => o.busqueda.includes(t));
  const propia = exacta.length === 1 ? exacta[0] : parciales.length === 1 ? parciales[0] : undefined;
  if (propia) return { lugar: propia.valor };
  const exactas = oficiales.filter(m => normalizarTexto(m.nombre) === t);
  const m = exactas.length === 1 ? exactas[0] : oficiales.length === 1 ? oficiales[0] : undefined;
  if (!m) return {};
  if (m.slugPublicado && opciones.some(o => o.valor === `m:${m.slugPublicado}`)) return { lugar: `m:${m.slugPublicado}` };
  const provincia = opciones.find(o => o.valor === `p:${m.provinciaSlug}`);
  if (provincia) return { lugar: provincia.valor, aviso: `${m.nombre} aún no tiene carreras publicadas ni ubicación en ProxiMolar; mostramos las de la provincia de ${m.provincia}.` };
  return { aviso: `${m.nombre} (${m.provincia}) existe, pero aún no tenemos carreras publicadas en esa provincia.` };
}

// ¿La búsqueda usa un punto de origen? Solo con un municipio o con la ubicación del dispositivo (no con una provincia).
export function busquedaPorRadio(b: Busqueda): boolean {
  return Boolean(b.radio && ((b.lugar?.startsWith("m:")) || (b.lat !== undefined && b.lon !== undefined)));
}

// Parámetros de la API para una búsqueda libre. Con radio, el municipio es el origen y la geografía administrativa no filtra.
export function consultaBusqueda(b: Busqueda, tamano = TAMANO_PAGINA_CARRERAS): string {
  const q = new URLSearchParams();
  const [tipo, slug] = b.lugar ? b.lugar.split(":") : [];
  if (busquedaPorRadio(b)) {
    if (tipo === "m") q.set("origen", slug); else { q.set("lat", String(b.lat)); q.set("lon", String(b.lon)); }
    q.set("radio", String(b.radio));
    if (b.orden === "distancia") q.set("orden", "distancia");
  } else if (tipo) q.set(({ c: "comunidad", p: "provincia", m: "municipio" } as Record<string, string>)[tipo], slug);
  if (b.cuando) q.set("cuando", b.cuando);
  if (b.desde) q.set("desde", b.desde);
  if (b.hasta) q.set("hasta", b.hasta);
  if (b.disciplina) q.set("disciplina", b.disciplina);
  if (b.distancia) q.set("distancia", b.distancia);
  if (b.tematica) q.set("tematica", b.tematica);
  if (b.abierta) q.set("inscripcionAbierta", "true");
  q.set("pagina", String(b.pagina - 1));
  q.set("tamano", String(tamano));
  return q.toString();
}

// URL pública normalizada de una búsqueda (para compartir, paginar y volver atrás), con los parámetros en orden estable.
export function urlBusqueda(b: Busqueda, pagina = b.pagina): string {
  const q = new URLSearchParams();
  if (b.lugar) q.set("lugar", b.lugar);
  if (b.radio) q.set("radio", String(b.radio));
  if (b.lat !== undefined && b.lon !== undefined && !b.lugar?.startsWith("m:")) { q.set("lat", String(b.lat)); q.set("lon", String(b.lon)); }
  for (const k of ["cuando", "desde", "hasta", "disciplina", "distancia", "tematica"] as const) if (b[k]) q.set(k, String(b[k]));
  if (b.abierta) q.set("abierta", "1");
  if (b.orden === "distancia") q.set("orden", "distancia");
  if (pagina > 1) q.set("pagina", String(pagina));
  const s = q.toString();
  return s ? `/carreras/buscar?${s}` : "/carreras";
}

// Si una búsqueda libre equivale exactamente a una landing curada, su ruta (para redirigir y no duplicar contenido).
export function landingEquivalente(b: Busqueda, indice: IndiceCarreras): string | undefined {
  if (b.radio || b.lat !== undefined || b.cuando || b.desde || b.hasta || b.tematica || b.abierta || b.orden || (b.disciplina && b.distancia)) return undefined;
  const facetaSlug = b.disciplina ?? b.distancia;
  const [tipo, slug] = b.lugar ? b.lugar.split(":") : [];
  let segmentos: string[] = [];
  if (!tipo) segmentos = facetaSlug ? [facetaSlug] : [];
  else if (tipo === "m") {
    if (facetaSlug) return undefined;
    const p = indice.comunidades.flatMap(c => c.provincias).find(x => x.municipios.some(m => m.slug === slug));
    if (!p) return undefined;
    segmentos = [p.slug, slug];
  } else segmentos = facetaSlug ? [slug, facetaSlug] : [slug];
  if (segmentos.length === 0) return b.pagina > 1 ? undefined : "/carreras";
  const l = resolverLanding(segmentos, indice);
  return l && (b.pagina > 1 ? `${l.ruta}?pagina=${b.pagina}` : l.ruta);
}

// Colisiones entre slugs de municipio, facetas y rutas reservadas (deben ser ninguna; lo comprueba un test y el sitemap).
export function colisionesDeSlugs(indice: IndiceCarreras): string[] {
  const municipios = indice.comunidades.flatMap(c => c.provincias.flatMap(p => p.municipios.map(m => m.slug)));
  const primerNivel = indice.comunidades.flatMap(c => [c.slug, ...c.provincias.map(p => p.slug)]);
  return [...municipios, ...primerNivel].filter(s => FACETAS.has(s) || RESERVADOS.has(s));
}

// Normaliza para buscar sin tildes ni mayúsculas («Torrelaguna» = «torrelaguna», «Rascafria» = «Rascafría»).
export function normalizarTexto(texto: string): string {
  return texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
}

// Opciones de lugar para el buscador: comunidades, provincias, municipios y núcleos, con su contexto para desambiguar.
export type OpcionLugar = { valor: string; nombre: string; contexto: string; proximas: number; busqueda: string; tieneCoordenadas: boolean };
export function opcionesLugar(indice: IndiceCarreras): OpcionLugar[] {
  const opciones: OpcionLugar[] = [];
  const opcion = (valor: string, nombre: string, contexto: string, proximas: number, alias = "", tieneCoordenadas = false) =>
    opciones.push({ valor, nombre, contexto, proximas, busqueda: normalizarTexto(`${nombre} ${alias} ${contexto}`), tieneCoordenadas });
  for (const c of indice.comunidades) {
    if (c.provincias.length > 1) opcion(`c:${c.slug}`, c.nombre, "Comunidad autónoma", c.proximas);
    for (const p of c.provincias) {
      opcion(`p:${p.slug}`, p.nombre, c.provincias.length > 1 ? `Provincia · ${c.nombre}` : c.nombre, p.proximas);
      for (const m of p.municipios) {
        opcion(`m:${m.slug}`, m.nombre, `${p.nombre}`, m.proximas, m.nucleos.map(n => n.nombre).join(" "), m.latitud != null && m.longitud != null);
      }
    }
  }
  return opciones;
}

// Municipio del índice por slug, con su provincia.
export function municipioDelIndice(indice: IndiceCarreras, slug: string): { m: MunicipioIndice; p: ProvinciaIndice } | undefined {
  for (const c of indice.comunidades) for (const p of c.provincias) { const m = p.municipios.find(x => x.slug === slug); if (m) return { m, p }; }
  return undefined;
}

// ---- Formato de datos (siempre explícito cuando no consta) ----

const numero = new Intl.NumberFormat("es-ES", { maximumFractionDigits: 2 });

export function textoDistancia(r: Pick<Recorrido, "distanciaM">): string {
  return r.distanciaM == null ? DISTANCIA_PENDIENTE : `${numero.format(r.distanciaM / 1000)} km`;
}

export function textoDesnivel(r: Pick<Recorrido, "desnivelPositivoM">): string {
  return r.desnivelPositivoM == null ? "No publicado" : `${numero.format(r.desnivelPositivoM)} m+`;
}

// Desnivel positivo por km, calculado (no oficial) solo si constan distancia y desnivel.
export function desnivelPorKm(r: Pick<Recorrido, "distanciaM" | "desnivelPositivoM">): number | undefined {
  if (r.distanciaM == null || r.desnivelPositivoM == null || r.distanciaM <= 0) return undefined;
  return Math.round(r.desnivelPositivoM / (r.distanciaM / 1000));
}

export function textoPrecioRecorrido(r: Pick<Recorrido, "precioMin" | "precioMax">): string {
  if (r.precioMin == null) return "Precio no publicado";
  const min = `${numero.format(r.precioMin)} €`;
  if (r.precioMax == null || r.precioMax === r.precioMin) return min;
  return `${min} – ${numero.format(r.precioMax)} €`;
}

export function textoHora(hora: string | null): string | undefined {
  return hora ? hora.slice(0, 5) : undefined;
}

export const TEXTO_INSCRIPCION: Record<EstadoInscripcion, string> = {
  DESCONOCIDO: "Inscripción: consulta la web oficial", PROXIMAMENTE: "Inscripción próximamente", ABIERTA: "Inscripción abierta",
  CERRADA: "Inscripción cerrada", COMPLETA: "Dorsales agotados",
};

// Nombre visible del tipo; sin tipo publicado se dice solo lo que consta: que es una carrera a pie.
export function nombreDisciplina(d: Disciplina | null): string {
  if (!d) return "Carrera a pie";
  return DISCIPLINAS.find(x => x.valor === d)?.nombre ?? d;
}

export const DISTANCIA_PENDIENTE = "Distancia pendiente de confirmar";

// Recorridos competitivos (las marchas no son carreras: se muestran aparte y no se comparan).
export function recorridosCompetitivos(c: Pick<Carrera, "recorridos">): Recorrido[] {
  return c.recorridos.filter(r => r.modalidad === "CARRERA");
}

// Resumen de distancias de una edición para tarjetas: «9 y 25 km + Fast Trail», solo con las publicadas. Sin recorridos
// publicados, la distancia está pendiente (nunca se supone); con solo marchas no hay resumen de carrera.
export function resumenDistancias(c: Pick<Carrera, "recorridos">): string | undefined {
  if (c.recorridos.length === 0) return DISTANCIA_PENDIENTE;
  const rs = recorridosCompetitivos(c);
  if (rs.length === 0) return undefined;
  const conDistancia = rs.filter(r => r.distanciaM != null).sort((a, b) => a.distanciaM! - b.distanciaM!).map(r => numero.format(r.distanciaM! / 1000));
  const sin = rs.length - conDistancia.length;
  const lista = conDistancia.length > 1 ? `${conDistancia.slice(0, -1).join(", ")} y ${conDistancia.at(-1)} km` : conDistancia.length ? `${conDistancia[0]} km` : "";
  const extra = sin > 0 ? (conDistancia.length ? `${sin} ${sin === 1 ? "recorrido" : "recorridos"} con distancia pendiente de confirmar` : DISTANCIA_PENDIENTE) : "";
  return [lista, extra].filter(Boolean).join(" · ");
}

// ---- Calendario por recorrido ----

const VTIMEZONE: Record<string, string[]> = {
  "Europe/Madrid": ["BEGIN:VTIMEZONE", "TZID:Europe/Madrid",
    "BEGIN:STANDARD", "DTSTART:19701025T030000", "RRULE:FREQ=YEARLY;BYMONTH=10;BYDAY=-1SU", "TZOFFSETFROM:+0200", "TZOFFSETTO:+0100", "TZNAME:CET", "END:STANDARD",
    "BEGIN:DAYLIGHT", "DTSTART:19700329T020000", "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=-1SU", "TZOFFSETFROM:+0100", "TZOFFSETTO:+0200", "TZNAME:CEST", "END:DAYLIGHT",
    "END:VTIMEZONE"],
  "Atlantic/Canary": ["BEGIN:VTIMEZONE", "TZID:Atlantic/Canary",
    "BEGIN:STANDARD", "DTSTART:19701025T020000", "RRULE:FREQ=YEARLY;BYMONTH=10;BYDAY=-1SU", "TZOFFSETFROM:+0100", "TZOFFSETTO:+0000", "TZNAME:WET", "END:STANDARD",
    "BEGIN:DAYLIGHT", "DTSTART:19700329T010000", "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=-1SU", "TZOFFSETFROM:+0000", "TZOFFSETTO:+0100", "TZNAME:WEST", "END:DAYLIGHT",
    "END:VTIMEZONE"],
};

function zonaValida(zona: string): "Europe/Madrid" | "Atlantic/Canary" {
  return zona === "Atlantic/Canary" ? "Atlantic/Canary" : "Europe/Madrid";
}

// Desfase horario («+01:00», «+00:00»…) de una zona en una fecha y hora locales concretas.
export function desfase(fechaIso: string, hora: string, zona: string): string {
  const aprox = new Date(`${fechaIso}T${hora.slice(0, 5)}:00Z`);
  const nombre = new Intl.DateTimeFormat("en-US", { timeZone: zonaValida(zona), timeZoneName: "longOffset" }).formatToParts(aprox).find(p => p.type === "timeZoneName")?.value ?? "GMT";
  const m = nombre.match(/GMT([+-]\d{2}):?(\d{2})?/);
  return m ? `${m[1]}:${m[2] ?? "00"}` : "+00:00";
}

// Inicio de un recorrido: su hora de salida, o la de la edición; sin hora, solo la fecha (evento de día completo).
export function inicioRecorrido(c: Pick<Carrera, "fechaInicio" | "horaInicio">, r?: Pick<Recorrido, "horaSalida">): { fecha: string; hora?: string } {
  const hora = r?.horaSalida ?? c.horaInicio;
  return hora ? { fecha: c.fechaInicio, hora: hora.slice(0, 5) } : { fecha: c.fechaInicio };
}

function diaSiguiente(fechaIso: string): string {
  const d = new Date(`${fechaIso}T12:00:00Z`);
  d.setUTCDate(d.getUTCDate() + 1);
  return d.toISOString().slice(0, 10);
}

export function rutaFicha(c: Pick<Carrera, "municipio" | "slug">): string {
  return `/${c.municipio.slug}/agenda/${c.slug}`;
}

// Descripción del calendario: recorrido, datos publicados, enlaces y aviso de confirmar en la web oficial.
function descripcionCalendario(c: Carrera, r: Recorrido | undefined): string {
  const url = new URL(rutaFicha(c), sitio).href;
  const datos = r ? [r.nombre, r.distanciaM != null ? textoDistancia(r) : undefined, r.desnivelPositivoM != null ? textoDesnivel(r) : undefined,
    r.precioMin != null ? textoPrecioRecorrido(r) : undefined].filter(Boolean).join(" · ") : undefined;
  return [datos, c.urlInscripcion ? `Inscripción oficial: ${c.urlInscripcion}` : undefined, `Ficha en ProxiMolar: ${url}`,
    "Confirma horarios y condiciones en la web oficial de la organización."].filter(Boolean).join("\n");
}

function lugarCalendario(c: Carrera): string {
  return [c.lugar, c.nucleo, c.municipio.nombre, c.provincia?.nombre].filter(Boolean).join(", ");
}

// Fichero iCalendar (RFC 5545) de una edición o de uno de sus recorridos. UID estable por recorrido (o por edición), hora
// local con su VTIMEZONE (península o Canarias), día completo si no hay hora y sin fin inventado. Avisos opcionales: 7 días
// y 24 horas antes (VALARM; cada aplicación decide si los respeta).
export function crearIcsCarrera(c: Carrera, r: Recorrido | undefined, opciones: { avisos?: boolean; ahora?: Date } = {}): string {
  const zona = zonaValida(c.zonaHoraria);
  const inicio = inicioRecorrido(c, r);
  const url = new URL(rutaFicha(c), sitio).href;
  const fechaIcs = (f: string) => f.replaceAll("-", "");
  const lineas = [
    "BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//ProxiMolar//Carreras//ES", "CALSCALE:GREGORIAN", "METHOD:PUBLISH",
    ...(inicio.hora ? VTIMEZONE[zona] : []),
    "BEGIN:VEVENT", `UID:${r ? `recorrido-${r.id}` : `evento-${c.eventoId}`}@${sitio.host}`,
    `DTSTAMP:${(opciones.ahora ?? new Date()).toISOString().replace(/[-:]/g, "").slice(0, 15)}Z`,
    ...(inicio.hora
      ? [`DTSTART;TZID=${zona}:${fechaIcs(inicio.fecha)}T${inicio.hora.replace(":", "")}00`]
      : [`DTSTART;VALUE=DATE:${fechaIcs(inicio.fecha)}`, `DTEND;VALUE=DATE:${fechaIcs(diaSiguiente(c.fechaFin ?? c.fechaInicio))}`]),
    `SUMMARY:${textoIcs(r ? `${c.titulo} · ${r.nombre}` : c.titulo)}`,
    `DESCRIPTION:${textoIcs(descripcionCalendario(c, r))}`,
    `LOCATION:${textoIcs(lugarCalendario(c))}`, `URL:${url}`,
    `STATUS:${c.estadoEvento === "CANCELADO" ? "CANCELLED" : c.estadoEvento === "APLAZADO" ? "TENTATIVE" : "CONFIRMED"}`,
    ...(opciones.avisos && c.estadoEvento !== "CANCELADO" ? [
      "BEGIN:VALARM", "ACTION:DISPLAY", `DESCRIPTION:${textoIcs(`En 7 días: ${c.titulo}`)}`, "TRIGGER:-P7D", "END:VALARM",
      "BEGIN:VALARM", "ACTION:DISPLAY", `DESCRIPTION:${textoIcs(`Mañana: ${c.titulo}`)}`, "TRIGGER:-P1D", "END:VALARM"] : []),
    "END:VEVENT", "END:VCALENDAR",
  ];
  return lineas.map(plegar).join("\r\n") + "\r\n";
}

// Enlaces para añadir a Google Calendar y Outlook (sin cuentas ni permisos: la persona confirma en su calendario).
export function enlacesCalendario(c: Carrera, r: Recorrido | undefined): { google: string; outlook: string } {
  const inicio = inicioRecorrido(c, r);
  const titulo = r ? `${c.titulo} · ${r.nombre}` : c.titulo;
  const detalles = descripcionCalendario(c, r), lugar = lugarCalendario(c);
  const zona = zonaValida(c.zonaHoraria);
  const compacta = inicio.hora ? `${inicio.fecha.replaceAll("-", "")}T${inicio.hora.replace(":", "")}00` : inicio.fecha.replaceAll("-", "");
  const google = new URLSearchParams({ action: "TEMPLATE", text: titulo, details: detalles, location: lugar,
    dates: inicio.hora ? `${compacta}/${compacta}` : `${compacta}/${diaSiguiente(c.fechaFin ?? c.fechaInicio).replaceAll("-", "")}`, ...(inicio.hora ? { ctz: zona } : {}) });
  const iso = inicio.hora ? `${inicio.fecha}T${inicio.hora}:00${desfase(inicio.fecha, inicio.hora, zona)}` : inicio.fecha;
  const outlook = new URLSearchParams({ subject: titulo, body: detalles, location: lugar,
    startdt: iso, enddt: inicio.hora ? iso : diaSiguiente(c.fechaFin ?? c.fechaInicio), ...(inicio.hora ? {} : { allday: "true" }) });
  return { google: `https://calendar.google.com/calendar/render?${google}`, outlook: `https://outlook.live.com/calendar/0/action/compose?${outlook}` };
}

// ---- Datos estructurados ----

// Recorridos como subEvent del SportsEvent de la ficha y la serie como superEvent, solo con datos publicados. Las marchas
// son Event (no competitivas). Sin precio publicado no hay offers. La región de la dirección es la comunidad autónoma de
// la carrera (la agenda la fija en la Comunidad de Madrid, que no vale para carreras de otras comunidades).
export function schemaCarrera(c: Carrera, eventoSchema: Record<string, unknown>): Record<string, unknown> {
  const url = new URL(rutaFicha(c), sitio).href;
  const lugar = eventoSchema.location as { address?: Record<string, unknown> } | undefined;
  const location = lugar?.address && c.comunidad ? { ...lugar, address: { ...lugar.address, addressRegion: c.comunidad.nombre } } : lugar;
  const zona = zonaValida(c.zonaHoraria);
  const fechaHora = (r: Recorrido) => { const i = inicioRecorrido(c, r); return i.hora ? `${i.fecha}T${i.hora}:00${desfase(i.fecha, i.hora, zona)}` : i.fecha; };
  return {
    ...eventoSchema,
    ...(location ? { location } : {}),
    "@type": "SportsEvent",
    sport: c.disciplina === "TRAIL" ? "Trail running" : "Running",
    ...(c.serie ? { superEvent: { "@type": "EventSeries", name: c.serie.nombre, ...(c.serie.urlOficial ? { url: c.serie.urlOficial } : {}) } } : {}),
    ...(c.recorridos.length ? { subEvent: c.recorridos.map(r => ({
      "@type": r.modalidad === "CARRERA" ? "SportsEvent" : "Event", "@id": `${url}#recorrido-${r.id}`, name: `${c.titulo} · ${r.nombre}`,
      startDate: fechaHora(r), eventStatus: eventoSchema.eventStatus, eventAttendanceMode: eventoSchema.eventAttendanceMode,
      location,
      ...(r.precioMin != null ? { offers: r.precioMax != null && r.precioMax !== r.precioMin
        ? { "@type": "AggregateOffer", lowPrice: r.precioMin, highPrice: r.precioMax, priceCurrency: "EUR", ...(c.urlInscripcion ? { url: c.urlInscripcion } : {}) }
        : { "@type": "Offer", price: r.precioMin, priceCurrency: "EUR", ...(c.urlInscripcion ? { url: c.urlInscripcion } : {}) } } : {}),
    })) } : {}),
  };
}

// Mes y año de una fecha («enero de 2027») para agrupar listados.
export function mesCarrera(fechaIso: string): string {
  const t = new Intl.DateTimeFormat("es-ES", { month: "long", year: "numeric", timeZone: "UTC" }).format(new Date(`${fechaIso}T12:00:00Z`));
  return t.charAt(0).toUpperCase() + t.slice(1);
}

// Años que cubre un listado («2026-2027»), para títulos con datos reales; vacío si no hay carreras.
export function anosListado(cs: Pick<Carrera, "fechaInicio">[]): string {
  const anos = [...new Set(cs.map(c => c.fechaInicio.slice(0, 4)))].sort();
  return anos.length === 0 ? "" : anos.length === 1 ? anos[0] : `${anos[0]}-${anos.at(-1)}`;
}

// Avisos por email que admiten los datos publicados de una carrera: fecha (7 días y 24 h) y cambios siempre; apertura y
// cierre de inscripción solo con la capa revisada y la fecha (y hora, en el cierre) publicadas.
export function opcionesAvisos(c: Pick<Carrera, "datosRevisados" | "inscripcionAbre" | "inscripcionCierra" | "inscripcionCierraHora" | "estadoInscripcion">): { valor: string; texto: string }[] {
  const r = [{ valor: "CARRERA_7D", texto: "Una semana antes" }, { valor: "CARRERA_24H", texto: "El día antes" }, { valor: "CAMBIO", texto: "Si cambia la fecha o se cancela" }];
  const cerrada = c.estadoInscripcion === "CERRADA" || c.estadoInscripcion === "COMPLETA";
  if (c.datosRevisados && !cerrada && c.inscripcionAbre && c.estadoInscripcion !== "ABIERTA") r.unshift({ valor: "APERTURA", texto: "Cuando abra la inscripción" });
  if (c.datosRevisados && !cerrada && c.inscripcionCierra && c.inscripcionCierraHora) r.splice(r.length - 1, 0, { valor: "CIERRE_48H", texto: "48 horas antes del cierre de inscripción" });
  return r;
}

