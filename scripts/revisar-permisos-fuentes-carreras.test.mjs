// Pruebas de la revisión acotada de permisos: clasificación prudente y enlaces legales solo del mismo host.
import { test } from "node:test";
import assert from "node:assert/strict";
import { clasificarCondiciones, enlacesLegales, formatosEstructurados } from "./revisar-permisos-fuentes-carreras.mjs";

test("clasifica las condiciones con expresiones fijas y deja la duda como SIN_CONDICIONES_CLARAS", () => {
  assert.equal(clasificarCondiciones("Queda prohibida la reproducción total o parcial de los contenidos.").codigo, "PROHIBE_REPRODUCCION");
  assert.equal(clasificarCondiciones("Los datos se publican bajo licencia Creative Commons BY 4.0.").codigo, "LICENCIA_ABIERTA");
  assert.equal(clasificarCondiciones("Responsable del tratamiento: la federación.").codigo, "SIN_CONDICIONES_CLARAS");
});

test("solo toma hasta dos enlaces legales del mismo host y no confunde las licencias federativas", () => {
  const html = `<a href="/aviso-legal">Aviso legal</a><a href="https://otro.example/terminos-de-uso">Términos de uso</a>
    <a href="/licencias-de-atletas">Licencias</a><a href="/condiciones-de-uso">Condiciones de uso</a><a href="/copyright">©</a>`;
  assert.deepEqual(enlacesLegales(html, "https://fed.example/"), ["https://fed.example/aviso-legal", "https://fed.example/condiciones-de-uso"]);
});

test("detecta formatos estructurados sin interpretar el contenido", () => {
  assert.deepEqual(formatosEstructurados('<link rel="alternate" type="application/rss+xml" href="/feed">'), ["RSS/Atom"]);
  assert.deepEqual(formatosEstructurados("<p>Calendario</p>"), []);
});
