// Contratos del panel de administración (espejo de los DTO del backend).
export type Pagina<T> = { elementos: T[]; pagina: number; tamano: number; total: number; totalPaginas: number };
export type CuentaAdmin = { usuario: string; nombreVisible: string; debeCambiarContrasena: boolean };
export type EntradaAuditoria = { id: number; usuario: string; accion: string; entidad: string; entidadId: number | null; detalle: string | null; creadaEn: string };
export type EstadoFormulario = { error?: string; ok?: string; valores?: Record<string, string> };
