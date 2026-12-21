// Fechas, imagen y datos estructurados de la agenda: lo visible y el JSON-LD deben decir lo mismo y no inventar nada.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createRequire } from "node:module";
import { pathToFileURL } from "node:url";

const ts = createRequire(import.meta.url)("typescript");

// Compila lib/agenda.ts con sus dependencias locales (enlaces y seo) a módulos ESM temporales.
async function cargarAgenda() {
  const dir = mkdtempSync(join(tmpdir(), "agenda-"));
  for (const nombre of ["agenda", "enlaces", "seo"]) {
    const fuente = readFileSync(new URL(`../src/lib/${nombre}.ts`, import.meta.url), "utf8");
    const js = ts.transpileModule(fuente, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
    writeFileSync(join(dir, `${nombre}.mjs`), js.replace(/from "\.\/(agenda|enlaces|seo)"/g, 'from "./$1.mjs"'));
  }
  try { return await import(pathToFileURL(join(dir, "agenda.mjs")).href); } finally { rmSync(dir, { recursive: true, force: true }); }
}

process.env.NEXT_PUBLIC_SITE_URL = "https://proximolar.es";
process.env.MEDIA_URL_PUBLICA = "https://api.proximolar.es/media";
const agenda = await cargarAgenda();

const belen = { id: 1, titulo: "XVIII Belén Viviente", slug: "belen", resumen: "Representación en las bodegas.", descripcion: "Sábado de 18:00 a 22:00 h y domingo de 18:00 a 21:00 h.",
  municipio: { id: 1, nombre: "El Molar", slug: "el-molar" }, categoria: { id: 1, nombre: "Tradiciones", slug: "tradiciones" },
  fechaInicio: "2026-12-19", horaInicio: "18:00:00", fechaFin: "2026-12-20", horaFin: "21:00:00", lugar: "Bodegas de El Charcón", direccion: null,
  gratuito: true, precio: null, estadoEvento: "PROGRAMADO", fechaInicioAnterior: null, imagenUrl: null, imagenCredito: null, destacado: false,
  finEfectivo: "2026-12-20T20:00:00Z", terminado: false, latitud: null, longitud: null, organizador: null, urlInformacion: null, urlEntradas: null,
  accesibilidad: null, notaEstado: null, fuenteNombre: "Ayuntamiento de El Molar", fuenteUrl: "https://elmolar.org/noticias/belen/", fechaConsulta: "2026-12-12", actualizadoEn: "2026-12-12T10:00:00Z" };

test("un evento de varios días no presenta la hora de cierre del último día como horario diario", () => {
  const texto = agenda.textoFechaEvento(belen);
  assert.equal(texto, "Del sábado, 19 de diciembre (18:00) al domingo, 20 de diciembre");
  assert.doesNotMatch(texto, /21:00/);
  assert.equal(agenda.textoFechaEvento({ ...belen, fechaFin: null, horaFin: "20:00:00" }), "Sábado, 19 de diciembre · 18:00–20:00");
});

test("sin hora de fin, el calendario no inventa una duración", () => {
  const url = new URL(agenda.enlaceGoogleCalendar({ ...belen, fechaFin: null, horaFin: null }));
  const [inicio, fin] = url.searchParams.get("dates").split("/");
  assert.equal(inicio, fin);
});

test("el JSON-LD del Belén usa el inicio del primer día y el cierre del último, sin organizador inventado y con la tarjeta propia como imagen", () => {
  const s = agenda.crearSchemaEvento(belen, new Date("2026-12-12T12:00:00Z"));
  assert.equal(s.startDate, "2026-12-19T18:00:00+01:00");
  assert.equal(s.endDate, "2026-12-20T21:00:00+01:00");
  assert.equal(s.organizer, undefined);
  assert.equal(s.performer, undefined);
  assert.deepEqual(s.image, ["https://proximolar.es/el-molar/agenda/belen/tarjeta.png"]);
  assert.equal(s.description, "Representación en las bodegas.");
  assert.equal(s.location.name, "Bodegas de El Charcón");
  assert.deepEqual(s.offers && { price: s.offers.price, currency: s.offers.priceCurrency }, { price: 0, currency: "EUR" });
  assert.equal(agenda.crearSchemaEvento({ ...belen, lugar: null }, new Date("2026-12-12T12:00:00Z")).location.name, "El Molar");
  assert.equal(agenda.crearSchemaEvento({ ...belen, fuenteUrl: null }), null);
});

test("sin resumen la descripción se compone solo con lo que muestra la ficha; sin precio conocido no hay offers", () => {
  const s = agenda.crearSchemaEvento({ ...belen, resumen: null, descripcion: null, gratuito: null, precio: null }, new Date("2026-12-12T12:00:00Z"));
  assert.equal(s.description, `Tradiciones: XVIII Belén Viviente. ${agenda.textoFechaEvento(belen)} en Bodegas de El Charcón, El Molar.`);
  assert.equal(s.offers, undefined);
  assert.equal(s.isAccessibleForFree, undefined);
});

test("un tramo explícito de precios es AggregateOffer; un texto abierto no se interpreta", () => {
  const ahora = new Date("2026-12-12T12:00:00Z");
  const s = agenda.crearSchemaEvento({ ...belen, gratuito: null, precio: "6 € anticipada, 8 € en taquilla" }, ahora);
  assert.deepEqual({ ...s.offers, url: undefined }, { "@type": "AggregateOffer", lowPrice: 6, highPrice: 8, offerCount: 2, priceCurrency: "EUR", url: undefined });
  assert.equal(agenda.crearSchemaEvento({ ...belen, gratuito: null, precio: "Desde 6 € hasta 8 €" }, ahora).offers, undefined);
  assert.equal(agenda.crearSchemaEvento({ ...belen, gratuito: false, precio: "12 €" }, ahora).offers.price, 12);
});

test("solo se muestran imágenes de evento alojadas en ProxiMolar, nunca enlaces externos", () => {
  assert.equal(agenda.imagenEvento("https://elmolar.org/wp-content/cartel.jpg"), undefined);
  assert.equal(agenda.imagenEvento("http://api.proximolar.es/media/abc.webp"), undefined);
  assert.equal(agenda.imagenEvento("https://api.proximolar.es/media/0123456789abcdef0123456789abcdef-1280.webp"), "https://api.proximolar.es/media/0123456789abcdef0123456789abcdef-1280.webp");
  assert.equal(agenda.imagenEvento("/images/el-molar/plaza-mayor-ayuntamiento-2021-1280.webp"), "/images/el-molar/plaza-mayor-ayuntamiento-2021-1280.webp");
  assert.equal(agenda.imagenEvento("/images/../secreto"), undefined);
  assert.equal(agenda.imagenEvento("/images/%2e%2e/x.webp"), undefined);
  assert.equal(agenda.imagenEvento("//evil.example/x.webp"), undefined);
  assert.equal(agenda.imagenEvento("https://api.proximolar.es/api/eventos"), undefined);
  assert.equal(agenda.imagenEvento("https://api.proximolar.es/media/0123456789abcdef0123456789abcdef-1280.webp?x=1"), undefined);
  assert.equal(agenda.imagenEvento("https://api.proximolar.es/mediax/0123456789abcdef0123456789abcdef-1280.webp"), undefined);
  const conCartelExterno = agenda.crearSchemaEvento({ ...belen, imagenUrl: "https://elmolar.org/cartel.jpg" }, new Date("2026-12-12T12:00:00Z"));
  assert.deepEqual(conCartelExterno.image, ["https://proximolar.es/el-molar/agenda/belen/tarjeta.png"]);
});

test("cada categoría tiene ilustración propia y las desconocidas usan la genérica", () => {
  assert.equal(agenda.visualCategoria("musica").icono, "music");
  assert.equal(agenda.visualCategoria("inexistente").icono, "calendar");
  assert.deepEqual(agenda.diaYMes("2027-01-05"), { semana: "mar", dia: "5", mes: "ene" });
  assert.equal(agenda.mesDeFecha("2026-12-19"), "diciembre de 2026");
});

test("todas las escenas ilustradas a las que pueden apuntar las tarjetas existen como fichero estático", async () => {
  const { readdirSync } = await import("node:fs");
  const ficheros = new Set(readdirSync(new URL("../public/escenas/", import.meta.url)));
  const tipos = ["sierra", "fiesta", "musica", "escenario", "cine", "mercado", "mesa", "galeria", "infantil", "deporte", "pueblo", "letras"];
  for (const t of tipos) for (let p = 0; p < 3; p++) for (let v = 0; v < 4; v++) assert.ok(ficheros.has(`${t}-${p}-${v}.svg`), `${t}-${p}-${v}.svg`);
  for (const f of ficheros) {
    const svg = readFileSync(new URL(`../public/escenas/${f}`, import.meta.url), "utf8");
    assert.doesNotMatch(svg, /<script|href=|xlink|<image|<foreignObject|url\((?!#)/i, f);
    assert.equal(svg.match(/https?:\/\/[^"]+/g).join(), "http://www.w3.org/2000/svg", f);
  }
});

test("la agenda agrupa por mes (un grupo por mes, no uno por plan) y por día en el fin de semana", () => {
  const p = f => ({ fechaInicio: f });
  const grupos = agenda.agruparPlanes([p("2026-12-13"), p("2026-12-19"), p("2026-12-20"), p("2027-01-05")], "proximos");
  assert.deepEqual(grupos.map(g => [g.titulo, g.eventos.length]), [["Diciembre de 2026", 3], ["Enero de 2027", 1]]);
  const finde = agenda.agruparPlanes([p("2026-12-19"), p("2026-12-19"), p("2026-12-20"), p("2026-12-20")], "fin-de-semana");
  assert.deepEqual(finde.map(g => [g.titulo, g.eventos.length]), [["Sábado, 19 de diciembre", 2], ["Domingo, 20 de diciembre", 2]]);
  assert.equal(agenda.agruparPlanes([p("2026-12-13"), p("2027-01-05")], "proximos").length, 1);
  assert.equal(agenda.agruparPlanes([p("2026-12-13"), p("2026-12-13"), p("2026-12-13"), p("2027-01-05")], "hoy")[0].titulo, undefined);
});

test("la agenda de un pueblo sugiere los pueblos con planes más cercanos y sin coordenadas no sugiere nada", () => {
  const municipios = [
    { slug: "el-molar", nombre: "El Molar", latitud: 40.735, longitud: -3.581389 },
    { slug: "venturada", nombre: "Venturada", latitud: 40.798889, longitud: -3.621667 },
    { slug: "rascafria", nombre: "Rascafría", latitud: 40.904722, longitud: -3.879444 },
    { slug: "pedrezuela", nombre: "Pedrezuela", latitud: 40.743889, longitud: -3.600833 },
    { slug: "sin-coordenadas", nombre: "Sin coordenadas" },
  ];
  const resumen = [{ municipio: "venturada", proximos: 2 }, { municipio: "rascafria", proximos: 5 }, { municipio: "pedrezuela", proximos: 0 },
    { municipio: "sin-coordenadas", proximos: 3 }];
  const cerca = agenda.pueblosCercanos("el-molar", municipios, resumen);
  assert.deepEqual(cerca.map(m => m.slug), ["venturada", "rascafria"], "ordenados por distancia, solo con planes y con coordenadas");
  assert.ok(cerca[0].km > 7 && cerca[0].km < 9);
  assert.deepEqual(agenda.pueblosCercanos("sin-coordenadas", municipios, resumen), []);
});

test("las pruebas de la categoría Deporte se marcan como SportsEvent con su tramo de precios", () => {
  const carrera = { ...belen, categoria: { id: 7, nombre: "Deporte", slug: "deporte" }, gratuito: false,
    precio: "Corta: 29 € federados o 32 €; larga: 37 € federados o 40 € (más gastos de gestión)" };
  const s = agenda.crearSchemaEvento(carrera, new Date("2026-12-12T12:00:00Z"));
  assert.equal(s["@type"], "SportsEvent");
  assert.equal(s.offers["@type"], "AggregateOffer");
  assert.equal(s.offers.lowPrice, 29);
  assert.equal(s.offers.highPrice, 40);
  assert.equal(s.isAccessibleForFree, undefined, "un precio conocido nunca se marca gratuito");
  assert.equal(agenda.crearSchemaEvento(belen, new Date("2026-12-12T12:00:00Z"))["@type"], "Event");
});

test("las landings permanentes de la agenda no dependen del número de planes y descartan slugs no válidos", () => {
  const rutas = agenda.rutasPermanentesAgenda([{ slug: "gastronomia" }, { slug: "Mal Slug" }], [{ slug: "rascafria" }, { slug: "../x" }]);
  assert.deepEqual(rutas, ["/agenda", "/agenda/fin-de-semana", "/agenda/gratis", "/agenda/categoria/gastronomia", "/rascafria/agenda"]);
  assert.equal(agenda.UMBRAL_INDEXACION_AGENDA, undefined, "sin umbral de indexación que alterne noindex");
});

test("sin planes próximos, la landing muestra los celebrados recientemente (más reciente primero) y la fecha de Madrid", () => {
  const e = (fechaInicio, fechaFin = null) => ({ fechaInicio, fechaFin });
  const celebrados = agenda.planesCelebrados([e("2026-12-01"), e("2026-12-10", "2026-12-12"), e("2026-12-21"), e("2026-11-20")], "2026-12-21", 2);
  assert.deepEqual(celebrados, [e("2026-12-10", "2026-12-12"), e("2026-12-01")]);
  assert.equal(agenda.hoyMadrid(new Date("2026-12-21T23:30:00Z")), "2026-12-22");
});
