// API simulada SOLO para pruebas locales del frontend de carreras (sin backend ni base de datos). Sirve los datos de
// tests/fixtures/carreras-iberika.json con el mismo contrato que /api/carreras. No es una fuente de datos publicable.
// Uso: node tests/fixtures/api-simulada.mjs [puerto]
import { createServer } from "node:http";
import { readFileSync } from "node:fs";

const datos = JSON.parse(readFileSync(new URL("./carreras-iberika.json", import.meta.url), "utf8"));
const tramos = { "5k": [4500, 5500], "10k": [9500, 10500], "media-maraton": [20900, 21500], maraton: [41900, 42500], ultra: [42501, 400000] };
const km = (a, b) => { const r = g => g * Math.PI / 180; const h = Math.sin(r(b[0] - a[0]) / 2) ** 2 + Math.cos(r(a[0])) * Math.cos(r(b[0])) * Math.sin(r(b[1] - a[1]) / 2) ** 2; return 12742 * Math.asin(Math.sqrt(h)); };
const coord = slug => { const m = datos.municipios.find(x => x.slug === slug); return m?.latitud != null ? [m.latitud, m.longitud] : undefined; };

// Sábado y domingo de esta semana (o el sábado-domingo siguientes de lunes a viernes), como CalendarioEventos.finDeSemana.
function finDeSemana(fecha) {
  const hoy = new Date(); const dia = hoy.getUTCDay(); const sab = new Date(hoy); sab.setUTCDate(hoy.getUTCDate() + ((6 - dia + 7) % 7) - (dia === 0 ? 7 : 0));
  const dom = new Date(sab); dom.setUTCDate(sab.getUTCDate() + 1);
  return fecha >= sab.toISOString().slice(0, 10) && fecha <= dom.toISOString().slice(0, 10);
}

function buscar(q) {
  let lista = datos.carreras.filter(c => (!q.get("provincia") || c.provincia?.slug === q.get("provincia")) && (!q.get("comunidad") || c.comunidad?.slug === q.get("comunidad"))
    && (!q.get("municipio") || c.municipio.slug === q.get("municipio")) && (!q.get("serie") || c.serie?.slug === q.get("serie"))
    && (!q.get("disciplina") || c.disciplina === q.get("disciplina").toUpperCase()) && (!q.get("tematica") || c.tematicas.includes(q.get("tematica")))
    && (!q.get("desde") || (c.fechaFin ?? c.fechaInicio) >= q.get("desde")) && (!q.get("hasta") || c.fechaInicio <= q.get("hasta"))
    && (!q.get("cuando") || finDeSemana(c.fechaInicio))
    && (!q.get("distancia") || c.recorridos.some(r => r.modalidad === "CARRERA" && r.distanciaM != null && r.distanciaM >= tramos[q.get("distancia")][0] && r.distanciaM <= tramos[q.get("distancia")][1])));
  let origen = null, sinUbicacion = 0;
  if (q.get("origen")) {
    const o = coord(q.get("origen")); if (!o) return 404;
    const radio = Number(q.get("radio") ?? 50);
    origen = { nombre: datos.municipios.find(m => m.slug === q.get("origen")).nombre, latitud: o[0], longitud: o[1], radioKm: radio };
    // Como el backend: las carreras sin coordenadas (municipios solo de carreras sin centro cargado) no entran y se cuentan.
    sinUbicacion = lista.filter(c => !coord(c.municipio.slug)).length;
    lista = lista.filter(c => coord(c.municipio.slug)).map(c => ({ ...c, distanciaKm: Math.round(km(o, coord(c.municipio.slug)) * 10) / 10 })).filter(c => c.distanciaKm <= radio);
    if (q.get("orden") === "distancia") lista.sort((a, b) => a.distanciaKm - b.distanciaKm);
  }
  const pagina = Number(q.get("pagina") ?? 0), tamano = Number(q.get("tamano") ?? 24);
  return { elementos: lista.slice(pagina * tamano, pagina * tamano + tamano), pagina, tamano, total: lista.length, totalPaginas: Math.ceil(lista.length / tamano), sinUbicacion, origen };
}

const puerto = Number(process.argv[2] ?? 4010);
createServer((req, res) => {
  const url = new URL(req.url, "http://localhost");
  const responder = (cuerpo, estado = 200) => { res.writeHead(estado, { "Content-Type": "application/json" }); res.end(JSON.stringify(cuerpo)); };
  const p = url.pathname;
  let m;
  if (p === "/api/carreras/indice") return responder(datos.indice);
  if (p === "/api/carreras") { const r = buscar(url.searchParams); return r === 404 ? responder({ codigo: "RECURSO_NO_ENCONTRADO" }, 404) : responder(r); }
  if (p === "/api/carreras/comparar") { const ids = (url.searchParams.get("recorridos") ?? "").split(",").map(Number); return responder(datos.carreras.filter(c => c.recorridos.some(r => ids.includes(r.id)))); }
  if ((m = p.match(/^\/api\/municipios\/([a-z0-9-]+)\/eventos\/([a-z0-9-]+)(\/carrera)?$/))) {
    const lista = m[3] ? datos.carreras : datos.eventos;
    const e = lista.find(x => x.municipio.slug === m[1] && x.slug === m[2]);
    return e ? responder(e) : responder({ codigo: "RECURSO_NO_ENCONTRADO" }, 404);
  }
  // Mismos contratos que EventoController: categorías de los eventos de prueba y próximos por municipio (de la guía).
  if (p === "/api/eventos/categorias") return responder([...new Map(datos.eventos.map(e => [e.categoria.slug, e.categoria])).values()]);
  if (p === "/api/eventos/resumen-municipios") return responder(datos.municipios.map(mu => ({ municipio: mu.slug, proximos: 0 })));
  // Guía y promociones (CatalogoController y AnaliticaController): la API simulada solo tiene datos de carreras, así que
  // responde listas vacías, como un backend sin comercios ni campañas (antes daban 404 y ensuciaban el log de staging).
  if (p === "/api/categorias" || p === "/api/comercios" || p === "/api/promociones") return responder([]);
  if (p === "/api/descubrir") return responder({ comercios: [], criterioComercios: "EDITORIAL", tendencia: [], categorias: [], criterioCategorias: "CATALOGO",
    recientes: [], eventos: [], criterioEventos: "PROXIMOS", finDeSemana: [], promociones: [] });
  if (p === "/api/eventos") return responder({ elementos: [], pagina: 0, tamano: 24, total: 0, totalPaginas: 0 });
  if (p === "/api/municipios") return responder(datos.municipios);
  // Geografía oficial: dos poblaciones reales del INE sin carreras publicadas (solo nombres y provincia, sin datos de carreras).
  if (p === "/api/geografia/municipios") {
    const oficiales = [
      { codigoIne: "28094", nombre: "Navalafuente", provincia: "Madrid", provinciaSlug: "madrid", comunidad: "Comunidad de Madrid", comunidadSlug: "comunidad-de-madrid", slugPublicado: null },
      { codigoIne: "50297", nombre: "Zaragoza", provincia: "Zaragoza", provinciaSlug: "zaragoza", comunidad: "Aragón", comunidadSlug: "aragon", slugPublicado: null },
    ];
    const t = (url.searchParams.get("q") ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();
    return responder(t.length < 2 ? [] : oficiales.filter(o => o.nombre.toLowerCase().includes(t)));
  }
  responder({ codigo: "RECURSO_NO_ENCONTRADO" }, 404);
}).listen(puerto, "127.0.0.1", () => console.log(`API simulada en http://127.0.0.1:${puerto}/api`));
