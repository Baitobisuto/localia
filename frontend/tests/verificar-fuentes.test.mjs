import test from "node:test";
import assert from "node:assert/strict";
import { prohibidaPorRobots } from "../../scripts/verificar-fuentes-carreras.mjs";

test("robots.txt: comodines, $ y regla más larga; otros agentes no aplican", () => {
  const r = "User-agent: Googlebot\nDisallow: /\n\nUser-agent: *\nDisallow: /*/media/oembed\nDisallow: /admin/\nDisallow: /*.pdf$\nAllow: /admin/publico\n";
  assert.equal(prohibidaPorRobots(r, "/calendario"), false, "/*/media/oembed no prohíbe todo");
  assert.equal(prohibidaPorRobots(r, "/es/media/oembed"), true);
  assert.equal(prohibidaPorRobots(r, "/admin/x"), true);
  assert.equal(prohibidaPorRobots(r, "/admin/publico"), false);
  assert.equal(prohibidaPorRobots(r, "/a.pdf"), true);
  assert.equal(prohibidaPorRobots(r, "/a.pdf?x"), false);
  assert.equal(prohibidaPorRobots("User-agent: *\nDisallow: /\n", "/"), true);
  assert.equal(prohibidaPorRobots("User-agent: *\nDisallow:\n", "/"), false);
});
