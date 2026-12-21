import type { EventoDetalle, EventoResumen } from "./types";
import { formatearHora, urlPublica } from "./enlaces";
import { sitio } from "./seo";

const ZONA = "Europe/Madrid";

const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

// Política de indexación estable de la agenda, compartida por la metadata de cada página y el sitemap: las landings
// permanentes (agenda general, fin de semana, gratis, cada categoría activa y la agenda de cada municipio visible) son
// siempre indexables y figuran en el sitemap, haya o no planes próximos; no se alterna noindex según el número de planes.
// Sin planes muestran contenido permanente útil (planes recientes, pueblos cercanos, tipos de plan y cómo proponer uno).
// Siguen en noindex /agenda/hoy (cambia cada día), el formulario de envío y las URLs con parámetros.
export function rutasPermanentesAgenda(categorias: { slug: string }[], municipios: { slug: string }[]): string[] {
  return ["/agenda", "/agenda/fin-de-semana", "/agenda/gratis",
    ...categorias.filter(c => SLUG.test(c.slug)).map(c => `/agenda/categoria/${c.slug}`),
    ...municipios.filter(m => SLUG.test(m.slug)).map(m => `/${m.slug}/agenda`)];
}
const diaLargo = new Intl.DateTimeFormat("es-ES", { weekday: "long", day: "numeric", month: "long", timeZone: "UTC" });
const diaCorto = new Intl.DateTimeFormat("es-ES", { weekday: "short", day: "numeric", month: "short", timeZone: "UTC" });

// Fecha de calendario sin desplazamientos de zona (las fechas llegan como AAAA-MM-DD locales de Madrid).
function fecha(valor: string): Date {
  return new Date(`${valor}T12:00:00Z`);
}

// Ruta canónica de un evento dentro de su municipio.
export function rutaEvento(e: Pick<EventoResumen, "municipio" | "slug">): string {
  return `/${e.municipio.slug}/agenda/${e.slug}`;
}

// «Sábado, 16 de enero · 19:00–21:00» o «Del sábado, 19 de diciembre (18:00) al domingo, 20 de diciembre», solo con
// los datos registrados. En eventos de varios días las horas registradas son el inicio del primer día y el fin del
// último (cada día puede tener otro horario, como detalla la descripción): la de inicio se ata al primer día y ninguna
// se presenta como horario diario.
export function textoFechaEvento(e: Pick<EventoResumen, "fechaInicio" | "horaInicio" | "fechaFin" | "horaFin">, corto = false): string {
  const f = corto ? diaCorto : diaLargo;
  if (e.fechaFin && e.fechaFin !== e.fechaInicio) {
    return `Del ${f.format(fecha(e.fechaInicio))}${e.horaInicio ? ` (${formatearHora(e.horaInicio)})` : ""} al ${f.format(fecha(e.fechaFin))}`;
  }
  const horas = e.horaInicio ? ` · ${formatearHora(e.horaInicio)}${e.horaFin ? `–${formatearHora(e.horaFin)}` : ""}` : "";
  const texto = f.format(fecha(e.fechaInicio));
  return `${texto.charAt(0).toUpperCase()}${texto.slice(1)}${horas}`;
}

// Día de la semana, día del mes y mes abreviados para la etiqueta de fecha de las tarjetas («sáb», «19», «dic»).
export function diaYMes(fechaIso: string): { semana: string; dia: string; mes: string } {
  const d = fecha(fechaIso);
  const corto = (opciones: Intl.DateTimeFormatOptions) => new Intl.DateTimeFormat("es-ES", { ...opciones, timeZone: "UTC" }).format(d).replace(".", "");
  return { semana: corto({ weekday: "short" }), dia: String(d.getUTCDate()), mes: corto({ month: "short" }) };
}

// Agrupa planes (ya ordenados por fecha) por día en el fin de semana y por mes en el resto; «hoy» y las listas cortas
// (menos de 4) no se agrupan. Compara por la clave sin formato y pone la mayúscula solo en el título.
export function agruparPlanes<T extends Pick<EventoResumen, "fechaInicio">>(eventos: T[], periodo: string): { titulo?: string; eventos: T[] }[] {
  if (periodo === "hoy" || eventos.length < 4) return [{ eventos }];
  const grupos: { clave: string; titulo: string; eventos: T[] }[] = [];
  for (const e of eventos) {
    const clave = periodo === "fin-de-semana" ? diaLargo.format(fecha(e.fechaInicio)) : mesDeFecha(e.fechaInicio);
    const grupo = grupos.find(g => g.clave === clave);
    if (grupo) grupo.eventos.push(e); else grupos.push({ clave, titulo: clave.charAt(0).toUpperCase() + clave.slice(1), eventos: [e] });
  }
  return grupos.map(({ titulo, eventos }) => ({ titulo, eventos }));
}

// Nombre del mes con año («diciembre de 2026») para agrupar la agenda por meses.
export function mesDeFecha(fechaIso: string): string {
  return new Intl.DateTimeFormat("es-ES", { month: "long", year: "numeric", timeZone: "UTC" }).format(fecha(fechaIso));
}

// Icono y tono de la ilustración propia de cada categoría de la agenda (sin fotografías ni recursos externos).
const VISUALES: Record<string, { icono: string; tono: string }> = {
  fiestas: { icono: "sparkle", tono: "terra" }, musica: { icono: "music", tono: "azul" }, "teatro-y-danza": { icono: "mask", tono: "malva" },
  cine: { icono: "film", tono: "noche" }, exposiciones: { icono: "palette", tono: "malva" }, infantil: { icono: "child", tono: "sol" },
  deporte: { icono: "ball", tono: "verde" }, naturaleza: { icono: "leaf", tono: "verde" }, gastronomia: { icono: "utensils", tono: "terra" },
  "mercados-y-ferias": { icono: "store", tono: "sol" }, talleres: { icono: "brush", tono: "sol" }, patrimonio: { icono: "columns", tono: "piedra" },
  "literatura-y-charlas": { icono: "book", tono: "azul" }, mayores: { icono: "heart", tono: "terra" }, juventud: { icono: "star", tono: "malva" },
  tradiciones: { icono: "sparkle", tono: "piedra" },
};
// Ilustración de la categoría (la genérica de calendario si la categoría no tiene una propia).
export function visualCategoria(slug: string): { icono: string; tono: string } {
  return VISUALES[slug] ?? { icono: "calendar", tono: "verde" };
}

const RUTA_IMAGEN_LOCAL = /^\/images\/(?:[a-z0-9][a-z0-9._-]*\/)*[a-z0-9][a-z0-9_-]*\.(?:webp|avif|jpe?g|png)$/i;

// Imagen propia del evento solo si está alojada en ProxiMolar: un fichero bajo /images/ o del almacén de medios del
// backend (subida con derechos de uso), sin parámetros ni rutas relativas. Las URL externas no se muestran: serían
// enlaces directos a webs de terceros sin control de su contenido.
export function imagenEvento(url: string | null): string | undefined {
  if (!url) return undefined;
  if (url.startsWith("/")) return RUTA_IMAGEN_LOCAL.test(url) && !url.includes("..") ? url : undefined;
  let destino: URL, medios: URL;
  try { destino = new URL(url); medios = new URL(process.env.MEDIA_URL_PUBLICA ?? ""); } catch { return undefined; }
  const base = medios.pathname.endsWith("/") ? medios.pathname : `${medios.pathname}/`;
  const fichero = destino.pathname.slice(base.length);
  const valida = destino.protocol === "https:" && destino.origin === medios.origin && destino.pathname.startsWith(base)
    && !destino.search && !destino.hash && !destino.username && /^[a-z0-9][a-z0-9_-]*\.(?:webp|avif|jpe?g|png)$/i.test(fichero);
  return valida ? destino.href : undefined;
}

// Texto para compartir: título, fecha y municipio, sin adornos.
export function textoCompartir(e: EventoResumen): string {
  return `${e.titulo} · ${textoFechaEvento(e, true)} · ${e.municipio.nombre}`;
}

// Precio tal como consta: gratuito solo si la fuente lo dice; si no hay dato, se indica.
export function textoPrecio(e: Pick<EventoResumen, "gratuito" | "precio">): string {
  if (e.gratuito === true) return "Gratuito";
  return e.precio ?? "Precio no indicado";
}

// Aviso de estado para eventos cancelados, aplazados o con nueva fecha.
export function avisoEstado(e: Pick<EventoResumen, "estadoEvento" | "fechaInicioAnterior">): string | null {
  if (e.estadoEvento === "CANCELADO") return "Cancelado";
  if (e.estadoEvento === "APLAZADO") return "Aplazado: nueva fecha pendiente";
  if (e.estadoEvento === "REPROGRAMADO" && e.fechaInicioAnterior) return `Nueva fecha (antes: ${diaCorto.format(fecha(e.fechaInicioAnterior))})`;
  return null;
}

// Fecha y hora local como AAAAMMDDTHHMMSS (sin zona) para iCalendar con TZID y para Google Calendar con ctz.
function local(fechaIso: string, hora: string | null): string {
  return `${fechaIso.replaceAll("-", "")}T${(hora ?? "00:00").slice(0, 5).replace(":", "")}00`;
}

// Día siguiente a una fecha AAAA-MM-DD, en el mismo formato.
function diaSiguiente(fechaIso: string): string {
  const d = fecha(fechaIso);
  d.setUTCDate(d.getUTCDate() + 1);
  return d.toISOString().slice(0, 10);
}

// Inicio y fin para calendarios. Sin hora: día completo (fin exclusivo). Con hora y sin fin conocido: fin = inicio
// (no se inventa duración). Hora de fin anterior a la de inicio el mismo día: termina de madrugada del día siguiente.
function tramo(e: EventoDetalle): { inicio: string; fin: string; diaCompleto: boolean } {
  if (!e.horaInicio) return { inicio: e.fechaInicio.replaceAll("-", ""), fin: diaSiguiente(e.fechaFin ?? e.fechaInicio).replaceAll("-", ""), diaCompleto: true };
  const inicio = local(e.fechaInicio, e.horaInicio);
  if (e.horaFin) {
    return { inicio, fin: local(fechaFinReal(e), e.horaFin), diaCompleto: false };
  }
  if (e.fechaFin) return { inicio, fin: local(e.fechaFin, "23:59"), diaCompleto: false };
  // Sin hora de fin registrada no se inventa una duración: el evento queda marcado solo a su hora de inicio.
  return { inicio, fin: inicio, diaCompleto: false };
}

// Escapa texto según RFC 5545 y pliega líneas largas.
export function textoIcs(valor: string): string {
  return valor.replace(/\\/g, "\\\\").replace(/;/g, "\\;").replace(/,/g, "\\,").replace(/\r?\n/g, "\\n");
}

// Pliega cada línea en trozos de como máximo 75 octetos UTF-8 sin partir caracteres (RFC 5545, 3.1).
export function plegar(linea: string): string {
  const partes: string[] = [];
  let actual = "", octetos = 0;
  for (const caracter of linea) {
    const tamano = Buffer.byteLength(caracter);
    if (octetos + tamano > (partes.length ? 74 : 75)) { partes.push(actual); actual = ""; octetos = 0; }
    actual += caracter;
    octetos += tamano;
  }
  partes.push(actual);
  return partes.join("\r\n ");
}

// Fichero iCalendar del evento (sin datos personales). Un evento cancelado se marca STATUS:CANCELLED.
export function crearIcs(e: EventoDetalle, ahora = new Date()): string {
  const t = tramo(e);
  const url = new URL(rutaEvento(e), sitio).href;
  const lugar = [e.lugar, e.direccion, e.municipio.nombre].filter(Boolean).join(", ");
  const lineas = [
    "BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//ProxiMolar//Agenda//ES", "CALSCALE:GREGORIAN", "METHOD:PUBLISH",
    "BEGIN:VTIMEZONE", "TZID:Europe/Madrid",
    "BEGIN:STANDARD", "DTSTART:19701025T030000", "RRULE:FREQ=YEARLY;BYMONTH=10;BYDAY=-1SU", "TZOFFSETFROM:+0200", "TZOFFSETTO:+0100", "TZNAME:CET", "END:STANDARD",
    "BEGIN:DAYLIGHT", "DTSTART:19700329T020000", "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=-1SU", "TZOFFSETFROM:+0100", "TZOFFSETTO:+0200", "TZNAME:CEST", "END:DAYLIGHT",
    "END:VTIMEZONE",
    "BEGIN:VEVENT", `UID:evento-${e.id}@${sitio.host}`, `DTSTAMP:${ahora.toISOString().replace(/[-:]/g, "").slice(0, 15)}Z`,
    t.diaCompleto ? `DTSTART;VALUE=DATE:${t.inicio}` : `DTSTART;TZID=${ZONA}:${t.inicio}`,
    t.diaCompleto ? `DTEND;VALUE=DATE:${t.fin}` : `DTEND;TZID=${ZONA}:${t.fin}`,
    `SUMMARY:${textoIcs(e.titulo)}`, `DESCRIPTION:${textoIcs(`${e.resumen ?? ""}\n\nMás información: ${url}`.trim())}`,
    ...(lugar ? [`LOCATION:${textoIcs(lugar)}`] : []), `URL:${url}`,
    `STATUS:${e.estadoEvento === "CANCELADO" ? "CANCELLED" : e.estadoEvento === "APLAZADO" ? "TENTATIVE" : "CONFIRMED"}`,
    "END:VEVENT", "END:VCALENDAR",
  ];
  return lineas.map(plegar).join("\r\n") + "\r\n";
}

// Enlace para añadir el evento a Google Calendar (sin cuenta ni scripts de terceros en la página).
export function enlaceGoogleCalendar(e: EventoDetalle): string {
  const t = tramo(e);
  const q = new URLSearchParams({ action: "TEMPLATE", text: e.titulo, dates: `${t.inicio}/${t.fin}`, details: new URL(rutaEvento(e), sitio).href,
    location: [e.lugar, e.direccion, e.municipio.nombre].filter(Boolean).join(", "), ...(t.diaCompleto ? {} : { ctz: ZONA }) });
  return `https://calendar.google.com/calendar/render?${q}`;
}

// Enlace para compartir por WhatsApp con el origen marcado para la analítica agregada.
export function enlaceWhatsApp(e: EventoResumen): string {
  const url = new URL(rutaEvento(e), sitio);
  url.searchParams.set("o", "whatsapp");
  return `https://wa.me/?text=${encodeURIComponent(`${textoCompartir(e)} · ${url.href}`)}`;
}

// Importe único registrado («12 €», «12,50 euros»); cualquier otro texto (tramos, «desde», «consultar») no se interpreta.
function importeRegistrado(precio: string | null): number | undefined {
  const m = precio?.trim().match(/^(\d{1,4}(?:[.,]\d{1,2})?)\s*(?:€|eur|euros?)$/i);
  return m ? Number(m[1].replace(",", ".")) : undefined;
}

// Tramos de precio explícitos («6 € anticipada, 8 € en taquilla»): mínimo y máximo de los importes que figuran. No se
// interpreta un texto aproximado o abierto («desde», «a partir de», «consultar», «aprox.»).
function tramoPrecios(precio: string | null): { minimo: number; maximo: number; cantidad: number } | undefined {
  if (!precio || /desde|partir|consult|aprox|donativ|voluntad|\+/i.test(precio)) return undefined;
  const importes = [...precio.matchAll(/(\d{1,4}(?:[.,]\d{1,2})?)\s*(?:€|eur\b|euros?\b)/gi)].map(m => Number(m[1].replace(",", ".")));
  return importes.length >= 2 ? { minimo: Math.min(...importes), maximo: Math.max(...importes), cantidad: importes.length } : undefined;
}

// Oferta de schema.org solo con precio conocido: gratuidad declarada por la fuente (0), importe único o tramo explícito.
// Precio desconocido: sin offers (nunca se presenta como gratuito).
function ofertaEvento(e: EventoDetalle): object | undefined {
  const url = urlPublica(e.urlEntradas) ?? urlPublica(e.urlInformacion);
  const importe = e.gratuito === true ? 0 : importeRegistrado(e.precio);
  if (importe !== undefined) return { "@type": "Offer", price: importe, priceCurrency: "EUR", url };
  const tramo = e.gratuito === false || e.gratuito == null ? tramoPrecios(e.precio) : undefined;
  return tramo && { "@type": "AggregateOffer", lowPrice: tramo.minimo, highPrice: tramo.maximo, offerCount: tramo.cantidad, priceCurrency: "EUR", url };
}

// Descripción del evento: el resumen o la descripción propios; si faltan, una frase compuesta solo con los datos que la
// ficha muestra (categoría, título, fecha, lugar y precio conocido), sin añadir nada que no conste.
export function descripcionEvento(e: EventoDetalle): string {
  const propia = e.resumen ?? e.descripcion;
  if (propia) return propia;
  const precio = e.gratuito === true ? " Entrada gratuita." : e.precio ? ` Precio: ${e.precio}.` : "";
  return `${e.categoria.nombre}: ${e.titulo}. ${textoFechaEvento(e)} en ${[e.lugar, e.municipio.nombre].filter(Boolean).join(", ")}.${precio}`;
}

// Event de schema.org (SportsEvent, subtipo que Google admite, en la categoría Deporte) solo con datos registrados y con
// fuente; no aplica a eventos terminados hace más de 30 días.
// location: el lugar registrado o, si falta, el municipio (lo mismo que muestra la ficha en «Dónde»). offers según
// ofertaEvento. image: la imagen propia de la ficha (alojada en ProxiMolar) o, si no hay, la tarjeta generada para el plan
// (título, fecha y lugar; 1200×630), la misma que su og:image; nunca un cartel externo ni una foto ilustrativa ajena.
// organizer y performer solo si constan: no se deducen de la fuente. En eventos de varios días endDate es el final del
// último día; el horario de cada día figura en la descripción visible.
export function crearSchemaEvento(e: EventoDetalle, ahora = new Date()): object | null {
  if (!e.fuenteUrl) return null;
  if (e.terminado && ahora.getTime() - new Date(e.finEfectivo).getTime() > 30 * 86400000) return null;
  const conHora = (f: string, h: string | null) => h ? `${f}T${h.slice(0, 5)}:00${desfaseMadrid(f)}` : f;
  const estados = { PROGRAMADO: "EventScheduled", CANCELADO: "EventCancelled", APLAZADO: "EventPostponed", REPROGRAMADO: "EventRescheduled" } as const;
  const url = new URL(rutaEvento(e), sitio).href;
  const imagen = imagenEvento(e.imagenUrl) ?? `${rutaEvento(e)}/tarjeta.png`;
  return {
    "@context": "https://schema.org", "@type": e.categoria.slug === "deporte" ? "SportsEvent" : "Event", "@id": `${url}#evento`, name: e.titulo, description: descripcionEvento(e),
    url,
    startDate: conHora(e.fechaInicio, e.horaInicio),
    endDate: e.fechaFin || e.horaFin ? conHora(fechaFinReal(e), e.horaFin) : undefined,
    eventStatus: `https://schema.org/${estados[e.estadoEvento]}`,
    previousStartDate: e.estadoEvento === "REPROGRAMADO" && e.fechaInicioAnterior ? e.fechaInicioAnterior : undefined,
    eventAttendanceMode: "https://schema.org/OfflineEventAttendanceMode",
    location: { "@type": "Place", name: e.lugar ?? e.municipio.nombre, address: { "@type": "PostalAddress", streetAddress: e.direccion ?? undefined, addressLocality: e.municipio.nombre, addressRegion: "Comunidad de Madrid", addressCountry: "ES" },
      geo: e.latitud != null && e.longitud != null ? { "@type": "GeoCoordinates", latitude: e.latitud, longitude: e.longitud } : undefined },
    organizer: e.organizador ? { "@type": "Organization", name: e.organizador } : undefined,
    isAccessibleForFree: e.gratuito === true ? true : undefined,
    offers: ofertaEvento(e),
    image: [new URL(imagen, sitio).href],
  };
}

// Día en que termina: el indicado, o el siguiente si acaba de madrugada (hora de fin no posterior a la de inicio).
function fechaFinReal(e: Pick<EventoDetalle, "fechaInicio" | "fechaFin" | "horaInicio" | "horaFin">): string {
  if (e.fechaFin) return e.fechaFin;
  return e.horaInicio && e.horaFin && e.horaFin.slice(0, 5) <= e.horaInicio.slice(0, 5) ? diaSiguiente(e.fechaInicio) : e.fechaInicio;
}

// Desfase horario de Madrid (+01:00 o +02:00) en una fecha concreta.
export function desfaseMadrid(fechaIso: string): string {
  const nombre = new Intl.DateTimeFormat("en-US", { timeZone: ZONA, timeZoneName: "shortOffset" }).formatToParts(fecha(fechaIso)).find(p => p.type === "timeZoneName")?.value ?? "GMT+1";
  const horas = Number(nombre.replace("GMT", "")) || 1;
  return `+${String(horas).padStart(2, "0")}:00`;
}

// Distancia aproximada en km entre dos puntos (haversine): basta para ordenar pueblos vecinos.
function distanciaKm(a: { latitud: number; longitud: number }, b: { latitud: number; longitud: number }): number {
  const rad = (g: number) => g * Math.PI / 180;
  const h = Math.sin(rad(b.latitud - a.latitud) / 2) ** 2 + Math.cos(rad(a.latitud)) * Math.cos(rad(b.latitud)) * Math.sin(rad(b.longitud - a.longitud) / 2) ** 2;
  return 12742 * Math.asin(Math.sqrt(h));
}

// Pueblos más cercanos a uno dado (por distancia real entre centros urbanos), para enlazar sus agendas: por defecto solo
// los que tienen planes próximos; con soloConPlanes=false, también los demás (contenido permanente de las agendas sin
// planes). Sin coordenadas (API antigua) no sugiere nada: nunca inventa cercanía.
export function pueblosCercanos<M extends { slug: string; nombre: string; latitud?: number | null; longitud?: number | null }>(
  slug: string, municipios: M[], resumen: { municipio: string; proximos: number }[], maximo = 6, soloConPlanes = true): (M & { proximos: number; km: number })[] {
  const origen = municipios.find(m => m.slug === slug);
  if (origen?.latitud == null || origen.longitud == null) return [];
  const planes = new Map(resumen.map(r => [r.municipio, r.proximos]));
  return municipios.filter(m => m.slug !== slug && m.latitud != null && m.longitud != null && (!soloConPlanes || (planes.get(m.slug) ?? 0) > 0))
    .map(m => ({ ...m, proximos: planes.get(m.slug) ?? 0, km: distanciaKm(origen as { latitud: number; longitud: number }, m as { latitud: number; longitud: number }) }))
    .sort((a, b) => a.km - b.km).slice(0, maximo);
}

// Planes ya celebrados (terminados antes de hoy en Madrid), del más reciente al más antiguo: contenido real que las
// agendas muestran, marcado como pasado, cuando no hay planes próximos.
export function planesCelebrados<T extends Pick<EventoResumen, "fechaInicio" | "fechaFin">>(eventos: T[], hoy: string, maximo = 6): T[] {
  return eventos.filter(e => (e.fechaFin ?? e.fechaInicio) < hoy)
    .sort((a, b) => (b.fechaFin ?? b.fechaInicio).localeCompare(a.fechaFin ?? a.fechaInicio)).slice(0, maximo);
}

// Fecha de hoy en Madrid (AAAA-MM-DD), comparable con las fechas de calendario de los eventos.
export function hoyMadrid(ahora = new Date()): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: ZONA, year: "numeric", month: "2-digit", day: "2-digit" }).format(ahora);
}
