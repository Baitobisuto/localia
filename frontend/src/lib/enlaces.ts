import type { ComercioDetalle, ComercioResumen, Horario, Imagen } from "./types";

// Genera una ruta de ficha inequívoca incluso al añadir municipios.
export function rutaComercio(comercio: Pick<ComercioResumen, "municipio" | "slug">): string {
  return `/${comercio.municipio.slug}/comercios/${comercio.slug}`;
}

// Descarta protocolos ejecutables en enlaces procedentes de datos externos.
export function urlPublica(valor: string | null | undefined): string | undefined {
  if (!valor) return undefined;
  try {
    const url = new URL(valor);
    return ["https:", "http:"].includes(url.protocol) ? url.href : undefined;
  } catch { return undefined; }
}

// Acepta imágenes locales o URLs HTTP sin permitir rutas relativas ambiguas.
export function urlImagen(valor?: string): string {
  if (valor?.startsWith("/images/") && !valor.includes("..")) return valor;
  return urlPublica(valor) ?? "/images/local.svg";
}

// Normaliza teléfonos y evita construir acciones con valores vacíos o inválidos.
export function numeroContacto(valor: string | null): string | undefined {
  if (!valor || !/^\+?[\d\s().-]+$/.test(valor)) return undefined;
  const numero = valor.replace(/[^\d+]/g, "");
  return /^\+?\d{7,15}$/.test(numero) ? numero : undefined;
}

// Presenta fechas de calendario sin desplazamientos por zona horaria.
export function formatearFecha(fecha: string): string {
  return new Intl.DateTimeFormat("es-ES", { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${fecha}T12:00:00Z`));
}

const ilustraciones: Record<string, string> = {
  restauracion: "/images/restaurante.svg", belleza: "/images/belleza.svg", motor: "/images/taller.svg", salud: "/images/salud.svg",
  tiendas: "/images/tiendas.svg", "hogar-y-reparaciones": "/images/hogar.svg", formacion: "/images/formacion.svg",
  inmobiliaria: "/images/inmobiliaria.svg", "servicios-profesionales": "/images/profesionales.svg", "ocio-y-actividades": "/images/ocio.svg",
  alojamiento: "/images/alojamiento.svg", mascotas: "/images/mascotas.svg",
};

// Distingue fotografías con permiso o licencia de las ilustraciones, que nunca se presentan como el local real.
export function esFotoReal(imagen: Imagen | null | undefined): imagen is Imagen {
  return Boolean(imagen && imagen.estadoPermiso && imagen.estadoPermiso !== "ILUSTRACION");
}

// Usa la variante reducida -640.webp generada junto a cada foto de 1280 px (locales en /images/ o subidas desde el panel en /media/).
export function varianteImagen(url: string, ancho: 640 | 1280): string {
  const variable = (url.startsWith("/images/") && url.endsWith("-1280.webp")) || /\/media\/[a-f0-9]{32}-1280\.webp$/.test(url);
  return variable ? url.replace(/-1280\.webp$/, `-${ancho}.webp`) : url;
}

// Elige una ilustración propia por categoría cuando todavía no hay fotografía real autorizada.
export function ilustracionCategoria(categoriaSlug: string): string {
  return ilustraciones[categoriaSlug] ?? "/images/local.svg";
}

// Construye la ruta de Google Maps hacia la dirección pública registrada, sin inventar coordenadas.
export function urlComoLlegar(c: Pick<ComercioDetalle, "nombre" | "direccion" | "codigoPostal" | "municipio">): string | undefined {
  if (!c.direccion?.trim()) return undefined;
  const destino = [c.nombre, c.direccion, c.codigoPostal, c.municipio.nombre, "España"].filter(Boolean).join(", ");
  return `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(destino)}`;
}

// Agrupa teléfonos españoles de nueve cifras para leerlos mejor sin alterar el número marcado.
export function formatearTelefono(valor: string): string {
  const numero = valor.replace(/\s/g, "");
  return /^\d{9}$/.test(numero) ? `${numero.slice(0, 3)} ${numero.slice(3, 5)} ${numero.slice(5, 7)} ${numero.slice(7)}` : valor;
}

// Resume el horario solo cuando los siete días comparten una única franja publicada.
export function resumirHorario(horarios: Horario[]): string | undefined {
  const franja = horarios[0];
  const iguales = horarios.length === 7 && new Set(horarios.map(h => h.diaSemana)).size === 7
    && horarios.every(h => !h.cerrado && h.horaApertura === franja.horaApertura && h.horaCierre === franja.horaCierre);
  return iguales ? `todos los días de ${formatearHora(franja.horaApertura)} a ${formatearHora(franja.horaCierre)}` : undefined;
}

// Obtiene día (1 = lunes) y minuto actuales en Europe/Madrid, con independencia de la zona del servidor.
export function momentoMadrid(ahora = new Date()): { dia: number; minuto: number } {
  const partes = new Intl.DateTimeFormat("en-GB", { timeZone: "Europe/Madrid", weekday: "short", hour: "2-digit", minute: "2-digit", hourCycle: "h23" }).formatToParts(ahora);
  const valor = (tipo: string) => partes.find(p => p.type === tipo)?.value ?? "";
  return { dia: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].indexOf(valor("weekday")) + 1, minuto: minutos(`${valor("hour")}:${valor("minute")}`) };
}

// Convierte HH:MM en minutos; 23:59 representa el cierre a medianoche y cuenta como fin del día.
function minutos(hora: string): number {
  const total = Number(hora.slice(0, 2)) * 60 + Number(hora.slice(3, 5));
  return total === 1439 ? 1440 : total;
}

// Muestra la hora publicada; el cierre a medianoche (guardado como 23:59) se presenta como 24:00.
export function formatearHora(hora: string | null): string {
  const valor = hora?.slice(0, 5) ?? "";
  return valor === "23:59" ? "24:00" : valor;
}

// Indica si está abierto en la hora de Madrid usando exclusivamente el horario registrado del día; sin datos devuelve null.
export function estadoApertura(horarios: Horario[], ahora = new Date()): "abierto" | "cerrado" | null {
  const { dia, minuto } = momentoMadrid(ahora);
  const franjas = horarios.filter(h => h.diaSemana === dia);
  if (!franjas.length) return null;
  return franjas.some(h => !h.cerrado && h.horaApertura && h.horaCierre && minutos(h.horaApertura) <= minuto && minuto < minutos(h.horaCierre)) ? "abierto" : "cerrado";
}

// Describe la franja relevante de hoy («hasta las 14:00» o «abre a las 17:00») solo con datos publicados.
export function detalleApertura(horarios: Horario[], ahora = new Date()): string | null {
  const { dia, minuto } = momentoMadrid(ahora);
  const franjas = horarios.filter(h => h.diaSemana === dia && !h.cerrado && h.horaApertura && h.horaCierre);
  const actual = franjas.find(h => minutos(h.horaApertura!) <= minuto && minuto < minutos(h.horaCierre!));
  if (actual) return `hasta las ${formatearHora(actual.horaCierre)}`;
  const siguiente = franjas.find(h => minutos(h.horaApertura!) > minuto);
  return siguiente ? `abre hoy a las ${formatearHora(siguiente.horaApertura)}` : null;
}

// Indica si una foto se tomó hace más de dos años, para presentarla como histórica y no como el aspecto actual.
export function esFotoHistorica(imagen: Imagen, hoy = new Date()): boolean {
  if (!imagen.fechaCaptura) return false;
  const captura = new Date(imagen.fechaCaptura);
  return hoy.getTime() - captura.getTime() > 2 * 365 * 24 * 3600 * 1000;
}

// Devuelve hasta dos iniciales significativas para el monograma de las tarjetas sin foto.
export function iniciales(nombre: string): string {
  const palabras = nombre.replace(/[^\p{L}\p{N}\s]/gu, " ").split(/\s+/).filter(p => p.length > 2 || /^\p{Lu}/u.test(p));
  return (palabras.slice(0, 2).map(p => p[0]).join("") || nombre.slice(0, 1)).toUpperCase();
}

// Elige de forma estable uno de seis tonos para que las ilustraciones de una misma categoría no sean idénticas.
export function tonoComercio(slug: string): number {
  let suma = 0;
  for (const caracter of slug) suma = (suma * 31 + caracter.charCodeAt(0)) % 997;
  return suma % 6;
}
