// Portadas de negocios: cada foto ilustrativa es un WebP local con licencia libre y procedencia, todos los negocios del
// directorio reciben una portada existente (foto de su tipo o ilustración propia) y nunca se presentan como el local real.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync, statSync } from "node:fs";
import { createRequire } from "node:module";

const requerir = createRequire(import.meta.url);
const ts = requerir("typescript");
const leer = ruta => readFileSync(new URL(ruta, import.meta.url), "utf8");
const catalogo = JSON.parse(leer("../src/lib/fotos-comercios.json"));
const tematicas = JSON.parse(leer("../src/lib/fotos-tematicas.json"));
const LICENCIAS = /^(CC0|Public domain|CC BY(-SA)? (2\.0|2\.5|3\.0|4\.0)( es)?)$/;

// Carga lib/imagenes-comercios.ts transpilado con los catálogos reales y la ilustración de categoría de lib/enlaces.ts.
async function cargar() {
  const enlaces = ts.transpileModule(leer("../src/lib/enlaces.ts").replace(/import type .*\n/g, ""),
    { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
  const fuente = leer("../src/lib/imagenes-comercios.ts")
    .replace(/import catalogo from .*\n/, `const catalogo = ${JSON.stringify(catalogo)};\n`)
    .replace(/import \{ FOTOS \} from .*\n/, `const FOTOS = ${JSON.stringify(tematicas)};\n`)
    .replace(/import \{ ilustracionCategoria \} from .*\n/,
      `const { ilustracionCategoria } = await import(${JSON.stringify("data:text/javascript," + encodeURIComponent(enlaces))});\n`)
    .replace(/import type .*\n/g, "");
  const js = ts.transpileModule(fuente, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
  return import("data:text/javascript," + encodeURIComponent(js));
}
const m = await cargar();
const publico = ruta => new URL(`../public${ruta}`, import.meta.url);

test("cada foto de negocio es un WebP local ligero, sin EXIF, con licencia libre, autor y origen", async () => {
  const sharp = requerir("sharp");
  const ids = new Set();
  for (const f of catalogo) {
    assert.ok(!ids.has(f.id), `id repetido ${f.id}`); ids.add(f.id);
    for (const ruta of [f.archivo, f.miniatura]) {
      assert.match(ruta, /^\/fotos\/comercios\/[a-z0-9-]+-(1280|960|500)\.webp$/);
      assert.ok(existsSync(publico(ruta)), `falta ${ruta}`);
      const meta = await sharp(readFileSync(publico(ruta))).metadata();
      assert.equal(meta.format, "webp", `${ruta} no es WebP`);
      assert.equal(meta.exif, undefined, `${ruta} conserva EXIF`);
      assert.ok(statSync(publico(ruta)).size < 500_000, `${ruta} pesa demasiado`);
    }
    assert.match(f.licencia, LICENCIAS, `${f.id}: licencia ${f.licencia}`);
    if (/BY/.test(f.licencia)) { assert.ok(f.autor, `${f.id} sin autor`); assert.match(f.licenciaUrl, /^https:\/\/creativecommons\.org\//); }
    assert.match(f.fuente, /^https:\/\/commons\.wikimedia\.org\/wiki\/File:/);
    assert.ok(f.alt.length > 15 && f.fechaConsulta === "2026-12-21");
  }
});

test("todos los negocios del directorio tienen una portada existente y la mayoría una foto de su tipo", () => {
  const comercios = ["comercios-el-molar-2026-12.json", "comercios-el-molar-belleza-2026-12.json"]
    .flatMap(f => JSON.parse(leer(`../../datos/${f}`)).comercios);
  let conFoto = 0;
  comercios.forEach((c, i) => {
    const p = m.portadaIlustrativa({ id: i + 1, nombre: c.nombre, subcategoria: c.subcategoria, categoria: { slug: c.categoria } });
    assert.ok(existsSync(publico(p.src)), `${c.slug}: falta ${p.src}`);
    if (p.clase === "foto") { conFoto++; assert.match(p.alt, /^Foto ilustrativa .*no muestra este establecimiento$/); }
  });
  assert.ok(conFoto / comercios.length >= 0.75, `solo ${conFoto} de ${comercios.length} con foto`);
});

test("el tipo de negocio sale de la subcategoría, después del nombre y por último de la categoría", () => {
  const c = (subcategoria, nombre, categoria) => ({ subcategoria, nombre, categoria: { slug: categoria } });
  const casos = [
    [c("Peluquería y estética", "Salón Ana", "belleza"), "peluqueria"],
    [c(null, "Barbería Centro", "belleza"), "barberia"],
    [c("Peluquería de caballeros", "Javier", "belleza"), "barberia"],
    [c("Manicura y pedicura", "Monails Esthetic", "belleza"), "estetica"],
    [c("Restaurante en cueva", "Casa X", "restauracion"), "bodega"],
    [c("Restaurante y bar", "Casa Y", "restauracion"), "restaurante"],
    [c("Cervecería", "La Z", "restauracion"), "cafeteria-bar"],
    [c("Clínica veterinaria", "V", "mascotas"), "mascotas"],
    [c("Clínica dental", "D", "salud"), "clinica"],
    [c("Concesionario y taller oficial", "T", "motor"), "taller"],
    [c("Taxi", "Taxi El Molar", "servicios-profesionales"), "transporte"],
    [c("Granja escuela", "G", "ocio-y-actividades"), "ocio"],
    [c(null, "Comercio sin pistas", "tiendas"), "tienda"],
  ];
  for (const [comercio, tipo] of casos) assert.equal(m.tipoNegocio(comercio), tipo, comercio.subcategoria ?? comercio.nombre);
});

test("negocios del mismo tipo reparten las fotos disponibles de forma estable", () => {
  const r = id => m.portadaIlustrativa({ id, nombre: "R", subcategoria: "Restaurante", categoria: { slug: "restauracion" } }).src;
  assert.equal(r(1), r(1));
  assert.notEqual(r(1), r(2));
});

test("peluquerías, barberías y estética tienen varias fotos para no repetir portada", () => {
  for (const tipo of ["peluqueria", "barberia", "estetica"]) assert.ok(m.fotosDeTipo(tipo).length >= 3, tipo);
});

test("en una lista, las tarjetas no repiten foto mientras queden variantes de su tipo y el reparto es estable", () => {
  const pelu = (id, nombre) => ({ id, nombre, subcategoria: "Peluquería", categoria: { slug: "belleza" } });
  // Aerenisa, Roxy y Rocío: antes recibían las tres la misma foto (una sola variante por tipo).
  const lista = [pelu(1, "Aerenisa Salón de Belleza"), pelu(9, "Peluquería Roxy"), pelu(10, "Peluquería Rocío")];
  const fotos = [...m.portadasDeLista(lista).values()].map(p => p.src);
  assert.equal(new Set(fotos).size, 3, fotos.join(", "));
  assert.deepEqual([...m.portadasDeLista(lista).values()].map(p => p.src), fotos);
  // Con más negocios que variantes, dos tarjetas consecutivas nunca comparten foto.
  const larga = Array.from({ length: 11 }, (_, i) => pelu(i * 7 + 3, `P${i}`));
  const srcs = larga.map(c => m.portadasDeLista(larga).get(c.id).src);
  srcs.slice(1).forEach((s, i) => assert.notEqual(s, srcs[i], `posiciones ${i} y ${i + 1}`));
});

test("las portadas ilustrativas se etiquetan y no llegan al JSON-LD ni a og:image", () => {
  assert.match(leer("../src/components/TarjetaComercio.tsx"), /Foto ilustrativa/);
  const ficha = leer("../src/components/FichaComercio.tsx");
  assert.match(ficha, /Foto ilustrativa del tipo de negocio, no de/);
  const real = ficha.indexOf("{imagenPrincipal"), ilustrativa = ficha.indexOf('portada.clase === "foto"');
  assert.ok(real > 0 && real < ilustrativa, "la foto real autorizada va primero");
  for (const f of ["../src/lib/seo.ts"]) assert.doesNotMatch(leer(f), /imagenes-comercios|portadaIlustrativa/);
  assert.match(leer("../src/app/creditos-fotos/page.tsx"), /FOTOS_COMERCIOS/);
});
