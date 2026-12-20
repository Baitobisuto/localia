// Activación de GA4 por entorno: producción en Vercel o Docker sí; previews, desarrollo, panel o ID inválido, nunca.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createRequire } from "node:module";
import { pathToFileURL } from "node:url";

const ts = createRequire(import.meta.url)("typescript");

// Compila lib/google-analytics.ts a un módulo ESM temporal.
async function cargar() {
  const dir = mkdtempSync(join(tmpdir(), "ga-"));
  const fuente = readFileSync(new URL("../src/lib/google-analytics.ts", import.meta.url), "utf8");
  const salida = ts.transpileModule(fuente, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } }).outputText;
  writeFileSync(join(dir, "google-analytics.mjs"), salida);
  try { return await import(pathToFileURL(join(dir, "google-analytics.mjs")).href); } finally { rmSync(dir, { recursive: true, force: true }); }
}

const { idGoogleAnalytics } = await cargar();
const ID = "G-LW58894E52";

test("se activa en producción de Vercel y en Docker sin VERCEL_ENV", () => {
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: ID, NODE_ENV: "production", VERCEL_ENV: "production" }), ID);
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: ID, NODE_ENV: "production" }), ID);
});

test("nunca en previews, desarrollo, panel o sin ID válido", () => {
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: ID, NODE_ENV: "production", VERCEL_ENV: "preview" }), undefined);
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: ID, NODE_ENV: "production", VERCEL_ENV: "development" }), undefined);
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: ID, NODE_ENV: "development" }), undefined);
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: ID, NODE_ENV: "production", ADMIN_HABILITADO: "true" }), undefined);
  assert.equal(idGoogleAnalytics({ NODE_ENV: "production", VERCEL_ENV: "production" }), undefined);
  assert.equal(idGoogleAnalytics({ NEXT_PUBLIC_GA_MEASUREMENT_ID: "UA-123", NODE_ENV: "production" }), undefined);
});
