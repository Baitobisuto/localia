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

// Usa la variante reducida -640.webp generada junto a cada foto local de 1280 px.
export function varianteImagen(url: string, ancho: 640 | 1280): string {
  return url.startsWith("/images/") && url.endsWith("-1280.webp") ? url.replace(/-1280\.webp$/, `-${ancho}.webp`) : url;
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
  return iguales ? `todos los días de ${franja.horaApertura?.slice(0, 5)} a ${franja.horaCierre?.slice(0, 5)}` : undefined;
}

// Indica si está abierto en la hora de Madrid usando exclusivamente el horario registrado del día.
export function estadoApertura(horarios: Horario[], ahora = new Date()): "abierto" | "cerrado" | null {
  const partes = new Intl.DateTimeFormat("en-GB", { timeZone: "Europe/Madrid", weekday: "short", hour: "2-digit", minute: "2-digit", hourCycle: "h23" }).formatToParts(ahora);
  const valor = (tipo: string) => partes.find(p => p.type === tipo)?.value ?? "";
  const dia = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].indexOf(valor("weekday")) + 1;
  const minutos = (hora: string) => Number(hora.slice(0, 2)) * 60 + Number(hora.slice(3, 5));
  const actual = minutos(`${valor("hour")}:${valor("minute")}`);
  const franjas = horarios.filter(h => h.diaSemana === dia);
  if (!franjas.length) return null;
  return franjas.some(h => !h.cerrado && h.horaApertura && h.horaCierre && minutos(h.horaApertura) <= actual && actual < minutos(h.horaCierre)) ? "abierto" : "cerrado";
}
