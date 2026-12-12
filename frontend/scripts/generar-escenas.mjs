// Genera /public/escenas/*.svg a partir de components/EscenaEvento.tsx (todas las escenas, paletas y variaciones).
// Uso: npm run escenas. Los ficheros generados se versionan: el despliegue no necesita ejecutar este script.
import { readFileSync, writeFileSync, mkdirSync, mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createRequire } from "node:module";
import { pathToFileURL } from "node:url";

const raiz = new URL("..", import.meta.url);
const requerir = createRequire(new URL("package.json", raiz));
const ts = requerir("typescript");
const React = requerir("react");
const { renderToStaticMarkup } = requerir("react-dom/server");

// Compila el componente real a un módulo temporal para no duplicar las escenas.
const fuente = readFileSync(new URL("src/components/EscenaEvento.tsx", raiz), "utf8");
const js = ts.transpileModule(fuente, { compilerOptions: { jsx: ts.JsxEmit.ReactJSX, module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText
  .replace(/from "react(\/jsx-runtime)?"/g, (_, sub) => `from ${JSON.stringify(pathToFileURL(requerir.resolve(`react${sub ?? ""}`)).href)}`);
const dir = mkdtempSync(join(tmpdir(), "escenas-"));
writeFileSync(join(dir, "escena.mjs"), js);
const m = await import(pathToFileURL(join(dir, "escena.mjs")).href);
rmSync(dir, { recursive: true, force: true });

const salida = new URL("public/escenas/", raiz);
mkdirSync(salida, { recursive: true });
let total = 0;
for (const tipo of m.TIPOS_ESCENA) for (let paleta = 0; paleta < m.PALETAS_ESCENA; paleta++) for (let variacion = 0; variacion < m.VARIACIONES_ESCENA; variacion++) {
  writeFileSync(new URL(`${tipo}-${paleta}-${variacion}.svg`, salida), renderToStaticMarkup(React.createElement(m.EscenaSvg, { tipo, paleta, variacion })) + "\n");
  total++;
}
console.log(`${total} escenas generadas en public/escenas/`);
