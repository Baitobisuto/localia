// Regresión de la identidad de eventos en la revisión editorial (despliegue 20261217-122625): siete actividades distintas
// de un mismo programa municipal se asociaron al evento existente del mismo municipio, día y enlace.
// Ejecutar: node --test scripts/editorial-eventos.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";
import { readFileSync } from "node:fs";

const { asignarEventos, identidad } = createRequire(import.meta.url)("./editorial-eventos.js");
const fichero = JSON.parse(readFileSync(new URL("../datos/eventos-verificados-2026-12-sierra-norte.json", import.meta.url)));
const datos = titulo => {
  const e = fichero.eventos.find(x => x.titulo === titulo);
  assert.ok(e, "falta en el fichero: " + titulo);
  return e;
};
// Evento existente tal como lo devuelve el SQL del plan (horas TIME con segundos).
const existente = (id, e, extra = {}) => ({ id, titulo: e.titulo, fechaInicio: e.fechaInicio, horaInicio: e.horaInicio ? e.horaInicio + ":00" : null,
  lugar: e.lugar, fuenteUrl: e.fuenteUrl, urlInformacion: null, estadoPublicacion: "PUBLICADO", revisado: true, ...extra });

// Pares [evento que se quedó con la entrada, entrada desviada, id real de la entrada desviada] del despliegue.
const conflictos = [
  [69, "Espectáculo infantil de circo navideño en Horcajuelo", "Encendido de luces navideñas en Horcajuelo de la Sierra", 70],
  [69, "Espectáculo infantil de circo navideño en Horcajuelo", "Concierto «Villancicos y Aguinaldos de la Sierra Norte» y ronda", 71],
  [73, "Mercadillo navideño en Cinco Villas", "Taller de pintura cerámica en Cinco Villas", 74],
  [76, "Espectáculo itinerante «Estrellas de Navidad» en Redueña", "Espectáculo de magia con peonzas en la plaza de Redueña", 77],
  [85, "Entrega de cartas a Papá Noel con castañada", "Presentación del documental «La peluquería no se cierra»", 86],
  [93, "Aguinaldos y villancicos serranos con La Garrota y Entresierras", "Cuentacuentos con Indeleble Producciones", 94],
  [104, "Preuvas con cotillón en la Plaza de Madarcos", "Esto es Magia, espectáculo en la Sala Polivalente", 105],
];

test("municipio, día y enlace del programa compartidos no identifican un evento (los siete conflictos)", () => {
  for (const [idPrevio, tituloPrevio, tituloNuevo] of conflictos) {
    const previo = existente(idPrevio, datos(tituloPrevio));
    const nuevo = datos(tituloNuevo);
    assert.equal(previo.fuenteUrl, nuevo.fuenteUrl, "el caso real comparte enlace");
    assert.equal(identidad(nuevo, previo), 0, tituloNuevo + " no es el evento " + idPrevio);
    // Sin su propio evento todavía, la entrada desviada se crea (no se asocia al otro).
    const plan = [{ datos: datos(tituloPrevio), existentes: [previo] }, { datos: nuevo, existentes: [previo] }];
    assert.deepEqual(asignarEventos(plan).map(a => a.eventoId), [idPrevio, null]);
  }
});

test("con los eventos reales ya creados, cada entrada recibe el suyo y ninguna se repite", () => {
  const plan = [];
  for (const [idPrevio, tituloPrevio, tituloNuevo, idReal] of conflictos) {
    const delDia = [existente(idPrevio, datos(tituloPrevio)), existente(idReal, datos(tituloNuevo))];
    if (!plan.some(p => p.datos.titulo === tituloPrevio)) plan.push({ datos: datos(tituloPrevio), existentes: delDia });
    plan.push({ datos: datos(tituloNuevo), existentes: delDia });
  }
  // Horcajuelo: los tres del 19 de diciembre comparten día y enlace.
  const horcajuelo = conflictos.filter(c => c[0] === 69).flatMap(c => [existente(69, datos(c[1])), existente(c[3], datos(c[2]))]);
  for (const p of plan) if (p.datos.municipio === "horcajuelo-de-la-sierra") p.existentes = horcajuelo;
  const ids = asignarEventos(plan).map(a => a.eventoId);
  assert.deepEqual(ids, [69, 70, 71, 73, 74, 76, 77, 85, 86, 93, 94, 104, 105]);
});

test("un duplicado real de otra fuente se reconoce por título o clave aunque cambie el enlace", () => {
  const nuevo = datos("Llegada del Elfo Mágico de los Reyes Magos a Redueña");
  const ingesta = { id: 300, titulo: "🎄✨ ¡El Elfo Mágico vuelve a Redueña!", fechaInicio: nuevo.fechaInicio, horaInicio: null,
    fuenteUrl: "https://www.reduena.com/?p=20400", estadoPublicacion: "BORRADOR", revisado: false };
  assert.equal(identidad(nuevo, ingesta), 2);
  assert.deepEqual(asignarEventos([{ datos: nuevo, existentes: [ingesta] }]), [{ eventoId: 300, eventoRevisado: false }]);
  const mismoTitulo = { ...ingesta, id: 301, titulo: nuevo.titulo.toUpperCase(), horaInicio: "12:00:00" };
  assert.equal(identidad(nuevo, mismoTitulo), 3);
});

test("mismo enlace, día y hora de inicio identifican el evento; otra hora no", () => {
  const nuevo = datos("Taller de pintura cerámica en Cinco Villas");
  const ingesta = { id: 310, titulo: "Mercadillo, pintura cerámica y música este fin de semana", fechaInicio: nuevo.fechaInicio,
    horaInicio: "17:00:00", fuenteUrl: nuevo.fuenteUrl, estadoPublicacion: "BORRADOR" };
  assert.equal(identidad(nuevo, { ...ingesta, titulo: "Actividad del programa" }), 1);
  assert.equal(identidad(nuevo, { ...ingesta, titulo: "Actividad del programa", horaInicio: "10:00:00" }), 0);
  assert.equal(identidad(nuevo, { ...ingesta, titulo: "Actividad del programa", horaInicio: null }), 0);
});

test("un evento que se repite en otra fecha va a su propia edición", () => {
  const belenes = fichero.eventos.filter(e => e.titulo === "XXVI Belén Viviente de El Berrueco");
  assert.equal(belenes.length, 2);
  // El SQL solo pasa los eventos con fechas solapadas: cada fecha ve su propio evento.
  const plan = belenes.map((e, i) => ({ datos: e, existentes: [existente([67, 92][i], e)] }));
  assert.deepEqual(asignarEventos(plan).map(a => a.eventoId), [67, 92]);
  // Dos sesiones el mismo día con distinta hora son eventos distintos.
  const tarde = { ...belenes[0], horaInicio: "20:00" };
  assert.equal(identidad(tarde, existente(67, belenes[0], { horaInicio: "18:00:00" })), 0);
});

test("la asignación es idempotente: repetir la revisión da el mismo resultado", () => {
  const plan = conflictos.map(([, , titulo, id]) => ({ datos: datos(titulo), existentes: [existente(id, datos(titulo))] }));
  const primera = asignarEventos(plan);
  assert.deepEqual(asignarEventos(plan), primera);
  assert.deepEqual(primera.map(a => a.eventoId), conflictos.map(c => c[3]));
  assert.ok(primera.every(a => a.eventoRevisado), "los revisados por una persona se omiten, no se sobrescriben");
});

test("los nueve Iberika ya publicados (131 a 139) se reconocen y no se duplican al repetir la revisión", () => {
  const todos = JSON.parse(readFileSync(new URL("../datos/deportes/eventos-deportivos-2026-12.json", import.meta.url))).eventos;
  const deportes = todos.filter(e => (e.claves || []).includes("iberika"));
  assert.equal(deportes.length, 9);
  // Las pruebas añadidas después (p. ej. Reino de Patones) no se confunden con ninguna edición de Iberika.
  const otras = todos.filter(e => !(e.claves || []).includes("iberika"));
  for (const o of otras) {
    const mismos = deportes.filter(d => d.municipio === o.municipio).map((d, i) => existente(200 + i, d));
    assert.ok(asignarEventos([{ datos: o, existentes: mismos }]).every(a => a.eventoId == null), o.titulo);
  }
  // Como en producción: creados y publicados por la revisión editorial (administrador temporal), luego revisado = true.
  const plan = deportes.map((e, i) => ({ datos: e, existentes: [existente(131 + i, e)] }));
  assert.deepEqual(asignarEventos(plan), deportes.map((_, i) => ({ eventoId: 131 + i, eventoRevisado: true })));
});

test("ninguna entrada del fichero de deportes se confunde con otra del mismo municipio y fechas solapadas", () => {
  const todos = JSON.parse(readFileSync(new URL("../datos/deportes/eventos-deportivos-2026-12.json", import.meta.url))).eventos;
  const fin = e => e.fechaFin || e.fechaInicio;
  let pares = 0;
  for (const a of todos) for (const b of todos) {
    if (a === b || a.municipio !== b.municipio || a.fechaInicio > fin(b) || fin(a) < b.fechaInicio) continue;
    pares++;
    assert.equal(identidad(a, { ...b, horaInicio: b.horaInicio ? b.horaInicio + ":00" : null }), 0, `${a.titulo} / ${b.titulo}`);
  }
  assert.ok(pares >= 2, "incluye al menos el par Vallecana / Vicalvareña del 31 de diciembre en Madrid");
});
