// Contratos del panel de administración (espejo de los DTO del backend).
export type Pagina<T> = { elementos: T[]; pagina: number; tamano: number; total: number; totalPaginas: number };
export type CuentaAdmin = { usuario: string; nombreVisible: string; debeCambiarContrasena: boolean };
export type EntradaAuditoria = { id: number; usuario: string; accion: string; entidad: string; entidadId: number | null; detalle: string | null; creadaEn: string };
// detalles: líneas adicionales del resultado (p. ej., los elementos que fallaron en una operación masiva).
export type EstadoFormulario = { error?: string; ok?: string; valores?: Record<string, string>; detalles?: string[] };

export type Referencia = { id: number; nombre: string; slug: string };
export type ComercioFila = { id: number; nombre: string; slug: string; municipio: string; municipioSlug: string; categoria: string; activo: boolean;
  verificado: boolean; destacado: boolean; demo: boolean; conHorario: boolean; eliminadoEn: string | null; updatedAt: string | null };
export type Franja = { diaSemana: number; horaApertura: string | null; horaCierre: string | null; cerrado: boolean };
export type HorarioEspecialAdmin = { id: number; fechaInicio: string; fechaFin: string; cerrado: boolean; horaApertura: string | null; horaCierre: string | null; motivo: string | null };
export type FuenteAdmin = { id: number; tipoFuente: string; url: string; fechaConsulta: string };
export type ImagenAdmin = { id: number; url: string; textoAlternativo: string; orden: number; estadoPermiso: string; autor: string | null; licencia: string | null;
  fuenteUrl: string | null; autorizacionPublicacion: string | null; requisitosAtribucion: string | null; fechaVerificacion: string | null; fechaCaptura: string | null; muestraEstablecimiento: boolean };
export type SubidaAdmin = { id: number; fichero: string; ancho: number; alto: number; bytes: number; textoAlternativo: string; estadoPermiso: string; autor: string;
  licencia: string; fuenteUrl: string | null; autorizacionPublicacion: string | null; fechaCaptura: string | null; estado: string; subidaPor: string; creadaEn: string };
export type RedireccionAdmin = { municipioSlug: string; slugAntiguo: string; motivo: string; creadaEn: string };
export type ComercioAdmin = { id: number; municipio: Referencia; categoria: Referencia; nombre: string; slug: string; descripcion: string | null; direccion: string | null;
  codigoPostal: string | null; telefono: string | null; whatsapp: string | null; email: string | null; web: string | null; instagram: string | null; facebook: string | null;
  googleMapsUrl: string | null; destacado: boolean; activo: boolean; demo: boolean; verificado: boolean; fechaVerificacion: string | null; subcategoria: string | null;
  latitud: number | null; longitud: number | null; servicios: string | null; notaHorario: string | null; eliminadoEn: string | null; createdAt: string; updatedAt: string;
  horarios: Franja[]; horariosEspeciales: HorarioEspecialAdmin[]; fuentes: FuenteAdmin[]; imagenes: ImagenAdmin[]; subidasPendientes: SubidaAdmin[]; redirecciones: RedireccionAdmin[]; rutaPublica: string };
export type PosibleDuplicado = { a: ComercioFila; b: ComercioFila; motivo: string };
export type MunicipioAdmin = { id: number; nombre: string; slug: string; activo: boolean; descripcion: string | null; informacionTuristica: string | null;
  webOficial: string | null; instagram: string | null; facebook: string | null; latitud: number | null; longitud: number | null; imagenUrl: string | null;
  imagenCredito: string | null; seoTitulo: string | null; seoDescripcion: string | null; orden: number; fuenteDatosUrl: string | null;
  fechaConsultaDatos: string | null; comercios: number; comerciosPublicados: number };
export type SubcategoriaAdmin = { id: number; nombre: string; orden: number; activo: boolean; comercios: number };
export type CategoriaAdmin = { id: number; nombre: string; slug: string; icono: string | null; activo: boolean; orden: number; descripcion: string | null;
  comercios: number; subcategorias: SubcategoriaAdmin[] };
export type SolicitudComercioAdmin = { id: number; motivo: string | null; fichaSlug: string | null; nombreNegocio: string; personaContacto: string; email: string;
  telefono: string; whatsapp: string | null; categoria: string; direccion: string; descripcion: string; web: string | null; instagram: string | null;
  observaciones: string | null; estado: string; notaInterna: string | null; revisadaEn: string | null; revisadaPor: string | null; comercioId: number | null; creadaEn: string };
export type SolicitudPublicidadAdmin = { id: number; nombreNegocio: string; personaContacto: string; email: string; telefono: string | null; tipoInteres: string;
  mensaje: string; estado: string; notaInterna: string | null; revisadaEn: string | null; revisadaPor: string | null; creadaEn: string };
export type CategoriaEventoAdmin = { id: number; nombre: string; slug: string };
export type EventoFila = { id: number; titulo: string; slug: string; municipio: string; municipioSlug: string; categoria: string; fechaInicio: string;
  horaInicio: string | null; estadoPublicacion: string; estadoEvento: string; terminado: boolean; conFuente: boolean; origen: string; eliminadoEn: string | null };
export type EventoAdmin = { id: number; municipio: Referencia; categoria: Referencia; titulo: string; slug: string; resumen: string | null; descripcion: string | null;
  fechaInicio: string; horaInicio: string | null; fechaFin: string | null; horaFin: string | null; finEfectivo: string; terminado: boolean; lugar: string | null;
  direccion: string | null; latitud: number | null; longitud: number | null; gratuito: boolean | null; precio: string | null; organizador: string | null;
  urlInformacion: string | null; urlEntradas: string | null; imagenUrl: string | null; imagenCredito: string | null; accesibilidad: string | null;
  estadoPublicacion: string; estadoEvento: string; fechaInicioAnterior: string | null; notaEstado: string | null; fuenteNombre: string | null;
  fuenteUrl: string | null; fechaConsulta: string | null; origen: string; destacado: boolean; eliminadoEn: string | null; creadoPor: string | null;
  actualizadoPor: string | null; publicadoEn: string | null; createdAt: string; updatedAt: string; rutaPublica: string };

// Ingesta de eventos (fase 4, hito D).
export type FuenteEventoAdmin = { id: number; nombre: string; municipioId: number | null; municipio: string | null; tipo: string; grupo: string; url: string;
  estrategia: string; urlFeed: string | null; frecuencia: string; confianza: string; restricciones: string | null; evidencia: string | null;
  verificada: boolean; fechaRevision: string | null; activa: boolean; ingestaHabilitada: boolean; publicacionAutomatica: boolean;
  ultimaEjecucion: string | null; ultimoResultado: string | null; erroresConsecutivos: number;
  estrategiaEtiqueta: string; estadoIngesta: "HABILITADA" | "DESHABILITADA" | "INACTIVA" | "SOLO_MANUAL"; estadoIngestaEtiqueta: string;
  tieneRestricciones: boolean; riesgoSeguridad: boolean; bloqueoHabilitacion: string | null;
  salud: "CORRECTA" | "IMPRODUCTIVA" | "CON_ERRORES" | "SIN_EJECUTAR"; saludEtiqueta: string; improductiva: boolean; estadisticas: EstadisticasFuente };
export type EstadisticasFuente = { ejecuciones: number; recibidos: number; candidatosNuevos: number; duplicados: number; descartados: number;
  publicados: number; ejecucionesConError: number; candidatosPendientes: number; candidatosAprobados: number; candidatosRechazados: number;
  ultimoResultadoDetalle: "OK" | "SIN_CANDIDATOS" | "ERROR" | "NUNCA" | null; ultimaDuracionMs: number | null;
  ejecucionesRecientesSinCandidatos: number; ejecucionesRecientesConsideradas: number };
export type EjecucionAdmin = { id: number; fuenteId: number; fuente: string; iniciadaPor: string; iniciadaEn: string; finalizadaEn: string | null;
  estado: string; recibidos: number; nuevos: number; duplicados: number; descartados: number; publicados: number; error: string | null;
  origenTipo: "AUTOMATIZACION" | "MANUAL" | "OTRO"; origenLegible: string; origenDetalle: string; duracionMs: number | null;
  resultadoDetalle: "OK" | "SIN_CANDIDATOS" | "ERROR" | "EN_CURSO" };
export type FichaFuente = { fuente: FuenteEventoAdmin; ejecuciones: Pagina<EjecucionAdmin> };
export type ResultadoEjecucion = { ejecucionId: number; estado: string; recibidos: number; nuevos: number; duplicados: number; descartados: number; publicados: number; error: string | null };
export type CandidatoAdmin = { id: number; origen: string; fuenteId: number | null; fuente: string | null; titulo: string; descripcion: string | null;
  municipioId: number | null; municipio: string | null; fechaInicio: string | null; horaInicio: string | null; fechaFin: string | null; horaFin: string | null;
  lugar: string | null; direccion: string | null; gratuito: boolean | null; precio: string | null; organizador: string | null; urlOriginal: string | null;
  estadoEvento: string; calidad: number; avisos: string | null; estado: string; motivoRevision: string | null; eventoId: number | null;
  contactoNombre: string | null; contactoEmail: string | null; recibidoEn: string; revisadoEn: string | null; revisadoPor: string | null;
  sugerencias: SugerenciasCandidato; evidencia: EvidenciaExtraccion; faltan: string[];
  // Cambio que la fuente publica de un candidato ya aprobado (otra fecha, cancelación o aplazamiento), pendiente de revisar.
  cambioDetectado?: string | null; cambioDetectadoEn?: string | null };
// Deducciones del clasificador: nunca se aplican solas. fechaDetectada es una fecha mencionada en el texto, no la del evento.
export type SugerenciasCandidato = { clasificacion: string | null; clasificacionEtiqueta: string; motivoClasificacion: string | null;
  municipioSugeridoId: number | null; municipioSugerido: string | null; categoriaSugeridaId: number | null; categoriaSugerida: string | null;
  fechaDetectada: string | null };
// fechaPublicacionOrigen es la fecha del artículo (pubDate), no la del evento.
export type EvidenciaExtraccion = { urlOriginal: string | null; urlFuente: string | null; estrategia: string | null;
  fechaPublicacionOrigen: string | null; fragmento: string | null; ejecucionId: number | null };
export type ResultadoMasivo = { solicitados: number; correctos: number; fallidos: number;
  resultados: { id: number; correcto: boolean; mensaje: string; eventoId: number | null }[] };
export type CredencialIngesta = { id: number; nombre: string; ambitos: string[]; activa: boolean; ultimoUso: string | null; creadaEn: string; revocadaEn: string | null };

// Analítica y campañas (fase 4, hito E).
export type FilaInforme = { id: number; nombre: string; vistas: number; interacciones: number };
export type TotalInforme = { id: number; nombre: string; total: number };
export type InformeAnalitica = { desde: string; hasta: string; municipioId: number | null; incluyePrueba: boolean; totalesPorTipo: Record<string, number>;
  porDia: { fecha: string; vistas: number; interacciones: number }[]; comercios: FilaInforme[]; eventos: FilaInforme[];
  categoriasBuscadas: TotalInforme[]; municipios: TotalInforme[]; origenes: Record<string, number> };
export type CampanaAdmin = { id: number; nombre: string; tipo: "EDITORIAL" | "PROMOCION" | "PATROCINADO"; comercioId: number | null; comercio: string | null;
  eventoId: number | null; evento: string | null; ubicacion: string; municipioId: number | null; municipio: string | null; categoriaId: number | null;
  categoria: string | null; prioridad: number; fechaInicio: string; fechaFin: string; activa: boolean; vigente: boolean; notas: string | null;
  creadaPor: string; createdAt: string; impresiones: number; interacciones: number };
export type MetricaComercio = { tipo: string; total: number; desdePromocion: number; anterior: number | null };
export type InformeComercio = { comercioId: number; nombre: string; slug: string; municipio: string; municipioSlug: string; categoria: string; activo: boolean;
  desde: string; hasta: string; comparacion: "ANTERIOR" | "ANIO_ANTERIOR" | "NINGUNA"; desdeComparacion: string | null; hastaComparacion: string | null;
  incluyePrueba: boolean; metricas: MetricaComercio[]; porDia: { fecha: string; vistas: number; contactos: number; compartidos: number }[];
  canales: Record<string, number>; canalesComparacion: Record<string, number> };
