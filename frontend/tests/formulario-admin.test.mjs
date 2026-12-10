// Regresión: un formulario del panel sin hidratar nunca debe enviarse por GET (los campos acabarían en la URL).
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

// Compila el componente real (TSX) a un módulo ESM temporal y lo importa.
async function cargarFormulario() {
  const fuente = readFileSync(new URL("../src/components/admin/FormularioAdmin.tsx", import.meta.url), "utf8");
  const js = ts.transpileModule(fuente, { compilerOptions: { jsx: ts.JsxEmit.ReactJSX, module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
  const dir = mkdtempSync(join(tmpdir(), "formulario-admin-"));
  // Resuelve react desde node_modules del frontend aunque el módulo viva en un directorio temporal.
  const conRutas = js.replace(/from "react(\/jsx-runtime)?"/g, (_, sub) => `from ${JSON.stringify(pathToFileURL(requerir.resolve(`react${sub ?? ""}`)).href)}`);
  const fichero = join(dir, "FormularioAdmin.mjs");
  writeFileSync(fichero, conRutas);
  try { return (await import(pathToFileURL(fichero).href)).FormularioAdmin; } finally { rmSync(dir, { recursive: true, force: true }); }
}

// Simula una referencia de acción de servidor como la serializa Next: POST multipart con su identificador; al enlazar
// argumentos (bind) sigue siendo una referencia de servidor.
function accionDeServidor() {
  const accion = async () => ({});
  accion.$$FORM_ACTION = () => ({ name: "$ACTION_ID_prueba", method: "POST", encType: "multipart/form-data", data: null });
  accion.bind = () => accionDeServidor();
  return accion;
}

const FormularioAdmin = await cargarFormulario();
const atributosForm = html => html.match(/<form[^>]*>/)[0];

test("sin hidratar, el formulario envía por POST a la acción de servidor y nunca por GET", () => {
  const html = renderToString(React.createElement(FormularioAdmin, { accion: accionDeServidor(), boton: "Guardar" },
    React.createElement("input", { name: "contrasena", type: "password" })));
  const form = atributosForm(html);
  assert.match(form, /method="POST"/i);
  assert.match(form, /enctype="multipart\/form-data"/i);
  assert.doesNotMatch(form, /method="get"/i);
  assert.match(html, /name="\$ACTION_ID_prueba"/);
});

test("aunque la acción no sea de servidor, el HTML no puede caer en un envío GET", () => {
  const form = atributosForm(renderToString(React.createElement(FormularioAdmin, { accion: async () => ({}), boton: "Guardar" })));
  assert.match(form, /action="javascript:/);
});

test("las acciones con confirmación quedan deshabilitadas hasta hidratar", () => {
  const html = renderToString(React.createElement(FormularioAdmin, { accion: accionDeServidor(), boton: "Eliminar", confirmar: "¿Seguro?" }));
  assert.match(html, /<button[^>]*disabled/);
  const sinConfirmar = renderToString(React.createElement(FormularioAdmin, { accion: accionDeServidor(), boton: "Guardar" }));
  assert.doesNotMatch(sinConfirmar, /<button[^>]*disabled/);
});
