import catalogo from "./fotos-comercios.json";
import { FOTOS } from "./fotos";
import { ilustracionCategoria } from "./enlaces";
import type { ComercioResumen } from "./types";

// Portadas ILUSTRATIVAS de los negocios sin foto real autorizada. Jerarquía: foto real del panel (esFotoReal) → foto con
// licencia libre de su tipo de negocio (Wikimedia Commons, ver docs/MEJORAS_SEO_DIRECTORIO_IMAGENES.md) → ilustración
// vectorial propia del tipo → ilustración de la categoría. Nunca muestran el local, su fachada, su personal ni su logotipo
// y siempre se etiquetan como ilustrativas; tampoco se usan en el JSON-LD ni en og:image.

export type FotoComercio = { id: string; tipo: string; archivo: string; miniatura: string; alt: string; autor: string | null;
  licencia: string; licenciaUrl: string | null; fuente: string; tituloOriginal: string; fechaConsulta: string };

export const FOTOS_COMERCIOS: FotoComercio[] = catalogo;

export type TipoNegocio = "barberia" | "peluqueria" | "estetica" | "pizzeria" | "bodega" | "restaurante" | "cafeteria-bar" | "panaderia"
  | "supermercado" | "carniceria" | "fruteria" | "farmacia" | "clinica" | "residencia" | "mascotas" | "ferreteria" | "materiales" | "taller"
  | "gasolinera" | "formacion" | "ropa" | "floristeria" | "alojamiento" | "gimnasio" | "oficina" | "transporte" | "ocio" | "tienda";

// Reglas sobre subcategoría y nombre (sin tildes, en minúsculas), de la más específica a la más general.
const REGLAS: [TipoNegocio, RegExp][] = [
  ["barberia", /barber|peluqueria de caballeros/],
  ["peluqueria", /peluquer|salon de belleza/],
  ["estetica", /estetica|\bunas\b|manicura|masaj|depilacion/],
  ["pizzeria", /pizz/],
  ["bodega", /bodega|cueva|sidreria|\bvinos?\b/],
  ["restaurante", /restaurante|meson|asador|braseria|taberna/],
  ["cafeteria-bar", /cafeter|\bbar\b|cerveceria|churrer/],
  ["panaderia", /panader|pasteler|obrador|confiter/],
  ["supermercado", /supermercado|\bmarket\b|alimentacion|ultramarinos/],
  ["carniceria", /carnicer|charcuter/],
  ["fruteria", /fruter|verduler/],
  ["farmacia", /farmacia|parafarmacia/],
  ["clinica", /dental|clinica(?! veterinaria)|fisioterap|psicotecn|reconocimiento de conductores|optica/],
  ["residencia", /residencia de mayores|centro de dia/],
  ["mascotas", /veterinar|canin|mascota|adiestramiento/],
  ["ferreteria", /ferreter|cerrajer|electricist|fontaner/],
  ["materiales", /materiales|pintura|\bpvc\b|ventanas|cerramientos|maquinaria|piscina|carpinter/],
  ["taller", /taller|recambio|lunas|bateria|concesionario|neumatico/],
  ["gasolinera", /gasolinera|estacion de servicio/],
  ["formacion", /autoescuela|escuela infantil|academia|apoyo escolar|guarderia/],
  ["ropa", /\bropa\b|moda|boutique|zapater/],
  ["floristeria", /florist|jardiner|vivero/],
  ["alojamiento", /hostal|hotel|casa rural|apartamento|albergue/],
  ["gimnasio", /gimnasio|fitness|crossfit|pilates/],
  ["transporte", /\btaxi\b|transporte|mudanza/],
  ["oficina", /inmobiliaria|seguros|agencia|gestoria|asesoria|abogad|marketing/],
  ["ocio", /hipic|granja|quad|buggy|vuelo|ultraligero|aventura/],
  ["tienda", /herbolar|estanco|regalos|bazar|libreria|papeleria/],
];

// Tipo por categoría cuando ni la subcategoría ni el nombre dan pistas.
const POR_CATEGORIA: Record<string, TipoNegocio> = {
  restauracion: "restaurante", belleza: "peluqueria", motor: "taller", salud: "clinica", "hogar-y-reparaciones": "ferreteria",
  formacion: "formacion", inmobiliaria: "oficina", "servicios-profesionales": "oficina", "ocio-y-actividades": "ocio",
  alojamiento: "alojamiento", mascotas: "mascotas", tiendas: "tienda",
};

// Fotos de la biblioteca temática de la agenda que también ilustran un tipo de negocio (sin duplicar ficheros ni créditos).
const REUTILIZADAS: Partial<Record<TipoNegocio, string[]>> = { fruteria: ["mercadillos-3"], restaurante: ["gastronomia-2"] };

// Ilustraciones vectoriales propias por tipo (public/images/negocios/<tipo>.svg); los tipos sin una propia usan la más
// cercana o, con null, la de su categoría.
const SVG_TIPO: Partial<Record<TipoNegocio, string | null>> = { residencia: "clinica", transporte: null };

const sinTildes = (texto: string) => texto.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();

type DatosTipo = Pick<ComercioResumen, "nombre" | "subcategoria" | "categoria">;

// Tipo de negocio a partir de su subcategoría, después su nombre y por último su categoría; null si no hay ninguno fiable.
export function tipoNegocio(c: DatosTipo): TipoNegocio | null {
  for (const texto of [c.subcategoria ?? "", c.nombre]) {
    const normalizado = sinTildes(texto);
    const tipo = REGLAS.find(([, regla]) => regla.test(normalizado))?.[0];
    if (tipo) return tipo;
  }
  return POR_CATEGORIA[c.categoria.slug] ?? null;
}

// Fotos con licencia de un tipo: primero las propias del catálogo de negocios y después las reutilizadas de la agenda.
export function fotosDeTipo(tipo: TipoNegocio): FotoComercio[] {
  const propias = FOTOS_COMERCIOS.filter(f => f.tipo === tipo);
  const reutilizadas = (REUTILIZADAS[tipo] ?? []).flatMap(id => FOTOS.filter(f => f.id === id)).map(f => ({
    ...f, tipo, miniatura: f.archivo.replace(/-1280\.webp$/, "-640.webp") }));
  return [...propias, ...reutilizadas];
}

export type PortadaIlustrativa =
  | { clase: "foto"; src: string; miniatura: string; alt: string; foto: FotoComercio }
  | { clase: "ilustracion"; src: string; miniatura: string; alt: string };

type DatosPortada = DatosTipo & Pick<ComercioResumen, "id">;

// Portada ilustrativa estable de un negocio sin foto real: foto con licencia de su tipo (repartida por id para variar entre
// negocios del mismo tipo), si no la ilustración propia del tipo y, en último caso, la de su categoría. Con «usadas», salta
// a la siguiente variante del tipo que aún no se haya mostrado en la misma lista (si queda alguna).
export function portadaIlustrativa(c: DatosPortada, usadas?: ReadonlySet<string>): PortadaIlustrativa {
  const tipo = tipoNegocio(c);
  const fotos = tipo ? fotosDeTipo(tipo) : [];
  if (fotos.length) {
    const inicio = Math.abs(c.id) % fotos.length;
    const orden = fotos.map((_, i) => fotos[(inicio + i) % fotos.length]);
    const foto = orden.find(f => !usadas?.has(f.id)) ?? orden[0];
    return { clase: "foto", src: foto.archivo, miniatura: foto.miniatura, foto,
      alt: `Foto ilustrativa (${foto.alt.charAt(0).toLowerCase()}${foto.alt.slice(1)}); no muestra este establecimiento` };
  }
  const nombreSvg = tipo ? (SVG_TIPO[tipo] === undefined ? tipo : SVG_TIPO[tipo]) : null;
  const svg = nombreSvg ? `/images/negocios/${nombreSvg}.svg` : ilustracionCategoria(c.categoria.slug);
  return { clase: "ilustracion", src: svg, miniatura: svg, alt: "" };
}

// Portadas de una lista en su orden de aparición: cada negocio evita las fotos ya usadas por los anteriores mientras su tipo
// tenga variantes libres, de modo que tarjetas contiguas no repiten imagen. Agotadas las de un tipo, vuelve a empezar sin
// repetir la última mostrada. Es determinista: mismo orden de la lista, mismas portadas en cada recarga.
export function portadasDeLista(comercios: DatosPortada[]): Map<number, PortadaIlustrativa> {
  const usadas = new Set<string>();
  const ultimaPorTipo = new Map<string, string>();
  const portadas = new Map<number, PortadaIlustrativa>();
  for (const c of comercios) {
    const tipo = tipoNegocio(c);
    const fotos = tipo ? fotosDeTipo(tipo) : [];
    if (tipo && fotos.length > 1 && fotos.every(f => usadas.has(f.id))) {
      for (const f of fotos) if (f.id !== ultimaPorTipo.get(tipo)) usadas.delete(f.id);
    }
    const portada = portadaIlustrativa(c, usadas);
    if (portada.clase === "foto" && tipo) { usadas.add(portada.foto.id); ultimaPorTipo.set(tipo, portada.foto.id); }
    portadas.set(c.id, portada);
  }
  return portadas;
}

// Atribución breve exigida por CC BY y CC BY-SA: autor, licencia y origen.
export function creditoFotoComercio(f: FotoComercio): string {
  return `${f.autor ?? "Autor desconocido"} · ${f.licencia} · Wikimedia Commons`;
}
