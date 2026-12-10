// Operaciones masivas del panel: casillas externas unidas por id, envío por POST y lectura segura de los ids marcados.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createRequire } from "node:module";
import { pathToFileURL } from "node:url";

const requerir = createRequire(import.meta.url);
const ts = requerir("typescript");
const React = requerir("react");
const { renderToString } = requerir("react-dom/server");

// Compila un módulo TS/TSX del frontend a ESM temporal y lo importa (react resuelto desde node_modules del frontend).
async function cargar(ruta) {
  const js = ts.transpileModule(readFileSync(new URL(ruta, import.meta.url), "utf8"),
    { compilerOptions: { jsx: ts.JsxEmit.ReactJSX, module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText
    .replace(/from "react(\/jsx-runtime)?"/g, (_, sub) => `from ${JSON.stringify(pathToFileURL(requerir.resolve(`react${sub ?? ""}`)).href)}`);
  const dir = mkdtempSync(join(tmpdir(), "seleccion-masiva-"));
  const fichero = join(dir, "modulo.mjs");
  writeFileSync(fichero, js);
  try { return await import(pathToFileURL(fichero).href); } finally { rmSync(dir, { recursive: true, force: true }); }
}

// Simula una referencia de acción de servidor como la serializa Next (useActionState la enlaza con bind).
function accionDeServidor() {
  const accion = async () => ({});
  accion.$$FORM_ACTION = () => ({ name: "$ACTION_ID_masiva", method: "POST", encType: "multipart/form-data", data: null });
  accion.bind = () => accionDeServidor();
  return accion;
}

const { FormularioAdmin } = await cargar("../src/components/admin/FormularioAdmin.tsx");
const { enteros } = await cargar("../src/lib/formulario-admin.ts");

test("el formulario masivo lleva id (para las casillas con atributo form), envía por POST y exige hidratar para confirmar", () => {
  const html = renderToString(React.createElement(FormularioAdmin, { id: "fuentes-masivo", accion: accionDeServidor(), boton: "Aplicar",
    confirmar: "¿Aplicar «{accion}» a {seleccionados} fuentes?" }));
  const form = html.match(/<form[^>]*>/)[0];
  assert.match(form, /id="fuentes-masivo"/);
  assert.match(form, /method="POST"/i);
  assert.doesNotMatch(form, /method="get"/i);
  assert.match(html, /<button[^>]*disabled/);
});

test("enteros solo devuelve ids numéricos válidos y sin repetir", () => {
  const f = new FormData();
  for (const v of ["3", "7", "3", "abc", "", "-1", "1e3", "12345678901234"]) f.append("ids", v);
  assert.deepEqual(enteros(f, "ids"), [3, 7]);
  assert.deepEqual(enteros(new FormData(), "ids"), []);
});
