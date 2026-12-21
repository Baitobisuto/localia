import "server-only";
import { cache } from "react";
import { buscarComercios, obtenerCategorias, obtenerMunicipios, obtenerResumenAgenda } from "./api";
import { esComercioIndexable } from "./seo";
import type { ComercioResumen } from "./types";

// Selección editorial acotada: las categorías amplias no se convierten en oficios específicos.
const secciones: Record<string, { slug: string; titulo: string; introduccion: string }> = {
  restauracion: { slug: "restauracion", titulo: "Restauración", introduccion: "Consulta los establecimientos de restauración publicados en el directorio. En cada ficha encontrarás la ubicación y los datos disponibles para contactar antes de tu visita." },
  salud: { slug: "salud", titulo: "Salud", introduccion: "Localiza los negocios de salud del directorio y consulta su dirección y contacto. Confirma directamente con el establecimiento los servicios y horarios que necesites." },
  belleza: { slug: "belleza", titulo: "Belleza y cuidado personal", introduccion: "Encuentra negocios de belleza y cuidado personal. Consulta qué actividad describe cada ficha y utiliza sus datos de contacto para preguntar por servicios y disponibilidad." },
  tiendas: { slug: "tiendas", titulo: "Tiendas", introduccion: "Explora las tiendas publicadas y consulta su actividad y ubicación. Contacta con cada comercio para confirmar productos disponibles antes de desplazarte." },
  "hogar-y-reparaciones": { slug: "hogar-y-reparaciones", titulo: "Hogar y reparaciones", introduccion: "Consulta los negocios clasificados en hogar y reparaciones. Revisa la actividad de cada uno para distinguir venta de materiales y otros servicios, y pregunta directamente por lo que necesitas." },
  motor: { slug: "motor", titulo: "Motor y automóvil", introduccion: "Encuentra negocios del automóvil, desde recambios hasta los talleres que figuren en el listado. Consulta cada ficha y confirma con el negocio si puede atender tu vehículo." },
  formacion: { slug: "formacion", titulo: "Formación", introduccion: "Consulta los centros y negocios de formación publicados. Sus fichas permiten localizar y contactar con cada uno para preguntar por cursos, niveles y horarios." },
  inmobiliaria: { slug: "inmobiliaria", titulo: "Inmobiliarias", introduccion: "Localiza los negocios inmobiliarios del directorio y consulta sus datos de contacto para preguntar directamente por sus servicios." },
  "servicios-profesionales": { slug: "profesionales", titulo: "Profesionales", introduccion: "Este listado reúne los negocios clasificados en Servicios profesionales. Consulta su actividad y contacta con cada uno para confirmar si atiende tu consulta; el directorio no presupone especialidades que no estén descritas." },
  "ocio-y-actividades": { slug: "ocio-y-actividades", titulo: "Ocio y actividades", introduccion: "Descubre los negocios de ocio y actividades publicados. Consulta su ubicación y contacta directamente para confirmar propuestas, fechas y condiciones." },
  alojamiento: { slug: "alojamiento", titulo: "Alojamiento", introduccion: "Consulta los hostales y alojamientos publicados en el directorio. Confirma disponibilidad, tarifas y condiciones directamente con cada establecimiento." },
  mascotas: { slug: "mascotas", titulo: "Mascotas", introduccion: "Encuentra veterinarios, residencias y otros negocios para mascotas. Revisa la actividad descrita en cada ficha y contacta directamente para pedir cita o información." },
};

export type GuiaMunicipal = {
  parrafos: string[];
  foto?: { src: string; alt: string; pie: string; fuente: string; credito: string; licencia: string };
  enlaces: { texto: string; url: string }[];
};

// Municipios con guía editorial revisada. Publicar otro municipio exige añadir aquí textos propios redactados y revisados
// a mano (nunca generados ni copiados) y que tenga negocios indexables; sus fichas existen aunque no tenga guía.
const guias: Record<string, GuiaMunicipal> = {
  "el-molar": {
    parrafos: [
      "Explora los negocios de El Molar, Madrid, publicados en ProxiMolar. Puedes empezar por una categoría o consultar el directorio completo para localizar un negocio por su nombre.",
      "Las fichas reúnen la actividad, ubicación, contacto y fuentes disponibles. Si un dato todavía no está confirmado, lo indicamos; consulta directamente con el negocio antes de tu visita.",
    ],
    foto: { src: "/images/el-molar/plaza-mayor-ayuntamiento-2021-1280.webp", alt: "Plaza Mayor de El Molar con el Ayuntamiento y las terrazas de los soportales",
      pie: "Plaza Mayor de El Molar (2021). Foto: ", fuente: "https://commons.wikimedia.org/wiki/File:El_Molar_10.jpg", credito: "Zarateman, Wikimedia Commons", licencia: "dominio público (CC0)" },
    enlaces: [{ texto: "Agenda municipal de El Molar (Ayuntamiento)", url: "https://elmolar.org/eventos/" }],
  },
};

// Municipio editorial por defecto (portada, navegación global y abierto ahora).
export const MUNICIPIO_PRINCIPAL = "el-molar";

// Indica si el slug tiene guía editorial declarada, sin consultar la API (evita peticiones con slugs arbitrarios).
export function esGuiaEditorial(slug: string): boolean {
  return Object.hasOwn(guias, slug);
}

// La página «Abierto ahora» solo se indexa con al menos 10 negocios con horario publicado (el recuento no exige que el
// horario esté marcado como verificado), para no publicar un listado casi vacío.
export function abiertoAhoraIndexable(comercios: ComercioResumen[]): boolean {
  return comercios.filter(c => c.horarios?.length).length >= 10;
}

// Descarga una sola vez por petición municipios, categorías y negocios indexables de la API pública.
const obtenerDatosBase = cache(async () => {
  const [municipios, categorias, comercios] = await Promise.all([obtenerMunicipios(), obtenerCategorias(), buscarComercios()]);
  return { municipios, categorias, reales: comercios.filter(esComercioIndexable) };
});

// Construye el catálogo editorial de un municipio con guía; sin guía declarada, municipio queda undefined y sin landings.
export const obtenerCatalogoLocal = cache(async (slug: string = MUNICIPIO_PRINCIPAL) => {
  const { municipios, categorias, reales } = await obtenerDatosBase();
  const guia = esGuiaEditorial(slug) ? guias[slug] : undefined;
  const municipio = guia ? municipios.find(m => m.slug === slug) : undefined;
  const locales = municipio ? reales.filter(c => c.municipio.slug === municipio.slug) : [];
  const landings = municipio ? categorias.flatMap(categoria => {
    const seccion = secciones[categoria.slug];
    const negocios = locales.filter(c => c.categoria.slug === categoria.slug);
    if (!seccion || negocios.length < 2) return [];
    return [{ ...seccion, categoria, comercios: negocios, ruta: `/${municipio.slug}/${seccion.slug}` }];
  }) : [];
  return { municipio, guia, comercios: locales, reales, landings };
});

// Guías publicables: declaradas, con municipio activo en la API y al menos un negocio indexable (mismo criterio que las páginas).
export async function obtenerGuiasPublicadas() {
  const catalogos = await Promise.all(Object.keys(guias).map(slug => obtenerCatalogoLocal(slug)));
  return catalogos.filter(c => c.municipio && c.comercios.length > 0);
}

// Indica si /{municipio} existe como guía publicada, para no enlazar desde migas o fichas a páginas 404.
export async function tieneGuiaMunicipal(slug: string): Promise<boolean> {
  if (!esGuiaEditorial(slug)) return false;
  const catalogo = await obtenerCatalogoLocal(slug);
  return Boolean(catalogo.municipio && catalogo.comercios.length);
}

// Pueblos visibles con su número de planes próximos y si tienen guía, primero los que tienen planes. Lo usan la página
// /pueblos y el sitemap para aplicar un único criterio de indexación. Si falla la lista de municipios, el error se
// propaga (página de error 5xx): nunca se sirve un índice vacío con 200.
export const obtenerPueblos = cache(async () => {
  const [municipios, resumen, guias] = await Promise.all([obtenerMunicipios(), obtenerResumenAgenda().catch(() => []),
    obtenerGuiasPublicadas().catch(() => [])]);
  const conGuia = new Set(guias.map(g => g.municipio?.slug));
  return municipios.map(m => ({ ...m, proximos: resumen.find(r => r.municipio === m.slug)?.proximos ?? 0, guia: conGuia.has(m.slug) }))
    .sort((a, b) => b.proximos - a.proximos || a.nombre.localeCompare(b.nombre, "es"));
});

// /pueblos es el índice permanente de las agendas municipales: indexable siempre que haya pueblos visibles, con o sin
// planes próximos (mismo criterio estable que las agendas que enlaza).
export function pueblosIndexable(pueblos: unknown[]): boolean {
  return pueblos.length > 0;
}
