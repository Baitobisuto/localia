// Regresión del despliegue 20261217-131322: desde b39087f el plan editorial incluye los eventos existentes de cada entrada
// y superó los 128 KiB que Linux admite en un solo argumento (MAX_ARG_STRLEN): «/usr/bin/python3: Argument list too long»,
// que el script notificó como «municipio o categoría desconocidos». Los datos y el plan van ahora por fichero o stdin.
// Ejecutar: node --test scripts/desplegar-produccion.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const script = readFileSync(new URL("./desplegar-produccion.sh", import.meta.url), "utf8");
const datosPsql = script.match(/^datos_psql\(\) \{.*\}$/m)[0];
const validarPlan = script.match(/^validar_plan_editorial\(\) \{\n[\s\S]*?\n\}$/m)[0];
const carpeta = mkdtempSync(join(tmpdir(), "plan-editorial-"));
const LIMITE_ARGUMENTO = 128 * 1024;

// Ejecuta una función del script de despliegue con bash y un fichero como argumento.
const ejecutarFuncion = (definicion, nombre, fichero) =>
  spawnSync("bash", ["-c", `${definicion}\n${nombre} "$1"`, "bash", fichero], { encoding: "utf8", maxBuffer: 1 << 24 });

// Plan como el del despliegue: los eventos vigentes el 2026-12-17 de los tres ficheros, cada uno con los eventos ya
// publicados de su municipio y fechas solapadas (los mismos eventos del fichero, como en producción).
const reconstruirPlan = () => {
  const ficheros = ["deportes/eventos-deportivos-2026-12.json", "eventos-verificados-2026-12-sierra-norte.json", "eventos-verificados-2026-12.json"]
    .map(f => JSON.parse(readFileSync(new URL("../datos/" + f, import.meta.url))));
  const vigentes = ficheros.flatMap(f => f.eventos.map(e => ({ ...e, fechaConsulta: e.fechaConsulta || f.fechaConsulta })))
    .filter(e => (e.fechaFin || e.fechaInicio) >= "2026-12-17");
  const fin = e => e.fechaFin || e.fechaInicio;
  return vigentes.map(e => ({
    datos: e, municipioId: 1, categoriaId: 1, candidatoId: null,
    existentes: vigentes.map((o, i) => ({ o, id: 100 + i }))
      .filter(({ o }) => o.municipio === e.municipio && o.fechaInicio <= fin(e) && fin(o) >= e.fechaInicio)
      .map(({ o, id }) => ({ id, titulo: o.titulo, fechaInicio: o.fechaInicio, horaInicio: o.horaInicio ? o.horaInicio + ":00" : null,
        lugar: o.lugar, fuenteUrl: o.fuenteUrl, urlInformacion: o.urlInformacion || null, estadoPublicacion: "PUBLICADO", revisado: true })),
  }));
};

test("el plan real supera el límite de un argumento: pasado como argumento, python3 ni siquiera arranca", { skip: process.platform !== "linux" }, () => {
  const plan = JSON.stringify(reconstruirPlan());
  assert.ok(Buffer.byteLength(plan) > LIMITE_ARGUMENTO, "plan de " + Buffer.byteLength(plan) + " bytes");
  const r = spawnSync("python3", ["-c", "pass", plan]);
  assert.equal(r.error?.code, "E2BIG");
});

test("validar_plan_editorial acepta el plan real completo leído de fichero", () => {
  const plan = reconstruirPlan();
  const fichero = join(carpeta, "plan.json");
  writeFileSync(fichero, JSON.stringify(plan));
  const r = ejecutarFuncion(validarPlan, "validar_plan_editorial", fichero);
  assert.equal(r.status, 0, r.stdout + r.stderr);
  assert.equal(r.stdout.trim(), `plan editorial: ${plan.length} eventos, todos con municipio y categoría`);
});

test("validar_plan_editorial nombra el municipio o la categoría desconocidos y distingue un plan vacío", () => {
  const plan = reconstruirPlan();
  plan[0].municipioId = null;
  plan[1].categoriaId = null;
  const fichero = join(carpeta, "plan-desconocidos.json");
  writeFileSync(fichero, JSON.stringify(plan));
  const r = ejecutarFuncion(validarPlan, "validar_plan_editorial", fichero);
  assert.equal(r.status, 1);
  assert.match(r.stdout, new RegExp(`municipio «${plan[0].datos.municipio}»`));
  assert.match(r.stdout, new RegExp(`categoría «${plan[1].datos.categoria}»`));

  writeFileSync(fichero, "\n");
  const vacio = ejecutarFuncion(validarPlan, "validar_plan_editorial", fichero);
  assert.equal(vacio.status, 1);
  assert.match(vacio.stdout, /la consulta del plan no devolvió datos/);
});

test("datos_psql lleva a psql por stdin un fichero mayor que el límite, íntegro y sin caracteres que escapar", () => {
  const datos = JSON.stringify({ eventos: reconstruirPlan().map(p => p.datos), relleno: "«'\\\"»".repeat(40000) });
  assert.ok(Buffer.byteLength(datos) > LIMITE_ARGUMENTO);
  const fichero = join(carpeta, "vigentes.json");
  writeFileSync(fichero, datos);
  const r = ejecutarFuncion(datosPsql, "datos_psql", fichero);
  assert.equal(r.status, 0, r.stderr);
  const m = r.stdout.match(/^\\set datos '([A-Za-z0-9+/=]+)'\n$/);
  assert.ok(m, "una sola línea \\set con base64");
  assert.equal(Buffer.from(m[1], "base64").toString("utf8"), datos);
});

test("ningún dato de la revisión editorial vuelve a pasarse como argumento", () => {
  assert.doesNotMatch(script, /-v datos=/);
  assert.doesNotMatch(script, /json\.loads\(sys\.argv\[\d\]\)[^\n]*"\$(FICHERO_)?PLAN"/);
  assert.match(script, /\{ datos_psql "\$FICHERO_VIGENTES"; cat <<'SQL'; \} \| "\$\{PG\[@\]\}" -At > "\$FICHERO_PLAN"/);
});
