export type Municipio = { id: number; nombre: string; slug: string };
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
