// Descubrimiento de comercios: normalización, detección de duplicados sin fusionar negocios que comparten dirección,
// conflictos a revisión, actualización incremental y generador de migraciones con guardas por nombre y teléfono.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { buscarDuplicado, normalizarDireccion, normalizarNombre, normalizarTelefono } from "./normalizacion-comercios.mjs";
import { candidatoDesdeOsm, clasificar, construirConsulta, fusionarConAnteriores } from "./descubrir-comercios.mjs";

test("normaliza nombres, teléfonos y direcciones", () => {
  assert.equal(normalizarNombre("Salón D'Patty"), normalizarNombre("Peluquería D'PATTY"));
  assert.equal(normalizarNombre("Peluquería Nuria"), normalizarNombre("Nuria Peluquería y Estética"));
  assert.notEqual(normalizarNombre("Peluquería Roxy"), normalizarNombre("Peluquería Rocío"));
  assert.equal(normalizarTelefono("+34 637 84 03 23"), "637840323");
  assert.equal(normalizarTelefono("12345"), null);
  assert.equal(normalizarDireccion("Avd. de España, 49"), normalizarDireccion("Avenida de España 49"));
});

test("detecta duplicados por nombre o teléfono, pero no por compartir dirección", () => {
  const existentes = [{ slug: "salon-d-patty", nombre: "Salón D'Patty", telefono: "675734733", direccion: "C/ Real, 13", municipio: "el-molar" },
    { slug: "atika", nombre: "Atika Inversiones", telefono: "918411277", direccion: "C/ Real, 13", municipio: "el-molar" }];
  assert.equal(buscarDuplicado({ nombre: "Peluquería D'PATTY", municipio: "el-molar" }, existentes).slug, "salon-d-patty");
  assert.equal(buscarDuplicado({ nombre: "Otro nombre", telefono: "675 73 47 33", municipio: "el-molar" }, existentes).slug, "salon-d-patty");
  assert.equal(buscarDuplicado({ nombre: "Óptica Nueva", direccion: "C/ Real, 13", municipio: "el-molar" }, existentes), null);
  assert.equal(buscarDuplicado({ nombre: "Salón D'Patty", municipio: "pedrezuela" }, existentes), null);
});

test("clasifica candidatos de OSM en nuevos, conflictos o ya publicados", () => {
  const existentes = [{ slug: "peluqueria-del-norte", nombre: "Peluquería del Norte", telefono: "631175317", direccion: "C/ Paraíso Bajo, 3", municipio: "el-molar" }];
  const osm = (id, tags) => candidatoDesdeOsm({ type: "node", id, lat: 40.7, lon: -3.5, tags }, "el-molar", "belleza");
  const [igual, conflicto, nuevo] = clasificar([
    osm(1, { name: "Peluquería del Norte", shop: "hairdresser", "addr:street": "Calle Paraíso Bajo", "addr:housenumber": "3" }),
    osm(2, { name: "Peluqueria del Norte", phone: "+34 600 000 000" }),
    osm(3, { name: "Zebra Barber", shop: "hairdresser", "addr:street": "Calle de Ramón Gabriel" }),
  ], existentes);
  assert.equal(igual.estado, "YA_PUBLICADO");
  assert.equal(conflicto.estado, "CONFLICTO");
  assert.match(conflicto.diferencias[0], /teléfono/);
  assert.equal(nuevo.estado, "NUEVO");
  assert.equal(nuevo.fuente, "https://www.openstreetmap.org/node/3");
  assert.equal(nuevo.telefono, null, "no se inventan datos ausentes");
});

test("la consulta se limita al municipio y la cola conserva la primera detección", () => {
  assert.match(construirConsulta("El Molar", ["shop=hairdresser"]), /"name"="El Molar".*\["shop"="hairdresser"\]\["name"\]/);
  const [c] = fusionarConAnteriores([{ fuente: "https://www.openstreetmap.org/node/3" }],
    [{ candidatos: [{ fuente: "https://www.openstreetmap.org/node/3", primeraDeteccion: "2026-12-14" }] }], "2026-12-21");
  assert.deepEqual([c.primeraDeteccion, c.ultimaDeteccion], ["2026-12-14", "2026-12-21"]);
});

test("la migración generada no duplica negocios por slug, nombre normalizado ni teléfono", () => {
  const sql = readFileSync(new URL("../backend/src/main/resources/db/migration/V32__peluquerias_y_estetica_el_molar_2026_12.sql", import.meta.url), "utf8");
  assert.equal((sql.match(/INSERT INTO comercio /g) ?? []).length, 8);
  assert.match(sql, /x\.slug = 'zebra-barber' OR regexp_replace\(translate\(lower\(x\.nombre\).*= 'zebrabarber' OR .*= '637840323'/);
  assert.doesNotMatch(sql, /DELETE|UPDATE comercio/);
});
