export type Municipio = { id: number; nombre: string; slug: string };
// Municipio del listado público: con las coordenadas de su centro urbano (ausentes en versiones antiguas de la API).
export type MunicipioConCoordenadas = Municipio & { latitud?: number | null; longitud?: number | null };
export type Categoria = Municipio & { icono: string | null };
export type Imagen = {
  url: string; textoAlternativo: string; orden: number;
  // Ausentes en versiones antiguas de la API: se tratan como ilustración.
  estadoPermiso?: "ILUSTRACION" | "PROPIA" | "AUTORIZADA" | "LICENCIA_LIBRE"; muestraEstablecimiento?: boolean;
  autor?: string | null; licencia?: string | null; fuenteUrl?: string | null; requisitosAtribucion?: string | null;
  fechaCaptura?: string | null;
};
export type Horario = { diaSemana: number; horaApertura: string | null; horaCierre: string | null; cerrado: boolean };
export type Fuente = { tipoFuente: string; url: string; fechaConsulta: string };
export type ComercioResumen = {
  id: number; nombre: string; slug: string; categoria: Categoria; municipio: Municipio;
  descripcion: string | null; direccion: string | null; telefono: string | null; whatsapp: string | null;
  destacado: boolean; verificado: boolean; demo: boolean; imagenPrincipal: Imagen | null; subcategoria?: string | null;
  // Ausentes en versiones antiguas de la API: sin horario no se muestra estado de apertura.
  horarios?: Horario[]; fechaAlta?: string | null;
};
export type ComercioDetalle = Omit<ComercioResumen, "imagenPrincipal" | "horarios"> & {
  codigoPostal: string | null; email: string | null; web: string | null; instagram: string | null;
  googleMapsUrl: string | null; fechaVerificacion: string | null;
  horarios: Horario[]; imagenes: Imagen[]; fuentes: Fuente[];
  latitud?: number | null; longitud?: number | null; servicios?: string | null; notaHorario?: string | null;
  facebook?: string | null; horariosEspeciales?: HorarioEspecial[];
};
export type HorarioEspecial = { fechaInicio: string; fechaFin: string; cerrado: boolean; horaApertura: string | null; horaCierre: string | null; motivo: string | null };
export type Filtros = { buscar?: string; categoria?: string; municipio?: string; destacado?: string; verificado?: string };
export type CategoriaEvento = { id: number; nombre: string; slug: string };
export type EstadoEvento = "PROGRAMADO" | "CANCELADO" | "APLAZADO" | "REPROGRAMADO";
export type EventoResumen = {
  id: number; titulo: string; slug: string; resumen: string | null; municipio: Municipio; categoria: CategoriaEvento;
  fechaInicio: string; horaInicio: string | null; fechaFin: string | null; horaFin: string | null; lugar: string | null;
  gratuito: boolean | null; precio: string | null; estadoEvento: EstadoEvento; fechaInicioAnterior: string | null;
  imagenUrl: string | null; imagenCredito: string | null; destacado: boolean;
};
export type EventoDetalle = EventoResumen & {
  descripcion: string | null; finEfectivo: string; terminado: boolean; direccion: string | null; latitud: number | null; longitud: number | null;
  organizador: string | null; urlInformacion: string | null; urlEntradas: string | null; accesibilidad: string | null; notaEstado: string | null;
  fuenteNombre: string | null; fuenteUrl: string | null; fechaConsulta: string | null; actualizadoEn: string;
};
export type PaginaEventos = { elementos: EventoResumen[]; pagina: number; tamano: number; total: number; totalPaginas: number };
export type PeriodoAgenda = "proximos" | "hoy" | "fin-de-semana" | "recientes";

// Descubrimiento (fase 4, hito E). El criterio dice cómo se eligió cada lista; las promociones llevan siempre su etiqueta.
export type Promocion = { campanaId: number; tipo: "EDITORIAL" | "PROMOCION" | "PATROCINADO"; etiqueta: string; comercio: ComercioResumen | null; evento: EventoResumen | null };
export type Descubrir = {
  comercios: ComercioResumen[]; criterioComercios: "POPULARIDAD" | "EDITORIAL"; tendencia: ComercioResumen[];
  categorias: { nombre: string; slug: string }[]; criterioCategorias: "BUSQUEDAS" | "CATALOGO"; recientes: ComercioResumen[];
  eventos: EventoResumen[]; criterioEventos: "POPULARIDAD" | "PROXIMOS"; finDeSemana: EventoResumen[]; promociones: Promocion[];
};

// Vertical de carreras (V22). Todo lo que no consta llega a null; nada se deduce de ediciones anteriores.
export type Disciplina = "ASFALTO" | "TRAIL" | "CROSS" | "OBSTACULOS" | "PISTA" | "MIXTA";
export type EstadoInscripcion = "DESCONOCIDO" | "PROXIMAMENTE" | "ABIERTA" | "CERRADA" | "COMPLETA";
export type Geografia = { codigoIne: string; nombre: string; slug: string };
export type Recorrido = {
  id: number; nombre: string; modalidad: "CARRERA" | "MARCHA"; distanciaM: number | null; desnivelPositivoM: number | null;
  horaSalida: string | null; precioMin: number | null; precioMax: number | null; notaPrecio: string | null; terreno: string | null;
  urlGpx: string | null; nota: string | null;
};
export type Carrera = {
  eventoId: number; titulo: string; slug: string; resumen: string | null; municipio: Municipio; provincia: Geografia | null;
  comunidad: Geografia | null; nucleo: string | null; zonaHoraria: string; fechaInicio: string; horaInicio: string | null;
  fechaFin: string | null; lugar: string | null; estadoEvento: EstadoEvento; fechaInicioAnterior: string | null; terminado: boolean;
  disciplina: Disciplina | null; tematicas: string[]; fechaConfirmada: boolean; estadoInscripcion: EstadoInscripcion;
  inscripcionAbre: string | null; inscripcionCierra: string | null; inscripcionCierraHora: string | null; urlInscripcion: string | null;
  urlReglamento: string | null; urlResultados: string | null; nota: string | null; serie: { nombre: string; slug: string; urlOficial: string | null } | null;
  fuenteUrl: string | null; fechaVerificacion: string | null; actualizadoEn: string | null; distanciaKm: number | null; ubicacionAproximada: boolean;
  recorridos: Recorrido[];
  // false: detectada por el título como carrera a pie; tipo, distancias y precios aún sin revisar (se muestran como pendientes).
  datosRevisados: boolean;
  // Imagen propia del evento subida con permiso y su crédito (opcionales: la API simulada antigua no los trae).
  imagenUrl?: string | null; imagenCredito?: string | null;
};
export type ResultadoCarreras = {
  elementos: Carrera[]; pagina: number; tamano: number; total: number; totalPaginas: number; sinUbicacion: number;
  origen: { nombre: string; latitud: number; longitud: number; radioKm: number } | null;
};
export type MunicipioIndice = { codigoIne: string | null; nombre: string; slug: string; latitud: number | null; longitud: number | null; proximas: number;
  nucleos: { nombre: string; slug: string; proximas: number }[] };
export type ProvinciaIndice = { codigoIne: string; nombre: string; slug: string; zonaHoraria: string; proximas: number; municipios: MunicipioIndice[] };
export type ComunidadIndice = { codigoIne: string; nombre: string; slug: string; proximas: number; provincias: ProvinciaIndice[] };
export type IndiceCarreras = {
  comunidades: ComunidadIndice[]; series: { nombre: string; slug: string; proximas: number }[];
  disciplinas: Record<Disciplina, number>; distancias: Record<string, number>; proximas: number; actualizadoEn: string | null;
  tematicas?: Record<string, number>; meses?: Record<string, number>;
};
