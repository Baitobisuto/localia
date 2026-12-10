# Auditoría de seguridad y hardening de ProxiMolar

Fecha: 25 de septiembre de 2026. Base revisada: `d95058d`, con árbol de trabajo inicialmente limpio. Cambios locales, sin despliegue ni modificaciones en Railway o DNS.

## 1. Hallazgos y riesgo

| Riesgo | Hallazgo | Resultado |
|---|---|---|
| Alto (disponibilidad) | `https://www.proximolar.es` no acepta conexiones en 443. | Confirmado desde fuera del aislamiento. Pendiente de DNS, Custom Domain y TLS. |
| Medio | `www` apunta por CNAME a `parkingsrv0.dondominio.com`; HTTP responde Apache, redirige y crea `PHPSESSID`. | Es infraestructura del proveedor del dominio, no Next.js. No se modifica esa cookie en código. |
| Medio | Producción no enviaba CSP ni protección explícita contra clickjacking. | CSP parcial en enforcement y CSP completa en observación. El bloqueo de scripts queda pendiente de la segunda fase. |
| Medio | Envío HTTP a Resend sin timeout: una conexión lenta podía retener un hilo del backend indefinidamente. | Timeout de conexión de 5 segundos y de petición de 10 segundos. La solicitud guardada conserva el comportamiento previo si falla la notificación. |
| Medio | Los POST de solicitudes son anónimos y no hay límite de frecuencia en el código. | Riesgo residual de spam, consumo de base de datos/correo y denegación de servicio. Honeypot y validación no equivalen a rate limiting. Revisar límites y protección en el punto de entrada; no se ha añadido un contador en memoria ni un servicio externo. |
| Bajo | `application-local.yaml` no estaba ignorado, aunque README afirmaba que sí. | Se ignoran las variantes YAML/YML/properties locales. No se encontró una credencial real versionada en la revisión del árbol actual. |
| Hardening | Faltaban HSTS, nosniff, Referrer-Policy y Permissions-Policy. | Añadidas en frontend; defensas adecuadas a JSON en backend. HSTS no incluye subdominios. |
| Hardening | Errores Spring ya ocultaban mensajes y trazas, pero varios valores dependían del valor por defecto. | Se explicitan la exclusión de errores de binding y excepciones y se desactiva la página Whitelabel. |
| Bajo | La prueba SEO esperaba noindex en `/comercios`, contradiciendo el último commit. | Se actualiza la prueba, sin cambiar el comportamiento SEO de la aplicación. |

No se ha identificado un hallazgo crítico en el alcance revisado. Esto no es una garantía de ausencia de vulnerabilidades ni una prueba de carga o pentest exhaustivo.

## 2. Auditoría previa y separación de responsabilidades

### Frontend

- Next.js 16.3.4 / App Router, sin middleware/proxy ni rewrites propios. `poweredByHeader: false` ya estaba configurado. Se conserva.
- El catálogo se renderiza en servidor; alta, publicidad y privacidad tienen prerenderizado estático. Se conserva ese reparto.
- La única capa API es `src/lib/api.ts`, marcada `server-only`. `API_URL` tiene preferencia sobre la alternativa `NEXT_PUBLIC_API_URL`. No se incorporan URLs del backend a `connect-src`: el navegador se comunica con Next.js en su propio origen, y Node con Spring.
- No hay scripts de analítica, iframes, mapas embebidos, fuentes remotas, cámara, micrófono ni geolocalización. Fuentes del sistema y CSS local de Tailwind.
- Los scripts de Next/React y JSON-LD incluyen contenido inline. `JsonLd.tsx` escapa `<`, evitando el cierre de la etiqueta por datos externos.
- `next/image` usa `unoptimized: true`: no abre un proxy que descargue URLs arbitrarias en el servidor. Los recursos versionados son locales. El modelo permite imágenes HTTP(S) externas; la política en observación las señalará y no las bloqueará. Antes de enforcement hay que revisar también las imágenes existentes en la base de producción, que no se ha exportado ni inventariado desde Railway.
- Maps, WhatsApp, Instagram, webs y fuentes son enlaces de navegación. No necesitan permiso en `connect-src`, `script-src` ni `frame-src`.
- Existen formularios de solicitudes y Server Actions, además del buscador GET. Sin cookies propias, sesión o autenticación; sin credenciales de navegador. No se añaden funcionalidades ni endpoints de escritura nuevos.
- Se conserva la protección de origen y el límite de cuerpo por defecto de Server Actions; no se amplía `allowedOrigins` ni se desactiva la comprobación CSRF del framework.

### Backend

- Spring Boot 3.5.16, Java 21, JPA con consultas parametrizadas, Flyway y `ddl-auto=validate`. DTOs de salida, validación de filtros y formularios y honeypot existentes. Las solicitudes no se publican automáticamente.
- Los únicos POST existentes son `/api/solicitudes-comercio` y `/api/solicitudes-publicidad`. Se mantienen por compatibilidad; el catálogo permanece de lectura. No hay endpoints de administración/autenticación/debug.
- No hay dependencias de Actuator ni Swagger/OpenAPI. Las pruebas del contexto real confirman 404 en `/actuator`, `/actuator/health`, `/swagger-ui/index.html` y `/v3/api-docs`. No se afirma haber comprobado el dominio público del backend desplegado: no se ha identificado ni accedido al servicio de Railway.
- CORS ya limita `/api/**` a `FRONTEND_URL`, GET/HEAD/OPTIONS y Accept/Content-Type, sin credenciales y con preflight de 3600 segundos. No usa comodines en código. Mantener `FRONTEND_URL=https://proximolar.es` en Railway, nunca `*`, y no añadir www.
- Las llamadas Node → Spring no necesitan CORS. El rechazo de POST cross-origin no impide que un bot llame directamente al backend: CORS no es autenticación ni protección antispam.
- Errores inesperados genéricos; respuestas de negocio 404/409 usan mensajes literales conocidos. No se reflejan SQL ni datos enviados. Logs existentes registran operación, tipo de excepción, estado e identificadores de solicitud, sin contenido del correo ni claves. No se añaden trazas indiscriminadas que puedan filtrar datos personales. Las rutas de errores esperados pueden quedar en logs: aplicar acceso restringido y retención adecuada.
- Las respuestas de solicitudes ya tienen `no-store` y `X-Robots-Tag`; se conservan en su filtro específico.
- El perfil `local` activa datos demo. No activarlo en producción. Sin cambios de esquema, migraciones ni datos reales.

### Infraestructura

- La comprobación real devuelve 200 en HTTPS para el dominio principal y 301 de HTTP a HTTPS. `Server: railway-hikari`, `x-railway-*` y `x-hikari-trace` proceden del borde de Railway. No se intenta borrarlos en Next.js.
- DNS de www, el parking Apache/PHP y la emisión del certificado no se arreglan con middleware. El redirect añadido solo funciona después de que la petición llegue a Next.js.
- No se auditaron permisos de la cuenta Railway, copias de seguridad, variables efectivas, configuración del proxy, red privada ni acceso público a PostgreSQL desde un panel autenticado. Comprobarlos antes de declarar cerrado el hardening de infraestructura.

## 3. Políticas HTTP implementadas

Frontend, todas las rutas:

```text
X-Content-Type-Options: nosniff
X-Frame-Options: SAMEORIGIN
Referrer-Policy: strict-origin-when-cross-origin
Permissions-Policy: camera=(), microphone=(), geolocation=()
Content-Security-Policy: base-uri 'self'; object-src 'none'; frame-ancestors 'self'; frame-src 'none'; form-action 'self'
```

Solo en build de producción:

```text
Strict-Transport-Security: max-age=31536000
Content-Security-Policy-Report-Only: base-uri 'self'; object-src 'none'; frame-ancestors 'self'; frame-src 'none'; form-action 'self'; default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self'; font-src 'self'; connect-src 'self'
```

La CSP en enforcement **no bloquea scripts ni estilos** en esta fase. Sí limita el origen de la base, impide objetos y marcos embebidos, restringe quién puede embeber el sitio y dónde se envían formularios. SAMEORIGIN y frame-ancestors coinciden.

La política completa de observación no contiene `unsafe-inline` ni `unsafe-eval`. Es normal que notifique violaciones por hidratación/RSC, JSON-LD o estilos inline generados por `next/image` y páginas internas. No se presenta como una defensa XSS ya completa. Sin `report-uri`/`report-to`, la revisión se hace en la consola del navegador; no existe agregación remota ni un endpoint de informes. No enviar informes con URLs potencialmente personales a terceros sin decidir su tratamiento.

### Paso a enforcement completo

1. Revisar consola en producción o staging con el build de producción: portada, listados, filtros, ficha, formularios, navegación de cliente, carga, 404 y error de API. Inventariar los orígenes reales de imágenes.
2. Implementar nonce criptográfico nuevo por respuesta en `proxy.ts`, transmitir CSP al renderizador de Next y propagar el nonce a JSON-LD. Forzar renderizado dinámico de las páginas HTML que hoy son estáticas y revisar caché/CDN, evitando reutilizar nonces.
3. Validar también navegación RSC, prefetch, errores y formularios. Un nonce de script no autoriza atributos `style`; resolverlos por separado o justificar una excepción de estilos limitada. No añadir `unsafe-eval` en producción.
4. Aplicar enforcement completo cuando las violaciones legítimas estén resueltas; conservar una prueba de navegador. No basta con renombrar ahora Report-Only a Content-Security-Policy.

Los hashes de scripts RSC y JSON-LD cambian con el contenido; no se fija un hash del HTML observado. El SRI experimental de Next no sustituye una política para todos los scripts inline. El nonce se ha evaluado y diferido para no convertir todas las páginas estáticas a dinámicas en este cambio. Véase la [documentación de CSP de Next.js](https://nextjs.org/docs/app/guides/content-security-policy).

### HSTS

`includeSubDomains` obligaría a usar HTTPS también para www y otros subdominios durante un año en navegadores que reciban la política del dominio principal. Mientras www no tiene TLS, podría impedir incluso su redirección HTTP. Se omite y no se añade preload. HSTS del dominio principal también es persistente: quitar la cabecera no borra la política ya almacenada; su retirada necesita servir `max-age=0` por HTTPS.

Cuando **todos** los subdominios estén inventariados y tengan HTTPS válido, valorar `max-age=31536000; includeSubDomains` y volver a comprobarlos. No activar preload automáticamente.

Backend: nosniff, SAMEORIGIN, referrer y permisos iguales, con CSP `default-src 'none'; base-uri 'none'; object-src 'none'; frame-ancestors 'self'; form-action 'none'`, adecuada a una API JSON. El filtro envía HSTS solo si la conexión Servlet es segura. Railway normalmente termina TLS antes de Spring: para un backend público, verificar/aplicar HSTS en su borde. No se confía ciegamente en `X-Forwarded-Proto` ni se habilita una política global de proxies sin conocer la topología.

## 4. Secretos y configuración

Se revisaron referencias a password, token, API key, secretos y credenciales en los archivos versionados actuales. No se identificaron valores reales incrustados. No se ha hecho un escaneo exhaustivo de todos los objetos históricos de Git ni de las variables del panel Railway.

| Archivo / ubicación | Variable | Riesgo / acción |
|---|---|---|
| `backend/src/main/resources/application.yaml` | `DATABASE_PASSWORD`, `RESEND_API_KEY` | Referencias a entorno, sin valores incrustados. Mantener solo en backend; rotar si hubo exposición previa. |
| `.env.example` | `DATABASE_PASSWORD`, variables MAIL | Valor de desarrollo explícito, no usarlo en producción. El ejemplo MAIL heredado no representa toda la configuración actual de Resend. |
| `backend/src/main/resources/application-local.*` | Configuración local de datasource/mail | Ahora ignorada; nunca versionar credenciales. La plantilla `.example` sigue disponible. |
| `.env*`, `frontend/.env*` | Variables locales | Ignoradas salvo `.env.example`. Se ha verificado con `git check-ignore`. |
| `frontend/src/lib/api.ts` | `API_URL`, alternativa `NEXT_PUBLIC_API_URL` | Usar `API_URL` para direcciones privadas y nunca colocar secretos en `NEXT_PUBLIC_*`. |
| Pruebas de solicitudes | `localia.resend.api-key` | Valor sintético de test; cliente de correo simulado, sin envíos reales. |

No se muestran claves, contraseñas, tokens ni URLs privadas. Las cookies del parking PHP pertenecen al proveedor; la aplicación no tiene cookies propias que requieran ajustar Secure/HttpOnly/SameSite.

## 5. Archivos modificados

- `frontend/next.config.ts`: cabeceras centralizadas y redirect 308 condicionado al host exacto www, conservando ruta y query.
- `backend/src/main/java/es/localia/plataforma/config/CabecerasSeguridadFilter.java`: defensas de respuestas API sin añadir Spring Security.
- `backend/src/main/resources/application.yaml`: valores explícitos de errores de producción.
- `backend/src/main/java/es/localia/plataforma/service/ResendHttpClient.java`: timeouts de conexión y petición.
- `.gitignore`: configuración local de Spring.
- `frontend/scripts/verificar-seo.mjs`: validación HTTP de cabeceras en páginas/assets/404 y redirect www; actualización de expectativa obsoleta del directorio base.
- `backend/src/test/java/es/localia/plataforma/CatalogoIntegrationTest.java`: cabeceras, ausencia de cookies/herramientas internas, HTTPS y preflight.
- `docs/SEGURIDAD.md`: este informe y procedimiento de despliegue.

Sin nuevas dependencias, cambios de contratos API, base de datos, SEO funcional, diseño, autenticación o cookies. Se conserva CORS porque ya es restrictivo. No se han cambiado cabeceras del borde, DNS ni servicios externos. No se ha desplegado.

## 6. Configuración manual de Railway y DNS

1. En el servicio **frontend** de Railway, añadir `www.proximolar.es` en Custom Domains con el puerto correcto del servicio. Mantener `proximolar.es` como dominio principal.
2. En el proveedor DNS, sustituir el CNAME de www que ahora apunta al parking por **el destino exacto que Railway muestre para ese dominio**. Desactivar la redirección/parking del proveedor para www. Revisar que no existan registros A/AAAA incompatibles en el mismo nombre.
3. Añadir los registros de verificación/certificado que Railway solicite (CNAME/TXT y, si lo indica, `_acme-challenge`), sin inventar destinos. Revisar CAA si la emisión falla; no borrar restricciones sin conocer su finalidad.
4. Esperar propagación y certificado activo. Verificar TLS sin `-k`. Solo después podrá responder el redirect 308 de Next.js. Railway puede hacer primero un salto HTTP→HTTPS; comprobar que la cadena acaba en el dominio principal, sin bucles.
5. Frontend: `NEXT_PUBLIC_SITE_URL=https://proximolar.es` **durante el build**, `INDEXABLE=true` en producción y `API_URL` apuntando al backend correcto con `/api`. Reconstruir si cambia la variable pública. Previews con `INDEXABLE=false`.
6. Backend: `FRONTEND_URL=https://proximolar.es`, perfil `local` desactivado, `MAIL_ENABLED` según operación, `RESEND_API_KEY`, `RESEND_FROM`, `ADMIN_NOTIFICATION_EMAIL` y datasource mediante variables privadas. No usar `FRONTEND_URL=*` ni añadir www como origen de formularios.
7. Revisar exposición de PostgreSQL, privilegios mínimos del usuario de base de datos, backups/restauración, acceso/retención de logs, límites de recursos y protección de tráfico abusivo. Si se mantiene backend público, comprobar sus headers/errores por su propio dominio. No se ha cambiado su exposición para evitar romper consumidores de la API pública.

Referencias oficiales: [dominios en Railway](https://docs.railway.com/networking/domains/working-with-domains) y [diagnóstico TLS](https://docs.railway.com/networking/troubleshooting/ssl).

## 7. Validación ejecutada

- Frontend: lint, TypeScript y build correctos. Build final con `NEXT_PUBLIC_SITE_URL=https://proximolar.es` e `INDEXABLE=true`.
- `node scripts/verificar-seo.mjs`: correcto. Fixtures locales sin escribir en producción; comprueba SSR, canonical, metadata, sitemap, robots, JSON-LD, filtros, demos, 404, vacío/error de API, cabeceras y redirect www.
- Backend: `mvnw.cmd verify`, Java 21, PostgreSQL 17 de Testcontainers: **40 tests, 0 fallos, 0 errores, 0 omitidos; BUILD SUCCESS**, incluido empaquetado ejecutable. Correo simulado.
- `npm audit --omit=dev`: **0 vulnerabilidades reportadas** a la fecha. No sustituye un análisis SCA de Java ni garantiza ausencia de vulnerabilidades futuras.
- `git diff --check`: sin errores de espacios. Sin modificaciones de migraciones.
- La inicialización del navegador integrado falló por configuración de la herramienta. No se afirma una validación interactiva completa de navegador. Antes de promover CSP completa a enforcement, la validación de hidratación, navegación y formularios sigue siendo obligatoria.
- Fallos iniciales resueltos: acceso de Maven a dependencias dentro del aislamiento (validación fuera de él), Docker apagado (arrancado), build local con canonical localhost (rebuild con entorno de producción), prueba SEO obsoleta (alineada con el commit actual).

Comandos reproducibles en PowerShell desde la raíz:

```powershell
cd frontend
$env:NEXT_PUBLIC_SITE_URL='https://proximolar.es'
$env:INDEXABLE='true'
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run build
node scripts/verificar-seo.mjs
npm.cmd audit --omit=dev
cd ../backend
# Java 21 y Docker disponibles; cada prueba utiliza su PostgreSQL aislado.
.\mvnw.cmd verify
```

## 8. Comprobación tras desplegar

```powershell
curl.exe -I "https://proximolar.es"
curl.exe -I "http://proximolar.es"
curl.exe -I "https://www.proximolar.es"
curl.exe -I "http://www.proximolar.es"
curl.exe -IL --max-redirs 5 "http://www.proximolar.es/comercios?buscar=prueba"
curl.exe -s -D - -o NUL "https://proximolar.es" | findstr /I "strict-transport-security content-security-policy x-content-type-options x-frame-options referrer-policy permissions-policy"
Resolve-DnsName www.proximolar.es
curl.exe -s "https://proximolar.es/robots.txt"
curl.exe -s "https://proximolar.es/sitemap.xml"
curl.exe -s -D - -o NUL "https://proximolar.es/no-existe"
```

Esperado: principal HTTPS 200, principal HTTP 301 hacia HTTPS, www HTTPS 308 hacia principal tras arreglar DNS/TLS, www HTTP termina en principal, sin Apache/PHP. HSTS sin includeSubDomains/preload; **ambas** cabeceras CSP diferenciadas; X-Powered-By ausente. El 404 debe seguir siendo 404 con cabeceras, no un 200. `Server: railway-hikari` puede permanecer.

Para el backend, sustituir únicamente el origen por el asignado realmente en Railway. Estos comandos son de lectura/preflight; no envían solicitudes ni correos:

```powershell
$backend='https://ORIGEN-REAL-DEL-BACKEND'
curl.exe -i "$backend/actuator"
curl.exe -i "$backend/swagger-ui/index.html"
curl.exe -i "$backend/v3/api-docs"
curl.exe -i "$backend/api/comercios?destacado=invalido"
curl.exe -i "$backend/api/comercios" -H "Origin: https://proximolar.es"
curl.exe -i -X OPTIONS "$backend/api/comercios" -H "Origin: https://proximolar.es" -H "Access-Control-Request-Method: GET" -H "Access-Control-Request-Headers: Content-Type"
curl.exe -i -X OPTIONS "$backend/api/comercios" -H "Origin: https://no-autorizado.example" -H "Access-Control-Request-Method: GET"
curl.exe -i -X OPTIONS "$backend/api/solicitudes-comercio" -H "Origin: https://proximolar.es" -H "Access-Control-Request-Method: POST"
```

Esperado: herramientas internas 404, filtro inválido 400 genérico sin trace/SQL; lectura/preflight autorizado con origen exacto y sin Allow-Credentials; origen ajeno y preflight POST rechazados. Revisar también caché, headers y HTTPS del servicio público del backend.

Reversión: revertir los archivos de código y reconstruir. No hay migración que deshacer. HSTS requiere tratar su persistencia explícitamente como se indica arriba. DNS y certificados tienen su propio ciclo de propagación y no se revierten con un cambio Git.

## Fase 4: revisión de seguridad independiente (2026-12-10)

Revisión de solo lectura del agente **Application Security Engineer** sobre `ce31609..HEAD` (hitos A–E). El agente verificó los
hallazgos con programas propios contra las clases compiladas y con los tests unitarios; no usó Docker ni red. Después se corrigieron
en el código los que se indican. **Nada está desplegado.**

### Hallazgos y estado

| Id | Severidad | Hallazgo | Estado |
|---|---|---|---|
| C1 | Crítica | Los filtros decidían con `getRequestURI()` (ruta en bruto). `/api/%61dmin/...` o `/api;x/admin/...` llegaban al controlador **sin autenticar** (GET del panel con datos personales) y se saltaban los límites de abuso. Verificado por el agente con MockMvc (200 con datos). | **Corregido**: nuevo `RutaCanonicaFilter` (el primero de la cadena) responde 400 a cualquier URI con `%`, `;`, `//`, `\` o segmentos `.`/`..`; los tres filtros deciden con la ruta normalizada del contenedor. Test de regresión `RutaCanonicaFilterTest` (ninguna variante llega al controlador). |
| M1 | Media | ReDoS cuadrático en `ExtractorEventos` (regex de JSON-LD y de `<script>/<style>`): 40 KB ≈ 1 s; 2 MB, decenas de minutos de CPU. | **Corregido**: recorridos lineales con `indexOf`, recorte previo de la entrada. Test con 2 MB hostiles (0,05 s). |
| M2 | Media | Se podía inflar el ranking llamando directamente a `POST /api/analitica/eventos` (300 clics por IP cada 10 min; IPv6 rotando). | **Corregido**: con `SOLICITUDES_TOKEN_FRONTEND` solo cuenta lo que llega por el frontend; tope de 1 por visitante, día, tipo y objetivo (huellas con sal diaria solo en memoria); IPv6 agrupada por /64. Tests unitarios. |
| M3 | Media | Bloqueo de cuentas sin autenticar: 5 intentos fallidos cada 15 min mantienen bloqueado a un administrador. | **Corregido en el código** (2026-12-10, ver «Seguimiento de la fase 4»): bloqueo por (cuenta, cliente) y sin bloqueo de la cuenta entera. Se mantiene la recomendación de restringir `/api/admin*` en Caddy. |
| B1 | Baja | Con la publicación automática activada, los lotes enviados por n8n (ámbito CANDIDATOS) podían publicarse solos. | **Corregido**: los lotes nunca se publican solos; solo una descarga directa de la fuente podría (y sigue desactivada por defecto). |
| B2 | Baja | La IP del visitante se toma de `x-real-ip`/`x-forwarded-for`; detrás de un proxy que no las sobrescriba, se podría falsear. | **Documentado**: en Vercel las fija la plataforma; en el homelab, el proxy del panel debe sobrescribir `X-Real-IP`. |
| B3 | Baja | Memoria/CPU del mapa del limitador con muchas IP. | **Corregido** en la revisión final (ver «Revisión de seguridad final»). |
| B4 | Baja | La descarga de una fuente no tenía tiempo total máximo (servidor lento byte a byte). | **Corregido**: la lectura se corta a los 30 s. |
| B5 | Baja | Los datos de contacto de las propuestas de eventos no caducaban. | **Corregido**: anonimización automática a los 12 meses de las propuestas ya resueltas (03:20). |
| B6 | Baja | Contraseñas de más de 72 bytes daban 500 (límite de BCrypt). | **Corregido**: validación con mensaje claro y test. |
| B7 | Baja | Límite de 16 MB para las acciones de servidor también en la web pública. | **Corregido**: 16 MB solo con `ADMIN_HABILITADO=true`; 1 MB en la web pública. |
| I1 | Info | Argumentos ligados de acciones del panel sin validar en tiempo de ejecución (solo los manipula un administrador con su token). | Pendiente (sin escalada posible). |
| I2 | Info | La CSP aplicada no incluye `script-src`/`default-src` (solo la Report-Only completa). Viene de antes. | Pendiente: activar con nonce. |
| I3 | Info | SSRF: *DNS rebinding* residual; robots.txt solo para la URL inicial; faltaban 6to4/Teredo/documentación. | Rangos 6to4, Teredo y documentación **bloqueados** (test). El resto, documentado. |
| I4 | Info | Fuentes con spam documentado figuran como verificadas y de confianza ALTA. | **Mitigado en el código** en la revisión final; sigue recomendado bajar su confianza en el panel. |
| I5 | Info | Credenciales de ingesta sin caducidad. | Pendiente: rotación manual mensual (`MANTENIMIENTO.md`). |
| I6 | Info | `/api/admin` y `/api/ingesta` accesibles desde Internet según el `Caddyfile` actual. | Propuesta en `DESPLIEGUE.md` §4 (no aplicada: fichero del propietario). |

### Controles comprobados por el revisor

Sesiones con token de 256 bits guardado como SHA-256, caducidad de 12 h e inactividad de 2 h, revocación al cerrar y al cambiar la
contraseña; inicio de sesión con mensaje único y tiempos igualados (sin enumeración); cambio obligatorio de contraseña aplicado en el
filtro; sin contraseña por defecto. Ámbitos de ingesta por endpoint y rechazo de sesiones de administrador en `/api/ingesta`. DTOs
en todos los contratos; SQL parametrizado (los nombres de columna de `MetricaRepository` salen de una lista blanca). Medios:
nombres aleatorios, ruta normalizada, solo WebP aprobados con `nosniff`. XXE desactivado en RSS. SSRF: lista cerrada de hosts, IP
públicas en cada redirección, 2 MB. XSS: el único `dangerouslySetInnerHTML` es el JSON-LD, que escapa `<`. CSRF del panel:
acciones de servidor con comprobación de origen y cookie `__Host-` SameSite=Strict. Publicación automática desactivada por defecto
con cinco condiciones y CHECK en base de datos. Analítica sin datos personales. Sin secretos en el diff ni en `n8n/*.json`.
V12–V17 aditivas.


## Seguimiento de la fase 4: analítica, GA4 y M3 (2026-12-10)

Revisión de solo lectura del agente **Application Security Engineer** sobre los cambios de este seguimiento (corrección de M3,
informe individual de negocio, GA4 con consentimiento). Ejecutó `AutenticacionServiceTest`; sin red ni Docker. **Nada desplegado.**

### Corrección de M3 (bloqueo de cuentas)

- Los fallos se cuentan **por (cuenta, cliente)**, en memoria y como huella SHA-256 (nunca la IP en claro). Cliente = la clave de
  `LimiteSolicitudesFilter` (IP verificada con el token del frontend o IP del par TCP; IPv6 por /64). 5 intentos en 15 min →
  ese origen queda bloqueado 15 min **solo para esa cuenta**. El administrador entra desde otra conexión.
- El intento se **reserva antes de BCrypt** (operación atómica), así que una ráfaga en paralelo no supera el cupo.
- Con 50 fallos de la cuenta en 15 min («bajo ataque»), cada origen pasa a tener **un** intento; un origen sin fallos sigue
  pudiendo entrar. La cuenta entera **nunca** se bloquea. `intentos_fallidos` en BD queda como dato informativo (sin migración).
- Un atacante que llama directamente a la API tampoco agota el cupo global de los accesos que llegan por el panel (N2).
- Tests: `AutenticacionServiceTest` (9/9) y `LimiteSolicitudesFilterTest` (6/6) cubre el bloqueo por origen, que un atacante no bloquea al administrador desde otro
  origen y el comportamiento bajo ataque distribuido.

### Hallazgos de la revisión y estado

| Id | Sev. | Hallazgo | Estado |
|---|---|---|---|
| N1 | Media | La primera versión de la corrección mantenía un freno global que bloqueaba la cuenta con 50 fallos (sin ventana temporal) y comprobaba el bloqueo antes de BCrypt sin reservar el intento: un atacante con varias IP (o goteando con una) podía seguir bloqueando al administrador. | **Corregido** (diseño descrito arriba; test de regresión). |
| N2 | Media (reclasificada por el Reality Checker) | El cupo **global** del limitador de acceso (100 peticiones/10 min) podía agotarse con unas 4 IP llamando directamente a la API y devolver 429 también al administrador: el mismo efecto que M3. | **Corregido**: en el acceso, el cupo global se cuenta por separado para las peticiones directas (`origen:`) y las que llegan por el panel con el token del frontend (`cliente:`). Test `elCupoGlobalDeAccesoDirectoNoBloqueaAlPanel`. Sigue recomendado servir `/api/admin*` solo por red privada (Caddy, `DESPLIEGUE.md` §4). |
| N3 | Baja | Actualización perdida de `intentos_fallidos` con fallos concurrentes (sin `@Version`). | **Sin impacto tras N1**: ese campo ya no decide ningún bloqueo. |
| N4 | Media | GA4 podía enviar el texto buscado en `page_referrer` (el buscador recarga la página con `?buscar=`). | **Corregido**: `page_referrer` saneado (mismo origen: solo `o`/`c`; otro origen: solo el origen). Comprobado con Node. |
| N5 | Baja | Retirada incompleta: «No medir» no avisaba a GA4 en la página abierta y al recargar con rechazo no se borraban las `_ga`. | **Corregido**: «No medir» emite el evento de consentimiento y el rechazo borra siempre las cookies `_ga*`. |
| I1 | Info | Permitir `https://www.googletagmanager.com` en `script-src` permite cargar cualquier contenedor GTM (solo en la CSP Report-Only). | Pendiente con I2: al activar la CSP con nonce, usar `'strict-dynamic'`. |
| — | — | Revisado sin hallazgos: autorización del informe individual (`/api/admin/**`, ruta CSV a través de `peticionAdmin`), SQL parametrizado, CSV sin fórmulas ejecutables y con nombre de fichero saneado, `no-store`, solo contadores agregados, GA4 sin carga antes del consentimiento y excluido de `/admin`, previsualizaciones y desarrollo. | — |

Revisión final del agente **Reality Checker** (commit b450894): además de N2, pidió condicionar la política de privacidad a la
configuración real de GA4 (ahora la describe como requisito previo y `DESPLIEGUE.md` la hace obligatoria), reforzar el test de
integración del informe (ahora exige el valor exacto), corregir el comentario de `--restablecer-contrasena` (ya no levanta los
bloqueos por origen, que caducan solos a los 15 min) y no depender del orden de las métricas en el frontend. Todo corregido.

Riesgo residual sin cambios: B2 (el proxy del panel debe sobrescribir `X-Real-IP`; si no, el cliente se puede falsear y el bloqueo
por origen pierde eficacia). GA4 depende además de la configuración de la propiedad (`SEARCH_CONSOLE_Y_GA4.md` §B).


## Revisión de seguridad final (fase final, 2026-12-10)

Revisión del agente **Application Security Engineer** sobre `5905952..HEAD` (operaciones masivas, clasificador, V18, consultas
y DTO nuevos, arreglo de formularios del panel) y sobre los pendientes anteriores. Sin Docker ni red: tests unitarios ejecutados;
los de integración nuevos están escritos y **pendientes de ejecutar** con `./mvnw verify`. **Nada desplegado.**

### Hallazgos y estado

| Id | Sev. | Hallazgo | Estado |
|---|---|---|---|
| F1 | Media (condicionada) | El secreto `SOLICITUDES_TOKEN_FRONTEND` viaja en la cabecera `X-Frontend-Token` de cada medición y solicitud que Vercel envía a `api.proximolar.es`, y el `log { format json }` del `Caddyfile` registra las cabeceras de la petición: el secreto (y la IP del visitante en `X-Cliente-IP`) queda en claro en `docker logs`. Caddy solo oculta por defecto `Authorization`, `Cookie`, `Set-Cookie` y `Proxy-Authorization`. Quien lea los registros puede suplantar al frontend: inflar la analítica (anula M2) y agotar con IP inventadas el cupo global de acceso «cliente:», que es el del panel (reabre N2). | **Propuesta** de filtro de registro en el `Caddyfile` (abajo). Tras aplicarla, **rotar** el secreto en backend, Vercel y panel, porque los registros antiguos lo contienen. |
| F2 | Baja (Media si el panel se publica) | `frontend/src/app/admin/acciones-sesion.ts:22` toma la IP de `x-real-ip` antes que de `x-forwarded-for`. Caddy no fija `X-Real-IP` por defecto y deja pasar la que envíe el cliente: detrás de Caddy sin `header_up`, el visitante elige su IP y el bloqueo por (cuenta, origen) de M3 pierde eficacia (es B2). | **Corregido en código** (`frontend/src/lib/ip-cliente.ts`, usado en acceso, solicitudes, propuestas de eventos y medición): se lee primero el primer valor de `X-Forwarded-For`, que Caddy sin `trusted_proxies` y Vercel sustituyen por la IP real; `X-Real-IP` queda solo de respaldo. Requisitos de despliegue: el panel se sirve **solo** detrás de Caddy (nunca `next start` expuesto directamente, donde `X-Forwarded-For` es falsificable), con `header_up X-Forwarded-For {remote_host}` y `header_up X-Real-IP {remote_host}` y **sin** `trusted_proxies` en ese bloque. Verificado con lint, typecheck y build; sin prueba detrás de un Caddy real. |
| F3 | Baja | Revisión o aprobación simultánea del mismo candidato (doble envío, dos pestañas, dos administradores): sin bloqueo de fila, dos aprobaciones podían crear **dos borradores** y un rechazo masivo podía pisar una aprobación en curso. | **Corregido**: `CandidatoEventoRepository.bloquearPorId` (`SELECT … FOR UPDATE`) en revisar, aprobar, aprobación masiva y rechazo masivo (este último bloquea en orden de id, sin interbloqueos). Test de integración `aprobacionesSimultaneasDelMismoCandidatoCreanUnSoloBorrador` (**pendiente de Docker**). |
| B3 | Baja | Memoria/CPU del limitador: cada petición recorría el mapa completo cuando había más de 10 000 claves, y un cliente nuevo creaba su clave aunque el cupo global ya estuviese agotado. | **Corregido**: el cupo global agotado se comprueba antes de crear la clave del visitante (las claves vivas quedan acotadas por la suma de cupos globales, y un cliente rechazado por su cupo sigue sin consumir el global); depuración como mucho una vez por segundo; tope duro de 50 000 claves de visitante (las globales se guardan siempre). Tests `elCupoGlobalAgotadoNoCreaClavesDeVisitantesNuevos` y `lasClavesDeVisitanteTienenUnTopeDuroYSeDepuranAlCaducar`. |
| I4 | Info | Fuentes con spam documentado y confianza ALTA. | **Mitigado en el código**: no se puede habilitar su ingesta mientras tengan «RIESGO» anotado (regla de la fase final) y, además, `puedePublicarseSolo` exige ahora que la fuente no tenga riesgo anotado. Test en `IngestaUnitariaTest`. Sigue recomendado bajar su confianza en el panel. |
| I7 | Info | DNS *rebinding* (I3): el `HttpClient` de Java vuelve a resolver el nombre al conectar y no permite fijar la IP validada sin romper SNI/TLS. | Sin cambio. El riesgo exige que un administrador registre un host cuyo DNS controle el atacante; el destino interno alcanzable sería la red Docker/LAN y la respuesta solo llega como candidatos. Mitigación de red recomendada abajo. |
| I8 | Info | El historial y la bandeja muestran el usuario de acceso del administrador (`iniciadaPor`/`origenDetalle` = `admin:<usuario>`, `revisadoPor`) y el nombre de la credencial de n8n. | Aceptado: solo en `/api/admin/**`; ningún DTO expone tokens ni huellas (revisados `FuenteAdminDto`, `EjecucionDto`, `CandidatoDto`, `CredencialDto`, `ResultadoMasivoDto`). |
| — | — | Revisado sin hallazgos: operaciones masivas (validación por elemento, tope de 100/25 ids, auditoría por elemento, la aprobación masiva solo crea borradores y exige `confirmacion=true` en el backend); filtros nuevos con valores en lista blanca y JPQL/SQL parametrizado (la consulta nativa con ventana solo recibe ids y un entero); patrón LIKE sin comodines del usuario; V18 aditiva (columnas nulas, CHECK, FK e índices); clasificador sin expresiones regulares con retroceso explosivo y con entradas acotadas; `FormularioAdmin.tsx` (POST a la acción de servidor antes de hidratar, confirmación obligatoria deshabilitada sin JavaScript); `api-admin.ts` (token solo en servidor, `no-store`, 401/403 traducidos); CSV con fórmulas neutralizadas. | — |

Pendientes que siguen abiertos: I1 (argumentos ligados de acciones sin validar en tiempo de ejecución), I2 (CSP con nonce), I5
(credenciales de ingesta sin caducidad: rotación manual mensual), I6 (rutas de administración expuestas: propuesta abajo).

### Cambios propuestos en el `Caddyfile` (no aplicados: fichero del propietario)

Bloque de la API, sustituyendo al actual:

```caddy
api.proximolar.es {
    log {
        output stdout
        # F1: nunca registrar el secreto compartido ni la IP del visitante que reenvía el frontend.
        format filter {
            wrap json
            fields {
                request>headers>X-Frontend-Token delete
                request>headers>X-Cliente-Ip delete
            }
        }
    }

    # I6: el panel (red interna, API_URL=http://backend:8080/api) y n8n no necesitan estas rutas desde Internet.
    @privado path /api/admin /api/admin/* /api/ingesta /api/ingesta/*
    respond @privado 404

    # Fotos (2 × 5 MB) y formularios: nada legítimo supera este tamaño.
    request_body {
        max_size 12MB
    }

    reverse_proxy backend:8080
}
```

Si el panel se sirve con Caddy (servicio de `compose.yml` llamado aquí `proximolar-panel`; ajusta nombre, puerto y redes):

```caddy
panel.proximolar.es {
    # Solo LAN y Tailscale (ajusta a tus redes). No incluyas 172.16.0.0/12: es la red de Docker.
    @fuera not remote_ip 192.168.1.0/24 100.64.0.0/10
    respond @fuera 404

    request_body {
        max_size 16MB
    }

    reverse_proxy proximolar-panel:3000 {
        # F2/B2: la IP del visitante la fija Caddy; la que envíe el cliente se sobrescribe. El panel lee primero
        # X-Forwarded-For: no declares trusted_proxies en este bloque (con ellos, el primer valor lo elegiría el cliente).
        header_up X-Forwarded-For {remote_host}
        header_up X-Real-IP {remote_host}
    }
}
```

Comprobaciones tras aplicarlo: `caddy validate --config /etc/caddy/Caddyfile`; en `docker logs proximolar-caddy`, una petición
de medición desde la web pública **no** debe contener `X-Frontend-Token` (si el nombre de campo aparece con otra capitalización,
ajusta la ruta del filtro a la que muestre el registro); `curl -i https://api.proximolar.es/api/admin/sesion` → 404;
`curl -i https://api.proximolar.es/api/comercios` → 200; y que `remote_ip` del registro muestre IP públicas reales. Si muestra
la puerta de enlace de Docker (172.x), el NAT de Docker oculta la IP de origen: la restricción `remote_ip` y los límites por
origen dejan de distinguir clientes y hay que corregirlo antes de confiar en ellos. El certificado del panel se emite igualmente
(Caddy resuelve el reto ACME antes de las rutas); con un nombre solo interno usa `tls internal`. El panel debe servirse por HTTPS:
la cookie `__Host-` exige `Secure` y no se guarda por HTTP con `NODE_ENV=production`.

Si n8n no está en la red `proximolar` de `compose.yml`, conéctalo a ella (o a una red compartida con el backend) antes de cerrar
`/api/ingesta` en Caddy; si no, la automatización dejará de llegar.

### Otras recomendaciones operativas

- **Rotación** de `SOLICITUDES_TOKEN_FRONTEND` tras aplicar F1 (mismo valor en backend, Vercel y panel; reinicio de los tres).
- **Red (I7)**: si el host lo permite, impide que el contenedor del backend abra conexiones a la LAN `192.168.1.0/24`
  (regla en la cadena `DOCKER-USER`); la ingesta solo necesita salir a Internet y a PostgreSQL.
- **Copias**: el volcado contiene hashes de contraseñas, huellas de sesiones y de credenciales y datos de contacto de las
  propuestas. Créalo con `umask 077`, cífralo antes de sacarlo del servidor (p. ej. `age` o `gpg`) y conserva el procedimiento
  de `DESPLIEGUE.md` §2 y §6 (copia antes de cada despliegue, restauración ensayada cada trimestre, nunca `flyway repair`).
  V18 es aditiva: la versión anterior arranca contra el esquema V18 (columnas nuevas ignoradas por `ddl-auto=validate`), así
  que la vuelta atrás de código no exige restaurar.
- `backend/Dockerfile`: ejecutar como usuario no root (`USER 10001`, con permisos sobre `/data/media`), sin cambios respecto a
  `DESPLIEGUE.md` §4.

### Verificación de esta revisión

- `LimiteSolicitudesFilterTest` (8/8), `IngestaUnitariaTest` (11/11), `ClasificacionCandidatosTest` (10/10),
  `AutenticacionServiceTest` (9/9), `AutorizacionApiFilterTest` (6/6), `RutaCanonicaFilterTest` (3/3), con Java 21 y sin red.
- Compilación de todos los tests, incluido el nuevo test de integración. **Pendiente**: `./mvnw verify` con Docker
  (`IngestaIntegrationTest`, en particular el de aprobaciones simultáneas, y la validación al arrancar de la consulta con bloqueo).
