import Link from "next/link";
import { notFound } from "next/navigation";
import type { Metadata } from "next";
import type { IndiceCarreras, ResultadoCarreras } from "@/lib/types";
import { DISCIPLINAS, DISTANCIAS, FIN_DE_SEMANA, TEMATICAS_LANDING, anosListado, consultaLanding, opcionesLugar, type Landing } from "@/lib/carreras";
import { RADIO_CERCA_KM, datosLanding } from "@/lib/landings-carreras";
import { TarjetaCarrera } from "./TarjetaCarrera";
import { textoFechaEvento } from "@/lib/agenda";
import { buscarCarreras } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";
import { MigasPan } from "../MigasPan";
import { BuscadorCarreras } from "./BuscadorCarreras";
import { ListadoCarreras } from "./ListadoCarreras";
import { HeroCarreras } from "./HeroCarreras";
import { grupoLanding } from "@/lib/fotos-carreras";

// Título de una landing con su ámbito y los años reales del listado (los periodos ya llevan su fecha).
function titulo(l: Landing, anosListado: string): string {
  const anos = l.faceta?.tipo === "periodo" ? "" : anosListado;
  if (l.tipo === "municipio") return `Carreras en y cerca de ${l.ambito}${anos ? ` ${anos}` : ""}`;
  const que = l.faceta?.titulo ?? "Carreras populares y trail";
  const donde = l.tipo === "nacional" || (l.tipo === "faceta" && l.ambito === "España") ? "en España" : l.tipo === "circuito" ? "" : `en ${l.ambito}`;
  return l.tipo === "circuito" ? `${l.ambito}${anos ? ` ${anos}` : ""}: calendario y recorridos` : `${que} ${donde}${anos ? ` ${anos}` : ""}`;
}

// Metadatos de una landing: canonical propio (también en páginas siguientes), indexable solo con contenido suficiente y
// descripción con datos del listado (número de carreras y la próxima), sin texto de relleno.
export async function metadataLanding(l: Landing, pagina: number): Promise<Metadata> {
  const { r, cercanas, indexable } = await datosLanding(l, pagina);
  const anos = anosListado(r.elementos);
  const primera = r.elementos[0];
  const descripcion = l.tipo === "municipio" && r.total > 0
    ? `${r.total} ${r.total === 1 ? "carrera" : "carreras"} en ${l.ambito}${cercanas.length ? ` y ${cercanas.length} a ${RADIO_CERCA_KM} km o menos` : ""}, con fecha, recorridos, precio e inscripción oficial.${primera && pagina === 1 ? ` La próxima: ${primera.titulo}, ${textoFechaEvento({ ...primera, horaFin: null }, true)}.` : ""}`
    : r.total === 0 ? `Aún no hay carreras verificadas ${l.tipo === "nacional" ? "" : `en ${l.ambito} `}en ProxiMolar. Busca en otras zonas o alrededor de tu pueblo.`
    : `${r.total} ${r.total === 1 ? "próxima carrera" : "próximas carreras"}${l.tipo === "nacional" || l.tipo === "circuito" ? "" : ` en ${l.ambito}`} con fecha, recorridos, desnivel, precio e inscripción oficial.${primera && pagina === 1 ? ` La próxima: ${primera.titulo}, ${textoFechaEvento({ ...primera, horaFin: null }, true)}.` : ""}`;
  const ruta = pagina > 1 ? `${l.ruta}?pagina=${pagina}` : l.ruta;
  return crearMetadata(`${titulo(l, anos)}${pagina > 1 ? ` (página ${pagina})` : ""}`, descripcion.slice(0, 170), ruta, indexable);
}

// Enlaces a ámbitos y facetas con carreras (enlazado interno semántico: España → comunidad → provincia → municipio).
function enlacesRelacionados(l: Landing, indice: IndiceCarreras, todas: ResultadoCarreras): { titulo: string; enlaces: { ruta: string; texto: string; n: number }[] }[] {
  const bloques: { titulo: string; enlaces: { ruta: string; texto: string; n: number }[] }[] = [];
  if (l.tipo === "nacional") {
    bloques.push({ titulo: "Por comunidad y provincia", enlaces: indice.comunidades.flatMap(c => c.provincias.length === 1
      ? [{ ruta: `/carreras/${c.provincias[0].slug}`, texto: c.nombre, n: c.proximas }]
      : [{ ruta: `/carreras/${c.slug}`, texto: c.nombre, n: c.proximas }, ...c.provincias.map(p => ({ ruta: `/carreras/${p.slug}`, texto: p.nombre, n: p.proximas }))])
      .filter(e => e.n > 0) });
    bloques.push({ titulo: "Por tipo y distancia", enlaces: [...DISCIPLINAS.map(d => ({ ruta: `/carreras/${d.slug}`, texto: d.titulo, n: indice.disciplinas[d.valor] ?? 0 })),
      ...DISTANCIAS.map(d => ({ ruta: `/carreras/${d.slug}`, texto: d.titulo, n: indice.distancias[d.slug] ?? 0 }))].filter(e => e.n > 0) });
    bloques.push({ titulo: "Por temática y fecha", enlaces: [
      ...TEMATICAS_LANDING.map(t => ({ ruta: `/carreras/${t.slug}`, texto: t.titulo, n: indice.tematicas?.[t.valor] ?? 0 })),
      { ruta: `/carreras/${FIN_DE_SEMANA}`, texto: "Este fin de semana", n: 0 },
      ...Object.entries(indice.meses ?? {}).map(([k, n]) => ({ ruta: `/carreras/${k.slice(0, 4)}/${mesSlug(k)}`, texto: `${mesSlug(k).charAt(0).toUpperCase()}${mesSlug(k).slice(1)} de ${k.slice(0, 4)}`, n })),
    ].filter(e => e.n > 0 || e.ruta.endsWith(FIN_DE_SEMANA)) });
    bloques.push({ titulo: "Circuitos", enlaces: indice.series.map(s => ({ ruta: `/carreras/circuito/${s.slug}`, texto: s.nombre, n: s.proximas })).filter(e => e.n > 0) });
  }
  const base = l.filtros.provincia ?? l.filtros.comunidad;
  if (l.tipo === "comunidad") {
    const c = indice.comunidades.find(x => x.slug === l.filtros.comunidad);
    bloques.push({ titulo: "Por provincia", enlaces: (c?.provincias ?? []).map(p => ({ ruta: `/carreras/${p.slug}`, texto: p.nombre, n: p.proximas })).filter(e => e.n > 0) });
  }
  if (l.tipo === "provincia") {
    const p = indice.comunidades.flatMap(c => c.provincias).find(x => x.slug === l.filtros.provincia);
    bloques.push({ titulo: "Por municipio", enlaces: (p?.municipios ?? []).map(m => ({ ruta: `/carreras/${p!.slug}/${m.slug}`, texto: m.nombre, n: m.proximas })).filter(e => e.n > 0) });
  }
  if ((l.tipo === "provincia" || l.tipo === "comunidad") && base) {
    const cuenta = (pred: (c: ResultadoCarreras["elementos"][number]) => boolean) => todas.elementos.filter(pred).length;
    bloques.push({ titulo: "Por tipo y distancia", enlaces: [
      ...DISCIPLINAS.map(d => ({ ruta: `/carreras/${base}/${d.slug}`, texto: d.titulo, n: cuenta(c => c.disciplina === d.valor) })),
      ...DISTANCIAS.map(d => ({ ruta: `/carreras/${base}/${d.slug}`, texto: d.titulo, n: cuenta(c => c.recorridos.some(r => r.modalidad === "CARRERA" && r.distanciaM != null && enTramo(d.slug, r.distanciaM))) })),
      ...TEMATICAS_LANDING.map(t => ({ ruta: `/carreras/${base}/${t.slug}`, texto: t.titulo, n: cuenta(c => c.tematicas.includes(t.valor)) })),
      { ruta: `/carreras/${base}/${FIN_DE_SEMANA}`, texto: "Este fin de semana", n: 0 },
    ].filter(e => e.n > 0 || e.ruta.endsWith(FIN_DE_SEMANA)) });
  }
  if (l.tipo === "municipio" || (l.tipo === "faceta" && base)) {
    const padre = l.migas.at(-2);
    if (padre && padre.ruta !== "/carreras") bloques.push({ titulo: "Más cerca", enlaces: [{ ruta: padre.ruta, texto: `Todas las carreras de ${padre.nombre}`, n: 0 }] });
  }
  return bloques.filter(b => b.enlaces.length > 0);
}

function mesSlug(clave: string): string {
  return ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"][Number(clave.slice(5, 7)) - 1];
}

// Mismos tramos que la API (CarreraService.TRAMOS) para contar enlaces por distancia.
function enTramo(slug: string, metros: number): boolean {
  const t: Record<string, [number, number]> = { "5k": [4500, 5500], "10k": [9500, 10500], "media-maraton": [20900, 21500], maraton: [41900, 42500], ultra: [42501, 400000] };
  return metros >= t[slug][0] && metros <= t[slug][1];
}

// Landing curada: cabecera fotográfica con migas, H1 con el ámbito y recuento real; buscador, listado paginado, enlaces relacionados y estado vacío útil.
export async function PaginaLanding({ landing: l, indice, pagina }: { landing: Landing; indice: IndiceCarreras; pagina: number }) {
  const [{ r, cercanas }, todas] = await Promise.all([datosLanding(l, pagina), buscarCarreras(consultaLanding(l, 1, 100))]);
  // Una página posterior a la última no existe: 404 en lugar de una página vacía indexable (soft 404).
  if (pagina > 1 && pagina > r.totalPaginas) notFound();
  const anos = anosListado(r.elementos);
  const valores = { pagina: 1, ...(l.filtros.provincia && !l.filtros.municipio ? { lugar: `p:${l.filtros.provincia}` } : {}),
    ...(l.filtros.comunidad ? { lugar: `c:${l.filtros.comunidad}` } : {}), ...(l.filtros.municipio ? { lugar: `m:${l.filtros.municipio}` } : {}),
    ...(l.filtros.disciplina ? { disciplina: l.filtros.disciplina } : {}), ...(l.filtros.distancia ? { distancia: l.filtros.distancia } : {}),
    ...(l.filtros.tematica ? { tematica: l.filtros.tematica } : {}), ...(l.filtros.cuando ? { cuando: l.filtros.cuando } : {}),
    ...(l.filtros.desde ? { desde: l.filtros.desde } : {}), ...(l.filtros.hasta ? { hasta: l.filtros.hasta } : {}) };
  const relacionados = enlacesRelacionados(l, indice, todas);
  return <>
    <HeroCarreras grupo={grupoLanding(l.filtros)}>
      {l.tipo !== "nacional" && <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, ...l.migas]}/>}
      <p className="cr-eyebrow">{l.tipo === "nacional" ? "Calendario de carreras verificadas" : l.ambito}</p>
      <h1>{titulo(l, anos)}</h1>
      <p className="lead">{r.total === 0 ? "Todavía no hay carreras verificadas en esta zona." : <><strong>{r.total} {r.total === 1 ? "próxima carrera verificada" : "próximas carreras verificadas"}</strong> en la web oficial de su organización, con sus recorridos, desnivel, precio e inscripción.</>}
        {" "}Fechas y datos pueden cambiar: confirma siempre en el enlace oficial.</p>
    </HeroCarreras>
    <div className="container cr-buscador-zona"><BuscadorCarreras opciones={opcionesLugar(indice)} valores={valores} compacto/></div>
    <div className="container cr-contenido">
      {r.total === 0 ? <section className="cr-vacio">
        <h2>Sin carreras verificadas por ahora</h2>
        <p>Añadimos provincias por fases y solo publicamos carreras comprobadas en una fuente oficial. Mientras tanto puedes buscar en toda España o alrededor de un pueblo.</p>
        <p><Link className="button" href="/carreras">Ver todas las carreras</Link></p>
      </section> : <ListadoCarreras carreras={r.elementos} pagina={pagina} totalPaginas={r.totalPaginas} enlacePagina={n => n > 1 ? `${l.ruta}?pagina=${n}` : l.ruta}/>}
      {relacionados.map(b => <nav key={b.titulo} className="cr-relacionados" aria-label={b.titulo}><h2>{b.titulo}</h2>
        <ul>{b.enlaces.map(e => <li key={e.ruta}><Link href={e.ruta}>{e.texto}</Link>{e.n > 0 && <span> · {e.n}</span>}</li>)}</ul></nav>)}
      {l.tipo === "municipio" && cercanas.length > 0 && pagina === 1 && <section className="cr-cerca" aria-labelledby="t-cerca">
        <h2 id="t-cerca">Cerca de {l.ambito}</h2>
        <p className="cr-ayuda">Carreras de otros municipios a {RADIO_CERCA_KM} km o menos en línea recta desde el centro de {l.ambito} (no es distancia por carretera).</p>
        <div className="cr-lista">{cercanas.slice(0, 12).map(c => <TarjetaCarrera key={c.eventoId} carrera={c}/>)}</div>
      </section>}
      {l.tipo === "municipio" && l.filtros.municipio && <p><Link rel="nofollow" className="text-link" href={`/carreras/buscar?lugar=m%3A${l.filtros.municipio}&radio=50`}>Buscar a 50 km o más de {l.ambito}</Link></p>}
    </div>
  </>;
}
