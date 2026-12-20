import catalogo from "./fotos-carreras.json";
import { FOTOS, type FotoTematica } from "./fotos";
import type { Carrera } from "./types";

// Fotos ILUSTRATIVAS de carreras por disciplina (Wikimedia Commons, licencia libre, recortadas a 16:9 y alojadas en
// /public/fotos/carreras). Nunca muestran la carrera concreta y siempre se etiquetan como «Foto ilustrativa», con autor,
// licencia y origen en /creditos-fotos y en la ficha. No van al JSON-LD ni a og:image. Jerarquía de imagen de una
// carrera: imagen propia con permiso (cartel o foto oficial subida desde el panel) → foto ilustrativa de su disciplina →
// ilustración propia (pista, sin fotos adecuadas). Ver docs/FOTOS_TEMATICAS.md.

export type GrupoFotoCarrera = "trail" | "asfalto" | "maraton" | "nocturna" | "cross" | "obstaculos";
export type FotoCarrera = FotoTematica & { grupo: GrupoFotoCarrera; ancho: number; alto: number };

// Las fotos de carreras se recortan a 16:9; las dos de carreras populares de la biblioteca general (3:2) completan asfalto.
const PROPIAS: FotoCarrera[] = catalogo.map(f => ({ ...f, grupo: f.subtipo.replace("carreras-", "") as GrupoFotoCarrera, ancho: 1280, alto: 720 }));
const GENERALES: FotoCarrera[] = FOTOS.filter(f => f.id === "carreras-populares-1" || f.id === "carreras-populares-2")
  .map(f => ({ ...f, grupo: "asfalto", ancho: 1280, alto: 853 }));
export const FOTOS_CARRERAS: FotoCarrera[] = [...PROPIAS, ...GENERALES];
// Solo las fotos propias de carreras (las generales ya figuran en su grupo de /creditos-fotos).
export const FOTOS_CARRERAS_PROPIAS: FotoCarrera[] = PROPIAS;

// Cross reutiliza una foto de trail en pradera para tener al menos tres variantes.
const EXTRA: Partial<Record<GrupoFotoCarrera, string[]>> = { cross: ["carreras-trail-3"] };

// Fotos de un grupo, en orden estable (las propias y después las prestadas de otro grupo).
export function fotosDeGrupo(grupo: GrupoFotoCarrera): FotoCarrera[] {
  return [...FOTOS_CARRERAS.filter(f => f.grupo === grupo), ...(EXTRA[grupo] ?? []).flatMap(id => FOTOS_CARRERAS.filter(f => f.id === id))];
}

const sinTildes = (t: string) => t.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();

// Grupo de foto de una carrera según lo publicado: nocturna (temática) → disciplina → maratón o media (distancia o título)
// → asfalto. Sin disciplina, el título decide (trail, cross, obstáculos). Pista no tiene fotos: undefined (ilustración).
export function grupoFotoCarrera(c: Pick<Carrera, "titulo" | "disciplina" | "tematicas" | "recorridos">): GrupoFotoCarrera | undefined {
  if (c.tematicas.includes("nocturna")) return "nocturna";
  const titulo = sinTildes(c.titulo);
  const d = c.disciplina ?? (/\btrail\b|montana|skyrace|\bultra\b/.test(titulo) ? "TRAIL" : /\bcross\b|campo a traves/.test(titulo) ? "CROSS"
    : /obstaculo|spartan|\bocr\b/.test(titulo) ? "OBSTACULOS" : null);
  if (d === "TRAIL" || d === "MIXTA") return "trail";
  if (d === "CROSS") return "cross";
  if (d === "OBSTACULOS") return "obstaculos";
  if (d === "PISTA") return undefined;
  const larga = c.recorridos.some(r => r.modalidad === "CARRERA" && r.distanciaM != null && r.distanciaM >= 21000);
  return larga || /marat(o|on)\b/.test(titulo) ? "maraton" : "asfalto";
}

// Foto ilustrativa de una carrera: una del grupo de su disciplina, repartida por id para que las tarjetas vecinas varíen.
export function fotoCarrera(c: Pick<Carrera, "eventoId" | "titulo" | "disciplina" | "tematicas" | "recorridos">): FotoCarrera | undefined {
  const grupo = grupoFotoCarrera(c);
  const fotos = grupo ? fotosDeGrupo(grupo) : [];
  return fotos.length ? fotos[c.eventoId % fotos.length] : undefined;
}

// Cabecera panorámica (21:9) de las portadas de carreras: corredor de montaña con lagos al fondo, también ilustrativa.
export const PANORAMICA = {
  foto: PROPIAS.find(f => f.id === "carreras-trail-1")!,
  src: "/fotos/carreras/carreras-trail-1-panoramica-1600.webp",
  srcSet: "/fotos/carreras/carreras-trail-1-panoramica-960.webp 960w, /fotos/carreras/carreras-trail-1-panoramica-1600.webp 1600w, /fotos/carreras/carreras-trail-1-panoramica-2400.webp 2400w",
};

// Grupo de foto para la cabecera de una landing de disciplina (slug), maratón/media o temática nocturna; undefined usa
// la panorámica.
export function grupoLanding(filtros: { disciplina?: string; distancia?: string; tematica?: string }): GrupoFotoCarrera | undefined {
  if (filtros.tematica === "nocturna") return "nocturna";
  if (filtros.distancia === "maraton" || filtros.distancia === "media-maraton") return "maraton";
  return ({ trail: "trail", cross: "cross", obstaculos: "obstaculos", asfalto: "asfalto" } as Record<string, GrupoFotoCarrera>)[filtros.disciplina ?? ""];
}
