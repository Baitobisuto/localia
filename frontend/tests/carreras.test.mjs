// Vertical de carreras: contrato de URLs e indexación, búsqueda normalizada, formato honesto de datos que faltan,
// calendario por recorrido (península y Canarias, cambio de hora, día completo) y JSON-LD coherente con lo visible.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createRequire } from "node:module";
import { pathToFileURL } from "node:url";

const ts = createRequire(import.meta.url)("typescript");

// Compila lib/carreras.ts y sus dependencias locales a módulos ESM temporales.
async function cargar() {
  const dir = mkdtempSync(join(tmpdir(), "carreras-"));
  for (const nombre of ["carreras", "agenda", "enlaces", "seo"]) {
    const fuente = readFileSync(new URL(`../src/lib/${nombre}.ts`, import.meta.url), "utf8");
    const js = ts.transpileModule(fuente, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
    writeFileSync(join(dir, `${nombre}.mjs`), js.replace(/from "\.\/(carreras|agenda|enlaces|seo)"/g, 'from "./$1.mjs"'));
  }
  try { return await import(pathToFileURL(join(dir, "carreras.mjs")).href); } finally { rmSync(dir, { recursive: true, force: true }); }
}

process.env.NEXT_PUBLIC_SITE_URL = "https://proximolar.es";
const c = await cargar();

const municipio = (nombre, slug, proximas = 0, lat = 40.7, lon = -3.6, nucleos = []) => ({ codigoIne: null, nombre, slug, latitud: lat, longitud: lon, proximas, nucleos });
const indice = {
  comunidades: [
    { codigoIne: "13", nombre: "Comunidad de Madrid", slug: "madrid", proximas: 9, provincias: [
      { codigoIne: "28", nombre: "Madrid", slug: "madrid", zonaHoraria: "Europe/Madrid", proximas: 9, municipios: [
        municipio("El Molar", "el-molar", 1), municipio("Torrelaguna", "torrelaguna", 1), municipio("El Boalo", "el-boalo", 1, 40.71, -3.92, [{ nombre: "Mataelpino", slug: "mataelpino", proximas: 1 }])] }] },
    { codigoIne: "05", nombre: "Canarias", slug: "canarias", proximas: 0, provincias: [
      { codigoIne: "35", nombre: "Las Palmas", slug: "las-palmas", zonaHoraria: "Atlantic/Canary", proximas: 0, municipios: [] },
      { codigoIne: "38", nombre: "Santa Cruz de Tenerife", slug: "santa-cruz-de-tenerife", zonaHoraria: "Atlantic/Canary", proximas: 0, municipios: [] }] },
    { codigoIne: "08", nombre: "Castilla-La Mancha", slug: "castilla-la-mancha", proximas: 0, provincias: [
      { codigoIne: "19", nombre: "Guadalajara", slug: "guadalajara", zonaHoraria: "Europe/Madrid", proximas: 0, municipios: [] },
      { codigoIne: "45", nombre: "Toledo", slug: "toledo", zonaHoraria: "Europe/Madrid", proximas: 0, municipios: [] }] },
  ],
  series: [{ nombre: "Circuito Iberika Trail", slug: "iberika-trail", proximas: 8 }],
  disciplinas: { ASFALTO: 0, TRAIL: 8, CROSS: 0, OBSTACULOS: 0, PISTA: 0, MIXTA: 0 }, distancias: { "5k": 0, "10k": 0, "media-maraton": 0, maraton: 0, ultra: 0 },
  proximas: 9, actualizadoEn: "2026-12-17T10:00:00Z",
};

test("contrato de URLs: provincia, comunidad multiprovincial, municipio, facetas y circuito; lo demás es 404", () => {
  assert.equal(c.resolverLanding(["madrid"], indice).tipo, "provincia");
  assert.equal(c.resolverLanding(["madrid"], indice).ambito, "Madrid");
  assert.equal(c.resolverLanding(["madrid", "trail"], indice).totalPadre, 9);
  assert.equal(c.resolverLanding(["madrid"], indice).totalPadre, undefined);
  assert.equal(c.resolverLanding(["canarias"], indice).tipo, "comunidad");
  assert.deepEqual(c.resolverLanding(["madrid", "el-molar"], indice).filtros, { provincia: "madrid", municipio: "el-molar" });
  assert.deepEqual(c.resolverLanding(["madrid", "trail"], indice).filtros, { provincia: "madrid", disciplina: "trail" });
  assert.deepEqual(c.resolverLanding(["canarias", "10k"], indice).filtros, { comunidad: "canarias", distancia: "10k" });
  assert.equal(c.resolverLanding(["trail"], indice).proximas, 8);
  assert.equal(c.resolverLanding(["circuito", "iberika-trail"], indice).ruta, "/carreras/circuito/iberika-trail");
  // Migas: la provincia de una comunidad multiprovincial pasa por la comunidad.
  assert.deepEqual(c.resolverLanding(["toledo"], indice).migas.map(m => m.ruta), ["/carreras", "/carreras/castilla-la-mancha", "/carreras/toledo"]);
  for (const ruta of [["madrid", "toledo"], ["toledo", "el-molar"], ["trail", "madrid"], ["no-existe"], ["madrid", "el-molar", "x"], ["Madrid"], ["circuito", "otro"]]) {
    assert.equal(c.resolverLanding(ruta, indice), undefined, ruta.join("/"));
  }
  assert.deepEqual(c.colisionesDeSlugs(indice), []);
});

test("contrato de URLs: temáticas, fin de semana, año y mes (nacionales y por ámbito); periodos pasados o lejanos son 404", () => {
  const hoy = "2026-12-20";
  const ind = { ...indice, tematicas: { "san-silvestre": 3, nocturna: 1, solidaria: 1, infantil: 0 }, meses: { "2026-12": 3, "2027-01": 1 } };
  const r = (s) => c.resolverLanding(s, ind, hoy);
  assert.deepEqual(r(["san-silvestre"]).filtros, { tematica: "san-silvestre" });
  assert.equal(r(["san-silvestre"]).proximas, 3);
  assert.deepEqual(r(["nocturnas"]).filtros, { tematica: "nocturna" });
  assert.deepEqual(r(["madrid", "infantiles"]).filtros, { provincia: "madrid", tematica: "infantil" });
  assert.deepEqual(r(["este-fin-de-semana"]).filtros, { cuando: "fin-de-semana" });
  assert.deepEqual(r(["2027"]).filtros, { desde: "2027-01-01", hasta: "2027-12-31" });
  assert.equal(r(["2027"]).proximas, 1);
  assert.deepEqual(r(["2027", "febrero"]).filtros, { desde: "2027-02-01", hasta: "2027-02-28" });
  assert.deepEqual(r(["2026", "diciembre"]).filtros, { desde: "2026-12-01", hasta: "2026-12-31" });
  assert.deepEqual(r(["madrid", "2027", "enero"]).filtros, { provincia: "madrid", desde: "2027-01-01", hasta: "2027-01-31" });
  assert.deepEqual(r(["madrid", "2027", "enero"]).migas.map(m => m.ruta), ["/carreras", "/carreras/madrid", "/carreras/madrid/2027", "/carreras/madrid/2027/enero"]);
  assert.equal(r(["2027", "enero"]).totalPadre, 9, "un mes no indexa si no acota al total");
  for (const ruta of [["2026", "noviembre"], ["2025"], ["2030"], ["2027", "enerox"], ["2027", "enero", "x"], ["madrid", "trail", "2027"], ["san-silvestre", "madrid"],
    ["madrid", "el-molar", "2027"], ["2027", "trail"]]) {
    assert.equal(r(ruta), undefined, ruta.join("/"));
  }
  assert.equal(c.landingIndexable(4, 1, 1, undefined, 0), false, "municipio sin carreras propias: no se indexa aunque haya cercanas");
  assert.equal(c.landingIndexable(4, 1, 1, undefined, 1), true);
});

test("indexación: solo landings con al menos 3 carreras y una página existente", () => {
  assert.equal(c.landingIndexable(3, 1, 1), true);
  assert.equal(c.landingIndexable(2, 1, 1), false);
  assert.equal(c.landingIndexable(30, 3, 2), false);
  assert.equal(c.landingIndexable(8, 1, 1, 8), false, "una faceta que no acota su ámbito duplicaría al padre");
  assert.equal(c.landingIndexable(5, 1, 1, 8), true);
  assert.equal(c.leerPagina(undefined), 1);
  for (const malo of ["0", "-1", "2.5", "abc", "01", ["2", "3"]]) assert.equal(c.leerPagina(malo), undefined, String(malo));
});

test("búsqueda libre: parámetros normalizados, radio solo con un punto y redirección a la landing equivalente", () => {
  const b = c.leerBusqueda({ lugar: "m:el-molar", radio: "50", cuando: "30-dias", disciplina: "trail", otro: "x", lat: "40.73412", lon: "-3.58071", pagina: "2" });
  assert.equal(c.busquedaPorRadio(b), true);
  assert.equal(c.urlBusqueda(b), "/carreras/buscar?lugar=m%3Ael-molar&radio=50&cuando=30-dias&disciplina=trail&pagina=2");
  const api = new URLSearchParams(c.consultaBusqueda(b));
  assert.equal(api.get("origen"), "el-molar");
  assert.equal(api.get("municipio"), null, "con radio la geografía administrativa no filtra");
  assert.equal(api.get("pagina"), "1");
  // Ubicación del dispositivo redondeada a ~1 km.
  const gps = c.leerBusqueda({ lat: "40.73412", lon: "-3.58071", radio: "25" });
  assert.equal(new URLSearchParams(c.consultaBusqueda(gps)).get("lat"), "40.73");
  // Radio con una provincia: no hay punto de origen, se filtra por la provincia.
  const provincia = c.leerBusqueda({ lugar: "p:madrid", radio: "25" });
  assert.equal(c.busquedaPorRadio(provincia), false);
  assert.equal(new URLSearchParams(c.consultaBusqueda(provincia)).get("provincia"), "madrid");
  // Valores inválidos se ignoran.
  const mala = c.leerBusqueda({ lugar: "x:<script>", radio: "33", disciplina: "natacion", desde: "2027-13", lat: "60", lon: "0" });
  assert.deepEqual(Object.keys(mala), ["pagina"]);
  // Equivalencias con landings curadas.
  assert.equal(c.landingEquivalente(c.leerBusqueda({ lugar: "p:madrid" }), indice), "/carreras/madrid");
  assert.equal(c.landingEquivalente(c.leerBusqueda({ lugar: "m:torrelaguna" }), indice), "/carreras/madrid/torrelaguna");
  assert.equal(c.landingEquivalente(c.leerBusqueda({ lugar: "p:madrid", disciplina: "trail", pagina: "2" }), indice), "/carreras/madrid/trail?pagina=2");
  assert.equal(c.landingEquivalente(c.leerBusqueda({ disciplina: "trail" }), indice), "/carreras/trail");
  assert.equal(c.landingEquivalente(c.leerBusqueda({ lugar: "p:madrid", cuando: "fin-de-semana" }), indice), undefined);
});

test("lugares: búsqueda sin tildes, núcleos como alias y contexto para desambiguar", () => {
  const opciones = c.opcionesLugar(indice);
  const buscar = texto => opciones.filter(o => o.busqueda.includes(c.normalizarTexto(texto))).map(o => o.valor);
  assert.deepEqual(buscar("MATAELPINO"), ["m:el-boalo"]);
  assert.ok(buscar("Guadalajara").includes("p:guadalajara"));
  assert.equal(opciones.find(o => o.valor === "p:madrid").contexto, "Comunidad de Madrid");
  assert.equal(opciones.find(o => o.valor === "p:toledo").contexto, "Provincia · Castilla-La Mancha");
  assert.equal(opciones.some(o => o.valor === "c:madrid"), false, "la comunidad uniprovincial no duplica a la provincia");
});

const carrera = (extra = {}) => ({
  eventoId: 7, titulo: "Iberika Trail Torrelaguna", slug: "iberika-trail-torrelaguna-2027", resumen: null, municipio: { id: 1, nombre: "Torrelaguna", slug: "torrelaguna" },
  provincia: { codigoIne: "28", nombre: "Madrid", slug: "madrid" }, comunidad: { codigoIne: "13", nombre: "Comunidad de Madrid", slug: "madrid" }, nucleo: null,
  zonaHoraria: "Europe/Madrid", fechaInicio: "2027-01-31", horaInicio: "10:20:00", fechaFin: null, lugar: "Plaza Mayor", estadoEvento: "PROGRAMADO",
  fechaInicioAnterior: null, terminado: false, disciplina: "TRAIL", tematicas: [], fechaConfirmada: true, estadoInscripcion: "DESCONOCIDO", inscripcionAbre: null,
  inscripcionCierra: null, inscripcionCierraHora: null, urlInscripcion: "https://iberikatrail.es/info/torrelaguna/inscripcion-2027", urlReglamento: null,
  urlResultados: null, nota: null, serie: { nombre: "Circuito Iberika Trail", slug: "iberika-trail", urlOficial: "https://www.iberikatrail.es/" },
  fuenteUrl: "https://iberikatrail.es/info/torrelaguna/reglamento-2027", fechaVerificacion: "2026-12-17", actualizadoEn: null, distanciaKm: null,
  ubicacionAproximada: true,
  recorridos: [
    { id: 11, nombre: "Larga 25 km", modalidad: "CARRERA", distanciaM: 25000, desnivelPositivoM: 1258, horaSalida: "10:20:00", precioMin: 32, precioMax: 40, notaPrecio: null, terreno: null, urlGpx: null, nota: null },
    { id: 12, nombre: "Fast Trail", modalidad: "CARRERA", distanciaM: null, desnivelPositivoM: null, horaSalida: "10:45:00", precioMin: 22, precioMax: 30, notaPrecio: null, terreno: null, urlGpx: null, nota: null },
    { id: 13, nombre: "Marcha senderista", modalidad: "MARCHA", distanciaM: null, desnivelPositivoM: null, horaSalida: "10:46:00", precioMin: null, precioMax: null, notaPrecio: null, terreno: null, urlGpx: null, nota: null },
  ], ...extra,
});

test("formato: lo que no consta se dice; el desnivel por km es un cálculo y solo con ambos datos", () => {
  const [larga, fast, marcha] = carrera().recorridos;
  assert.equal(c.textoDistancia(larga), "25 km");
  assert.equal(c.textoDistancia(fast), "Distancia pendiente de confirmar");
  assert.equal(c.textoDesnivel(fast), "No publicado");
  assert.equal(c.desnivelPorKm(larga), 50);
  assert.equal(c.desnivelPorKm(fast), undefined);
  assert.equal(c.textoPrecioRecorrido(larga), "32 € – 40 €");
  assert.equal(c.textoPrecioRecorrido(marcha), "Precio no publicado");
  assert.equal(c.resumenDistancias(carrera()), "25 km · 1 recorrido con distancia pendiente de confirmar");
  assert.equal(c.resumenDistancias(carrera({ recorridos: [] })), "Distancia pendiente de confirmar");
  assert.equal(c.nombreDisciplina(null), "Carrera a pie");
  assert.equal(c.recorridosCompetitivos(carrera()).length, 2, "la marcha no es una carrera");
});

test("ICS por recorrido: UID estable, TZID, avisos opcionales, día completo sin hora y escape RFC 5545", () => {
  const cr = carrera();
  const ics = c.crearIcsCarrera(cr, cr.recorridos[0], { avisos: true, ahora: new Date("2026-12-20T10:00:00Z") });
  assert.match(ics, /UID:recorrido-11@proximolar\.es\r\n/);
  assert.match(ics, /DTSTART;TZID=Europe\/Madrid:20270131T102000\r\n/);
  assert.doesNotMatch(ics, /DTEND/, "sin hora de fin publicada no se inventa duración");
  assert.equal((ics.match(/BEGIN:VALARM/g) ?? []).length, 2);
  assert.match(ics, /TRIGGER:-P7D/);
  assert.ok(ics.split("\r\n").every(l => Buffer.byteLength(l) <= 75), "líneas plegadas a 75 octetos");
  assert.ok(ics.endsWith("END:VCALENDAR\r\n"));
  assert.doesNotMatch(c.crearIcsCarrera(cr, cr.recorridos[0]), /VALARM/, "sin avisos salvo que se pidan");
  // Sin hora: evento de día completo, sin VTIMEZONE.
  const sinHora = carrera({ horaInicio: null, recorridos: [{ ...cr.recorridos[0], horaSalida: null }] });
  const todoElDia = c.crearIcsCarrera(sinHora, sinHora.recorridos[0]);
  assert.match(todoElDia, /DTSTART;VALUE=DATE:20270131\r\nDTEND;VALUE=DATE:20270201/);
  assert.doesNotMatch(todoElDia, /VTIMEZONE/);
  // Canarias: su propia zona; cancelado sin avisos.
  const canaria = carrera({ zonaHoraria: "Atlantic/Canary", estadoEvento: "CANCELADO", titulo: "Carrera; con, comas" });
  const icsCanaria = c.crearIcsCarrera(canaria, canaria.recorridos[0], { avisos: true });
  assert.match(icsCanaria, /TZID:Atlantic\/Canary/);
  assert.match(icsCanaria, /STATUS:CANCELLED/);
  assert.doesNotMatch(icsCanaria, /VALARM/);
  assert.match(icsCanaria, /SUMMARY:Carrera\\; con\\, comas/);
});

test("desfase horario: horario de verano y de invierno, península y Canarias", () => {
  assert.equal(c.desfase("2027-01-31", "10:20", "Europe/Madrid"), "+01:00");
  assert.equal(c.desfase("2027-03-28", "10:00", "Europe/Madrid"), "+02:00", "último domingo de marzo, después del cambio");
  assert.equal(c.desfase("2027-01-31", "10:20", "Atlantic/Canary"), "+00:00");
  assert.equal(c.desfase("2027-06-19", "21:45", "Atlantic/Canary"), "+01:00");
  const { outlook, google } = c.enlacesCalendario(carrera(), carrera().recorridos[0]);
  assert.match(decodeURIComponent(outlook), /startdt=2027-01-31T10:20:00\+01:00/);
  assert.match(google, /ctz=Europe%2FMadrid/);
});

test("JSON-LD: recorridos como subEvent con los mismos datos visibles; sin precio no hay offers", () => {
  const base = { "@context": "https://schema.org", "@type": "SportsEvent", name: "Iberika Trail Torrelaguna", eventStatus: "https://schema.org/EventScheduled",
    eventAttendanceMode: "https://schema.org/OfflineEventAttendanceMode", location: { "@type": "Place", name: "Plaza Mayor" } };
  const s = c.schemaCarrera(carrera(), base);
  assert.equal(s.superEvent.name, "Circuito Iberika Trail");
  assert.equal(s.subEvent.length, 3);
  assert.equal(s.subEvent[0].startDate, "2027-01-31T10:20:00+01:00");
  assert.deepEqual(s.subEvent[0].offers, { "@type": "AggregateOffer", lowPrice: 32, highPrice: 40, priceCurrency: "EUR", url: "https://iberikatrail.es/info/torrelaguna/inscripcion-2027" });
  assert.equal(s.subEvent[2]["@type"], "Event");
  assert.equal(s.subEvent[2].offers, undefined);
  assert.equal(JSON.stringify(s).includes("aggregateRating"), false);
});

test("avisos por email: solo los que permiten los datos publicados", async () => {
  const m = await cargar();
  const base = { datosRevisados: true, inscripcionAbre: null, inscripcionCierra: null, inscripcionCierraHora: null, estadoInscripcion: null };
  assert.deepEqual(m.opcionesAvisos(base).map(o => o.valor), ["CARRERA_7D", "CARRERA_24H", "CAMBIO"]);
  const completa = { ...base, inscripcionAbre: "2027-01-10", inscripcionCierra: "2027-02-20", inscripcionCierraHora: "23:59", estadoInscripcion: "PROXIMAMENTE" };
  assert.deepEqual(m.opcionesAvisos(completa).map(o => o.valor), ["APERTURA", "CARRERA_7D", "CARRERA_24H", "CIERRE_48H", "CAMBIO"]);
  assert.deepEqual(m.opcionesAvisos({ ...completa, inscripcionCierraHora: null }).map(o => o.valor), ["APERTURA", "CARRERA_7D", "CARRERA_24H", "CAMBIO"]);
  assert.deepEqual(m.opcionesAvisos({ ...completa, datosRevisados: false }).map(o => o.valor), ["CARRERA_7D", "CARRERA_24H", "CAMBIO"]);
  assert.deepEqual(m.opcionesAvisos({ ...completa, estadoInscripcion: "CERRADA" }).map(o => o.valor), ["CARRERA_7D", "CARRERA_24H", "CAMBIO"]);
  assert.ok(m.RESERVADOS.has("recordatorios"));
});

test("buscador: texto libre de «Dónde» contra el índice y la geografía oficial, sin inventar ubicación", async () => {
  const m = await cargar();
  const opciones = [
    { valor: "p:madrid", nombre: "Madrid", contexto: "Comunidad de Madrid", proximas: 5, busqueda: "madrid comunidad de madrid", tieneCoordenadas: false },
    { valor: "m:el-molar", nombre: "El Molar", contexto: "Madrid", proximas: 2, busqueda: "el molar madrid", tieneCoordenadas: true },
    { valor: "m:torrelaguna", nombre: "Torrelaguna", contexto: "Madrid", proximas: 3, busqueda: "torrelaguna madrid", tieneCoordenadas: true },
  ];
  assert.deepEqual(m.resolverTextoLugar("el molar", opciones), { lugar: "m:el-molar" });
  assert.deepEqual(m.resolverTextoLugar("TORRELAGUNA", opciones), { lugar: "m:torrelaguna" });
  assert.deepEqual(m.resolverTextoLugar("Madrid", opciones), { lugar: "p:madrid" }, "nombre exacto aunque haya más coincidencias");
  const navalafuente = { nombre: "Navalafuente", provincia: "Madrid", provinciaSlug: "madrid", slugPublicado: null };
  const r = m.resolverTextoLugar("navalafuente", opciones, [navalafuente]);
  assert.equal(r.lugar, "p:madrid");
  assert.match(r.aviso, /Navalafuente aún no tiene carreras publicadas/);
  const zaragoza = m.resolverTextoLugar("Zaragoza", opciones, [{ nombre: "Zaragoza", provincia: "Zaragoza", provinciaSlug: "zaragoza", slugPublicado: null }]);
  assert.equal(zaragoza.lugar, undefined, "sin carreras en la provincia no se inventa un ámbito");
  assert.match(zaragoza.aviso, /aún no tenemos carreras publicadas en esa provincia/);
  assert.deepEqual(m.resolverTextoLugar("villa", opciones, [{ ...navalafuente, nombre: "Villa A" }, { ...navalafuente, nombre: "Villa B" }]), {}, "ambigua: nada");
  assert.deepEqual(m.resolverTextoLugar("x", opciones), {});
});
