import type { Metadata } from "next";
import type { ComercioDetalle, ComercioResumen } from "./types";
import { rutaComercio, urlPublica, urlImagen, numeroContacto, urlComoLlegar, esFotoReal } from "./enlaces";

// Exige un origen HTTP válido para evitar canonical distintos según la ruta.
function obtenerSitio(): URL {
  const url = new URL(process.env.NEXT_PUBLIC_SITE_URL ?? "https://proximolar.es");
  if (!["https:", "http:"].includes(url.protocol) || url.username || url.password || url.pathname !== "/" || url.search || url.hash) {
    throw new Error("NEXT_PUBLIC_SITE_URL debe ser un origen HTTP(S), sin ruta, credenciales, query ni fragmento");
  }
  return url;
}

export const sitio = obtenerSitio();
// Política de indexación por entorno: previews y desarrollo nunca; la instancia con el panel privado tampoco.
export const indexable = process.env.ADMIN_HABILITADO !== "true" && (process.env.VERCEL_ENV
  ? process.env.VERCEL_ENV === "production" && process.env.INDEXABLE !== "false"
  : process.env.NODE_ENV === "production" && process.env.INDEXABLE === "true");

// Comparte el mínimo de contenido entre fichas, landings y sitemap sin exigir una marca de verificación.
export function esComercioIndexable(c: Pick<ComercioResumen, "demo" | "nombre" | "descripcion" | "direccion" | "telefono" | "whatsapp">): boolean {
  return !c.demo && Boolean(c.nombre.trim() && c.descripcion?.trim()
    && (c.direccion?.trim() || numeroContacto(c.telefono) || numeroContacto(c.whatsapp)));
}

// Unifica canonical y tarjetas sociales de cada página pública. La imagen indicada (foto real autorizada, imagen propia
// del evento o su tarjeta generada) sustituye a la tarjeta genérica; nunca se usan ilustraciones como imagen del lugar.
export function crearMetadata(titulo: string, descripcion: string, ruta: string, permitirIndice = true, imagen?: string): Metadata {
  const url = new URL(ruta, sitio).href;
  const imagenSocial = imagen ?? "/tarjeta.png";
  // Las tarjetas generadas (/tarjeta.png) miden 1200×630; de una imagen propia no se presuponen dimensiones.
  const imagenes = [imagenSocial.endsWith("/tarjeta.png") ? { url: imagenSocial, width: 1200, height: 630 } : { url: imagenSocial }];
  return {
    title: titulo, description: descripcion, alternates: { canonical: url },
    robots: { index: indexable && permitirIndice, follow: true },
    openGraph: { title: titulo, description: descripcion, url, siteName: "ProxiMolar", locale: "es_ES", type: "website", images: imagenes },
    twitter: { card: "summary_large_image", title: titulo, description: descripcion, images: imagenes },
  };
}

// Describe establecimientos documentados con dirección; solo incluye fotos reales con licencia y coordenadas verificadas.
export function crearSchemaComercio(c: ComercioDetalle): object | null {
  if (!esComercioIndexable(c) || !c.direccion?.trim() || !c.fuentes.some(f => urlPublica(f.url))) return null;
  const dias = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
  const horarios = c.horarios.filter(h => !h.cerrado && h.horaApertura && h.horaCierre);
  return {
    "@context": "https://schema.org", "@type": "LocalBusiness",
    "@id": new URL(rutaComercio(c), sitio).href,
    name: c.nombre, description: c.descripcion ?? undefined,
    url: new URL(rutaComercio(c), sitio).href,
    telephone: c.telefono ?? undefined, email: c.email ?? undefined,
    address: c.direccion ? { "@type": "PostalAddress", streetAddress: c.direccion, postalCode: c.codigoPostal ?? undefined, addressLocality: c.municipio.nombre, addressRegion: "Comunidad de Madrid", addressCountry: "ES" } : undefined,
    image: c.imagenes.filter(esFotoReal).map(i => new URL(urlImagen(i.url), sitio).href),
    geo: c.latitud != null && c.longitud != null ? { "@type": "GeoCoordinates", latitude: c.latitud, longitude: c.longitud } : undefined,
    hasMap: urlPublica(c.googleMapsUrl) ?? urlComoLlegar(c),
    sameAs: [urlPublica(c.web), urlPublica(c.instagram)].filter(Boolean),
    openingHoursSpecification: horarios.map(h => ({ "@type": "OpeningHoursSpecification", dayOfWeek: `https://schema.org/${dias[h.diaSemana - 1]}`, opens: h.horaApertura?.slice(0, 5), closes: h.horaCierre?.slice(0, 5) })),
  };
}

// Identifica al directorio como sitio y organización editorial, sin atribuirle un local físico.
export function crearSchemaSitio(): object {
  return { "@context": "https://schema.org", "@graph": [
    { "@type": "Organization", "@id": new URL("/#organizacion", sitio).href, name: "ProxiMolar", url: sitio.href },
    { "@type": "WebSite", "@id": new URL("/#sitio", sitio).href, name: "ProxiMolar", url: sitio.href, inLanguage: "es", publisher: { "@id": new URL("/#organizacion", sitio).href } },
  ] };
}

// Enumera únicamente las tarjetas visibles con sus enlaces canónicos.
export function crearSchemaListado(comercios: ComercioResumen[]): object {
  return { "@context": "https://schema.org", "@type": "ItemList", itemListElement: comercios.map((c, i) => ({
    "@type": "ListItem", position: i + 1, name: c.nombre, url: new URL(rutaComercio(c), sitio).href,
  })) };
}
