export type TipoSolicitud = "comercio" | "publicidad";
export type EstadoSolicitud = { exito: boolean; mensaje: string };

export const camposComunes = [
  { nombre: "nombreNegocio", etiqueta: "Nombre del negocio", limite: 160, tipo: "text", autocomplete: "organization" },
  { nombre: "personaContacto", etiqueta: "Persona de contacto", limite: 120, tipo: "text", autocomplete: "name" },
  { nombre: "email", etiqueta: "Email de contacto", limite: 254, tipo: "email", autocomplete: "email" },
  { nombre: "telefono", etiqueta: "Teléfono de contacto", limite: 30, tipo: "tel", autocomplete: "tel" },
] as const;

export const camposComercio = [
  { nombre: "categoria", etiqueta: "Categoría o actividad", limite: 120, tipo: "text", opcional: false },
  { nombre: "direccion", etiqueta: "Dirección del negocio o zona donde prestas servicio", limite: 300, tipo: "text", opcional: false },
  { nombre: "descripcion", etiqueta: "Descripción breve", limite: 2000, tipo: "textarea", opcional: false },
  { nombre: "web", etiqueta: "Web (https://)", limite: 2000, tipo: "url", opcional: true },
  { nombre: "instagram", etiqueta: "Instagram u otra red social (https://)", limite: 2000, tipo: "url", opcional: true },
  { nombre: "whatsapp", etiqueta: "WhatsApp con prefijo de país", limite: 30, tipo: "tel", opcional: true },
  { nombre: "observaciones", etiqueta: "Observaciones", limite: 2000, tipo: "textarea", opcional: true },
] as const;

export const interesesPublicidad = [
  ["DESTACAR_NEGOCIO", "Destacar mi negocio"],
  ["POSICION_DESTACADA", "Aparecer en una posición destacada"],
  ["PROMOCION", "Promoción u oferta"],
  ["COLABORACION", "Colaboración"],
  ["OTRO", "Otro"],
] as const;

// Motivos de solicitud sobre fichas: ninguno publica nada automáticamente; todo pasa por revisión.
export const motivosSolicitud = {
  correccion: { titulo: "Corregir o completar una ficha", texto: "corrección o ampliación de datos (indica qué dato cambia y dónde podemos comprobarlo)", intro: "Indica qué dato hay que cambiar y dónde podemos comprobarlo. Revisaremos la solicitud antes de cambiar la ficha." },
  fotos: { titulo: "Envía fotos de tu negocio", texto: "envío de fotografías propias para la ficha", intro: "Las fotos reales ayudan a que te encuentren. Solo publicamos fotos de las que el negocio tenga los derechos, con su autoría." },
  propiedad: { titulo: "Solicitar la gestión de una ficha", texto: "gestión de la ficha por su titular. Te pediremos una comprobación antes de aceptar cambios", intro: "Si eres titular del negocio, podrás pedirnos cambios en tu ficha. Te pediremos una comprobación sencilla." },
  horario: { titulo: "Enviar el horario del negocio", texto: "horario de apertura. Indica los días y horas, los cierres y dónde está publicado (web, cartel, red social)", intro: "Solo mostramos «Abierto ahora» con horarios comprobados. Dinos el horario y dónde podemos verificarlo." },
  menu: { titulo: "Enviar menú del día u oferta", texto: "menú del día u oferta. Indica contenido, precio, fechas de validez y dónde está publicado", intro: "Envíanos tu menú del día u oferta con sus fechas de validez. Lo revisamos antes de publicarlo; nada aparece automáticamente." },
} as const;
export type MotivoSolicitud = keyof typeof motivosSolicitud;
