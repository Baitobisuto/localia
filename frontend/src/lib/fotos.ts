import catalogo from "./fotos-tematicas.json";
import type { EventoResumen } from "./types";

// Biblioteca local de fotografías temáticas reales con licencia libre (Wikimedia Commons). Son fotos ILUSTRATIVAS: no
// muestran el evento concreto y siempre se identifican como tales, con autor, licencia y fuente (ver
// docs/FOTOS_TEMATICAS.md). Jerarquía de imagen de un plan: imagen propia con derechos (cartel oficial autorizado) →
// foto temática de su subtipo → ilustración propia como último recurso.

export type FotoTematica = { id: string; subtipo: string; archivo: string; alt: string; autor: string | null; licencia: string;
  licenciaUrl: string | null; fuente: string; tituloOriginal: string; fechaConsulta: string };

export const FOTOS: FotoTematica[] = catalogo;

export type Subtipo = "belenes-vivientes" | "cabalgata" | "villancicos" | "mercadillos-navidenos" | "mercadillos" | "carreras-populares"
  | "senderismo" | "cine" | "teatro" | "actividades-infantiles" | "conciertos" | "gimnasia" | "exposiciones" | "lectura" | "gastronomia" | "fiestas";

// Reglas por palabras del título y el resumen (sin tildes), de la más específica a la más general.
const REGLAS: [Subtipo, RegExp][] = [
  ["belenes-vivientes", /belen(es)? viviente/],
  ["mercadillos-navidenos", /mercad\w*.*navid|navid\w*.*mercad/],
  ["mercadillos", /mercad|rastro|feria de artesan|artesanos y productores/],
  ["belenes-vivientes", /\bbelen(es)?\b/],
  ["cabalgata", /cabalgata|reyes magos/],
  ["villancicos", /villancico|\bcoro\b|\bcoral\b|zambomba/],
  ["carreras-populares", /\bcarrera|san silvestre|\bcross\b|maraton|\btrail\b/],
  ["senderismo", /senderis|ruta a pie|caminata|excursion|marcha (por|a la|al)\b/],
  ["cine", /\bcine\b|proyeccion|pelicula|documental|cortometraje/],
  ["teatro", /teatr|\bdanza\b|monologo/],
  ["actividades-infantiles", /infantil|ninos|ninas|cuentacuentos|titeres|marionetas|en familia|taller/],
  ["gimnasia", /gimnasia|patinaje/],
  ["conciertos", /concierto|recital|orquesta|\bbanda\b|musica en directo/],
  ["exposiciones", /exposicion|muestra de (arte|pintura|fotografia)|escultur/],
  ["lectura", /lectura|\blibros?\b|biblioteca|poesia|literari/],
  ["gastronomia", /gastronom|degustacion|paella|cocido|migas|chocolatada|churros|\btapas?\b/],
  ["fiestas", /fiestas?\b|verbena|\bbaile\b|romeria|patronal|carnaval|fuegos artificiales/],
];

// Subtipo por categoría cuando el texto no da pistas (categorías demasiado amplias, como deporte o talleres, no tienen).
const POR_CATEGORIA: Record<string, Subtipo> = {
  musica: "conciertos", fiestas: "fiestas", "teatro-y-danza": "teatro", cine: "cine", exposiciones: "exposiciones", infantil: "actividades-infantiles",
  naturaleza: "senderismo", gastronomia: "gastronomia", "mercados-y-ferias": "mercadillos", "literatura-y-charlas": "lectura",
};

// Foto elegida a mano para planes concretos cuando la automática no es la más representativa (slug → id de foto).
const FOTO_POR_EVENTO: Record<string, string> = {
  "el-molar-celebrara-los-dias-19-y-20-de-diciembre-su-xviii-belen-viviente-en-las-bodegas-de-el-charcon-2026": "belenes-vivientes-1",
  "taller-de-navidad-y-adornos-navidenos-2026": "actividades-infantiles-1",
};

const sinTildes = (texto: string) => texto.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();

// Subtipo temático de un plan según su texto y, si no basta, su categoría; null si no hay ninguno fiable.
export function subtipoEvento(e: Pick<EventoResumen, "titulo" | "resumen" | "categoria">): Subtipo | null {
  const texto = sinTildes(`${e.titulo} ${e.resumen ?? ""}`);
  return REGLAS.find(([, regla]) => regla.test(texto))?.[0] ?? POR_CATEGORIA[e.categoria.slug] ?? null;
}

// Fotos de un subtipo (para portadas de categoría y cabeceras).
export function fotosDeSubtipo(subtipo: Subtipo): FotoTematica[] {
  return FOTOS.filter(f => f.subtipo === subtipo);
}

// Foto temática más representativa de un plan: la fijada a mano o una de su subtipo, repartidas por id para variar.
export function fotoTematicaEvento(e: Pick<EventoResumen, "id" | "slug" | "titulo" | "resumen" | "categoria">): FotoTematica | undefined {
  const fijada = FOTO_POR_EVENTO[e.slug];
  if (fijada) return FOTOS.find(f => f.id === fijada);
  const subtipo = subtipoEvento(e);
  if (!subtipo) return undefined;
  const fotos = fotosDeSubtipo(subtipo);
  return fotos.length ? fotos[e.id % fotos.length] : undefined;
}

// Variante reducida (640 px) generada junto a cada foto de 1280 px.
export function srcSetFoto(f: Pick<FotoTematica, "archivo">): string {
  return `${f.archivo.replace(/-1280\.webp$/, "-640.webp")} 640w, ${f.archivo} 1280w`;
}

// Atribución breve: autor, licencia y origen (obligatoria en CC BY y CC BY-SA).
export function creditoFoto(f: FotoTematica): string {
  return `${f.autor ?? "Autor desconocido"} · ${f.licencia} · Wikimedia Commons`;
}

// Foto representativa de una categoría de la agenda (miniaturas «Planes por tipo» y cabeceras), con equivalencias más
// amplias que las de los planes porque aquí solo ilustra el tipo de actividad.
const CATEGORIA_PORTADA: Record<string, string> = {
  ...POR_CATEGORIA, deporte: "carreras-populares", talleres: "actividades-infantiles", tradiciones: "fiestas", juventud: "conciertos",
};
const FOTO_CATEGORIA: Record<string, number> = { tradiciones: 1, deporte: 0 };

// Foto de portada de una categoría o undefined si no hay ninguna adecuada (se usa entonces la ilustración).
export function fotoCategoria(slug: string): FotoTematica | undefined {
  const subtipo = CATEGORIA_PORTADA[slug];
  const fotos = subtipo ? FOTOS.filter(f => f.subtipo === subtipo) : [];
  return fotos[FOTO_CATEGORIA[slug] ?? 0] ?? fotos[0];
}
