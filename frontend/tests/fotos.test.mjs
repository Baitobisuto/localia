// Biblioteca local de fotos: cada foto existe en WebP, tiene licencia libre compatible y procedencia documentada, y los
// planes reciben una foto de su tipo de actividad (o ninguna, para usar la ilustración) sin URLs externas.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync, statSync } from "node:fs";
import { createRequire } from "node:module";

const ts = createRequire(import.meta.url)("typescript");
const leer = ruta => readFileSync(new URL(ruta, import.meta.url), "utf8");
const tematicas = JSON.parse(leer("../src/lib/fotos-tematicas.json"));
const pueblos = JSON.parse(leer("../src/lib/fotos-pueblos.json"));

// Carga lib/fotos.ts transpilado con el catálogo real.
async function cargarFotos() {
  const fuente = leer("../src/lib/fotos.ts").replace(/import catalogo from .*\n/, `const catalogo = ${JSON.stringify(tematicas)};\n`);
  const js = ts.transpileModule(fuente, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
  return import("data:text/javascript," + encodeURIComponent(js));
}
const fotos = await cargarFotos();
const LICENCIAS = /^(CC0|Public domain|CC BY(-SA)? (2\.0|2\.5|3\.0|4\.0)( es)?)$/;

test("cada foto tiene sus dos WebP locales, licencia libre y procedencia", () => {
  const ids = new Set();
  for (const f of [...tematicas, ...pueblos]) {
    assert.ok(!ids.has(f.id), `id repetido ${f.id}`); ids.add(f.id);
    assert.match(f.archivo, /^\/fotos\/[a-z-]+\/[a-z0-9-]+-1280\.webp$/);
    for (const ancho of [1280, 640]) {
      const ruta = new URL(`../public${f.archivo.replace("-1280.webp", `-${ancho}.webp`)}`, import.meta.url);
      assert.ok(existsSync(ruta), `falta ${ruta.pathname}`);
      const bin = readFileSync(ruta);
      assert.equal(bin.subarray(8, 12).toString(), "WEBP", `${f.id} no es WebP`);
      assert.ok(statSync(ruta).size < 400_000, `${f.id} pesa demasiado`);
    }
    assert.match(f.licencia, LICENCIAS, `${f.id}: licencia ${f.licencia}`);
    if (/BY/.test(f.licencia)) { assert.ok(f.autor, `${f.id} sin autor`); assert.match(f.licenciaUrl, /^https:\/\/creativecommons\.org\//); }
    assert.match(f.fuente, /^https:\/\/commons\.wikimedia\.org\/wiki\/File:/);
    assert.ok(f.alt.length > 10 && f.fechaConsulta === "2026-12-12");
  }
});

test("la biblioteca cubre todos los tipos de plan pedidos", () => {
  for (const s of ["carreras-populares", "conciertos", "villancicos", "belenes-vivientes", "mercadillos", "mercadillos-navidenos", "teatro", "cine",
    "senderismo", "fiestas", "gastronomia", "actividades-infantiles"]) assert.ok(fotos.fotosDeSubtipo(s).length >= 2, `pocas fotos de ${s}`);
});

test("los planes reciben la foto de su tipo y sin pistas fiables se quedan con la ilustración", () => {
  const plan = (id, titulo, resumen, categoria) => ({ id, slug: `p-${id}`, titulo, resumen, categoria: { slug: categoria } });
  const casos = [
    [plan(13, "Carrera solidaria «I AM»", "Carrera solidaria de 5 km", "deporte"), "carreras-populares"],
    [plan(18, "XVIII Belén Viviente", "Representación en las bodegas y mercado", "tradiciones"), "belenes-vivientes"],
    [plan(9, "Mercabrera Navidad", "Mercado de artesanía con entrega de premios de los concursos de belenes", "mercados-y-ferias"), "mercadillos-navidenos"],
    [plan(11, "Concierto de Navidad con Arte Facto", "Villancicos de ayer y de hoy", "musica"), "villancicos"],
    [plan(16, "Visita teatralizada «Las dos reinas de Castilla»", null, "patrimonio"), "teatro"],
    [plan(8, "Proyección de «La Peluquería no se cierra»", null, "cine"), "cine"],
    [plan(2, "Cuentacuentos: Alicia descubre la Navidad", null, "infantil"), "actividades-infantiles"],
    [plan(19, "Cabalgata de Reyes", null, "tradiciones"), "cabalgata"],
    [plan(1, "Baile de Navidad", null, "fiestas"), "fiestas"],
    [plan(20, "Ruta de senderismo por La Pedriza", null, "naturaleza"), "senderismo"],
    [plan(21, "Jornadas del cocido", null, "gastronomia"), "gastronomia"],
    [plan(3, "Electronic Play Ground", null, "otros"), null],
  ];
  for (const [e, esperado] of casos) {
    assert.equal(fotos.subtipoEvento(e), esperado, e.titulo);
    const f = fotos.fotoTematicaEvento(e);
    if (esperado) assert.equal(f.subtipo, esperado); else assert.equal(f, undefined);
  }
});

test("las fotos se sirven desde el propio sitio, sin enlaces externos", () => {
  for (const f of tematicas) assert.match(fotos.srcSetFoto(f), /^\/fotos\/\S+ 640w, \/fotos\/\S+ 1280w$/);
  const componente = leer("../src/components/TarjetaEvento.tsx");
  assert.match(componente, /Foto ilustrativa/);
});

// Fotos de carreras: catálogo propio 16:9 con procedencia y reglas de elección por disciplina (nunca la carrera concreta).
const carrerasFotos = JSON.parse(leer("../src/lib/fotos-carreras.json"));
async function cargarFotosCarreras() {
  const fuente = leer("../src/lib/fotos-carreras.ts")
    .replace(/import catalogo from .*\n/, `const catalogo = ${JSON.stringify(carrerasFotos)};\n`)
    .replace(/import \{ FOTOS, type FotoTematica \} from .*\n/, `const FOTOS = ${JSON.stringify(tematicas)};\n`)
    .replace(/import type .*\n/g, "");
  const js = ts.transpileModule(fuente, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
  return import("data:text/javascript," + encodeURIComponent(js));
}
const fc = await cargarFotosCarreras();

test("las fotos de carreras son WebP locales 16:9 con licencia libre, autor y origen", async () => {
  const sharp = createRequire(import.meta.url)("sharp");
  for (const f of carrerasFotos) {
    assert.match(f.id, /^carreras-[a-z]+-\d$/);
    assert.match(f.archivo, /^\/fotos\/carreras\/carreras-[a-z]+-\d-1280\.webp$/);
    for (const [ancho, alto] of [[1280, 720], [640, 360]]) {
      const ruta = new URL(`../public${f.archivo.replace("-1280.webp", `-${ancho}.webp`)}`, import.meta.url);
      assert.ok(existsSync(ruta), `falta ${ruta.pathname}`);
      const m = await sharp(readFileSync(ruta)).metadata();
      assert.equal(m.format, "webp"); assert.equal(m.width, ancho); assert.equal(m.height, alto);
      assert.equal(m.exif, undefined, `${f.id} conserva EXIF`);
      assert.ok(statSync(ruta).size < 400_000, `${f.id} pesa demasiado`);
    }
    assert.match(f.licencia, LICENCIAS, `${f.id}: licencia ${f.licencia}`);
    if (/BY/.test(f.licencia)) { assert.ok(f.autor, `${f.id} sin autor`); assert.match(f.licenciaUrl, /^https:\/\/creativecommons\.org\//); }
    assert.match(f.fuente, /^https:\/\/commons\.wikimedia\.org\/wiki\/File:/);
    assert.ok(f.alt.length > 20 && f.fechaConsulta === "2026-12-20");
  }
  for (const ancho of [960, 1600, 2400]) assert.ok(existsSync(new URL(`../public/fotos/carreras/carreras-trail-1-panoramica-${ancho}.webp`, import.meta.url)));
});

test("cada disciplina con fotos tiene al menos tres variantes", () => {
  for (const g of ["trail", "asfalto", "maraton", "nocturna", "obstaculos"]) assert.ok(fc.fotosDeGrupo(g).length >= 3, `pocas fotos de ${g}`);
  assert.ok(fc.fotosDeGrupo("cross").length >= 2);
});

test("cada carrera recibe la foto de su disciplina y pista se queda con la ilustración", () => {
  const c = (eventoId, titulo, disciplina, tematicas = [], km = []) => ({ eventoId, titulo, disciplina, tematicas,
    recorridos: km.map((d, i) => ({ id: i, modalidad: "CARRERA", distanciaM: d * 1000 })) });
  const casos = [
    [c(1, "Iberika Trail Torrelaguna", "TRAIL", [], [12, 25]), "trail"],
    [c(2, "Carrera de montaña", null), "trail"],
    [c(3, "San Silvestre Vallecana Popular", "ASFALTO", ["san-silvestre"], [10]), "asfalto"],
    [c(4, "Media Maratón Ciudad de Getafe", "ASFALTO", [], [21.0975]), "maraton"],
    [c(5, "Zurich Marató Barcelona", null), "maraton"],
    [c(6, "Carrera nocturna", "ASFALTO", ["nocturna"], [5]), "nocturna"],
    [c(7, "Cross Popular de Valdemoro", "CROSS", [], [6]), "cross"],
    [c(8, "Cross universitario", null), "cross"],
    [c(9, "Carrera de obstáculos", "OBSTACULOS"), "obstaculos"],
    [c(10, "Milla en pista", "PISTA", [], [1.609]), undefined],
    [c(11, "Carrera popular", null, [], [5]), "asfalto"],
  ];
  for (const [carrera, grupo] of casos) {
    assert.equal(fc.grupoFotoCarrera(carrera), grupo, carrera.titulo);
    const f = fc.fotoCarrera(carrera);
    if (grupo) assert.ok(fc.fotosDeGrupo(grupo).includes(f), carrera.titulo); else assert.equal(f, undefined);
  }
});

test("las fotos de carreras se etiquetan como ilustrativas y no van al JSON-LD", () => {
  assert.match(leer("../src/components/carreras/FotoCarrera.tsx"), /Foto ilustrativa/);
  assert.match(leer("../src/components/carreras/HeroCarreras.tsx"), /Foto ilustrativa/);
  for (const f of ["../src/lib/carreras.ts", "../src/lib/agenda.ts"]) assert.doesNotMatch(leer(f), /fotos-carreras|fotoCarrera/);
});

test("la imagen propia de una carrera (subida con permiso y crédito) va antes que la ilustrativa y solo si es local", () => {
  const componente = leer("../src/components/carreras/FotoCarrera.tsx");
  const propia = componente.indexOf("imagenEvento(carrera.imagenUrl"), ilustrativa = componente.indexOf("fotoCarrera(carrera)");
  assert.ok(propia > 0 && propia < ilustrativa, "primero la imagen propia validada por imagenEvento (almacén de medios propio)");
  assert.match(componente, /Imagen: \$\{carrera\.imagenCredito\}/, "con su crédito visible");
  // El JSON-LD y og:image siguen sin usar fotos ilustrativas: solo la imagen propia o la tarjeta generada.
  assert.doesNotMatch(leer("../src/lib/carreras.ts"), /fotos-carreras/);
});
