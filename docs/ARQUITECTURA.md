# Arquitectura de ProxiMolar (fase 4)

Fecha: 2026-12-10 · Rama: `fase-4-administracion-agenda` · Nada de lo descrito aquí está desplegado: es el estado del código.

## 1. Piezas

```
Navegador ──► Next.js 16 (Vercel, público)            Navegador ──► Next.js 16 /admin (homelab, privado, ADMIN_HABILITADO=true)
                 │  lib/api.ts (única capa de acceso)                    │  lib/api-admin.ts (Bearer de sesión, cookie __Host- httpOnly)
                 ▼                                                       ▼
           Caddy (api.proximolar.es) ──────────────────────► Spring Boot 3.5 / Java 21 ──► PostgreSQL 17 (Flyway V1–V17)
                                                                  │      ▲
                                            MEDIA_DIR (volumen) ◄─┘      └── n8n (red interna, credencial de ingesta con ámbitos)
```

- **Frontend público** (`frontend/`): Next.js App Router, React 19, renderizado en servidor. Lectura pública del catálogo y la agenda;
  únicos envíos: solicitudes (`/alta-comercio`, `/publicidad`, `/agenda/enviar`) por acciones de servidor y la medición agregada
  (`/api/metrica`, route handler que reenvía al backend).
- **Panel de administración** (`/admin`): el mismo proyecto Next, pero solo responde si `ADMIN_HABILITADO=true`; pensado para una
  instancia privada en el homelab. En Vercel devuelve 404. La sesión vive en una cookie `__Host-proximolar_admin` (httpOnly,
  Secure, SameSite=Strict) y se envía al backend como `Authorization: Bearer`. **Toda autorización se aplica en el backend.**
- **Backend** (`backend/`): Spring Boot sin Spring Security. Capas `controller → service → repository`; DTOs (records) en la API,
  nunca entidades. Filtros propios en `config/`:
  - `AutorizacionApiFilter`: `/api/admin/**` exige sesión de administrador válida (y contraseña ya cambiada); `/api/ingesta/**`
    exige una credencial de ingesta activa (el ámbito de cada operación se comprueba en `IngestaController`).
  - `LimiteSolicitudesFilter`: límite por visitante, origen y global para los POST públicos (solicitudes, inicio de sesión, analítica).
  - `PrivacidadSolicitudesFilter`: `no-store` y `noindex` en solicitudes, administración, ingesta y analítica.
- **Base de datos**: PostgreSQL 17, esquema solo por Flyway, `ddl-auto=validate`. Ver `BASE_DATOS.md`.
- **Medios**: las fotos subidas desde el panel se convierten a WebP con `sharp` en el servidor Next del panel (sin EXIF, rotación
  aplicada, 1280 y 640 px), el backend vuelve a validar la firma WebP (`ValidadorWebp`) y las guarda en `MEDIA_DIR`
  (`AlmacenMedios`, escritura atómica, nombre aleatorio de 32 hex). `GET /media/{id}-{640|1280}.webp` solo sirve imágenes aprobadas.
- **Automatización**: n8n (fuera de este repositorio; flujos exportables en `n8n/`) llama a `/api/ingesta/**` con credenciales de
  ámbito restringido. Ver `AGENDA_Y_AGENTES.md`.

## 2. Módulos del backend (fase 4)

| Dominio | Servicios | Controladores |
|---|---|---|
| Sesiones y auditoría (hito A) | `AutenticacionService`, `AuditoriaService`, `CredencialIngestaService`, `TokenSeguro` | `AdminSesionController`, `AdminSistemaController` |
| Catálogo y moderación (hito B) | `AdminComercioService`, `ValidadorHorarios`, `AdminSolicitudService`, `AdminImagenService`, `ValidadorWebp`, `AlmacenMedios`, `AdminCatalogoService` | `AdminComercioController`, `AdminRevisionController`, `AdminCatalogoController`, `MediaController` |
| Agenda (hito C) | `CalendarioEventos`, `EventoService`, `AdminEventoService` | `EventoController`, `AdminEventoController` |
| Ingesta (hito D) | `ClienteHttpSeguro`, `ExtractorEventos`, `IngestaService`, `AdminIngestaService` | `IngestaController`, `AdminIngestaController`, `SolicitudController` (`/api/solicitudes-evento`) |
| Analítica y promoción (hito E) | `AnaliticaService`, `DescubrimientoService`, `AdminCampanaService`; `MetricaRepository` (SQL con JdbcTemplate) | `AnaliticaController`, `AdminAnaliticaController` |

## 3. Decisiones no obvias

1. **Sin Spring Security**: el proyecto ya tenía filtros propios y la autorización necesaria es simple (dos tipos de credencial).
   Solo se usa `spring-security-crypto` para BCrypt. Los tokens (sesiones y credenciales) se guardan como huella SHA-256.
2. **Panel en el mismo Next.js pero desactivado por defecto**: evita un segundo proyecto y no expone `/admin` en Vercel.
3. **Imágenes procesadas en el panel, revalidadas en el backend**: el backend no necesita librerías nativas de imagen.
4. **Fechas de eventos en hora local de Madrid** (como se anuncian) y `fin_efectivo` calculado en Java (`CalendarioEventos`) para
   tener una única regla de «evento próximo».
5. **La ingesta crea candidatos, no eventos**: aprobar un candidato crea un borrador. La publicación automática exige
   `INGESTA_PUBLICACION_AUTOMATICA=true` **y** marca por fuente **y** fuente verificada de confianza ALTA **y** candidato completo
   con calidad ≥ 80. Por defecto está desactivada.
6. **Analítica propia agregada** en vez de una herramienta externa: solo contadores por día, sin datos personales; el ranking de
   popularidad sale de esos contadores, con decaimiento exponencial y alternativa editorial cuando hay pocos datos.
7. **`MetricaRepository` con SQL directo**: la tabla es de contadores (upsert con `ON CONFLICT`), no tiene sentido como entidad.

## 4. Flujo de una petición del panel

1. El formulario llama a una acción de servidor de Next (`app/admin/(panel)/**/acciones.ts`).
2. `peticionAdmin` lee la cookie de sesión y llama al backend con `Authorization: Bearer`.
3. `AutorizacionApiFilter` valida la sesión (huella SHA-256, caducidad absoluta de 12 h, inactividad de 2 h) y añade el administrador
   a la petición.
4. El servicio aplica las reglas de negocio y registra la acción en `auditoria_administracion`.
