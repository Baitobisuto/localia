# PROXIMOLAR — Progreso

Última actualización: 2026-12-10 · Rama: `mejora-proximolar-claude` · **Fase actual: 4 de 10 (calidad de fichas) completada. Pendiente de revisión y despliegue por el propietario.**

## Contexto verificado

- Frontend Next.js 16 en Vercel (proximolar.es). Backend Spring Boot + PostgreSQL detrás de Caddy (api.proximolar.es).
- Este workspace no es producción: no tiene Docker, Java ni acceso a la base de datos. No se ha desplegado nada ni tocado ningún servicio.
- Ficheros no versionados preexistentes (`Caddyfile`, `compose.yml`, `backend/Dockerfile`, el borrado de `frontend/.env.example`) **no se han modificado**. El Caddyfile incluye IAZUM: no se toca.

## Tareas completadas

1. Línea base: auditoría del repositorio, de la web pública (estado HTTP, robots, canonical y sitemap de las 23 URLs de GSC) y de la API (12 negocios).
2. **Bug crítico corregido:** texto con codificación rota visible en producción en `/alta-comercio` y `/publicidad` («vacÃ­os», «polÃ­tica»…), con BOM. También en un mensaje del backend.
3. **Deriva de migraciones corregida:** BM Urban y DIA estaban en producción mediante una `V5` que solo existe en la rama no fusionada `origin/feature/supermercados-el-molar-20261012`. Se ha traído el fichero idéntico (mismo checksum) a esta rama.
4. **V6:** horario oficial de BM Urban (09:00–22:00 todos los días, web oficial consultada el 2026-12-10). Actualiza `fecha_consulta` y `fecha_verificacion`. El horario de DIA no se añade (su web devuelve 403). Test de integración añadido.
5. SEO de fichas: título orientado a la intención («horario, teléfono y cómo llegar», sin repetir el municipio), descripción con dirección, horario y teléfono, y `hasMap` también en negocios sin enlace de Maps.
6. UX de fichas: botón «Cómo llegar» construido desde la dirección, teléfono legible, «Abierto ahora / Cerrado ahora» (solo con horario registrado, zona Europe/Madrid), aviso de festivos, preguntas frecuentes con datos reales, «Compartir por WhatsApp», «Más negocios en El Molar» (enlazado interno) y bloque «¿Es tu negocio?».
7. Propietarios: `/alta-comercio?ficha=<slug>&motivo=correccion|fotos|propiedad` rellena las observaciones (se valida el slug), sin cambios en el backend.
8. Cobertura visual del 100 %: ilustración por categoría, etiquetada «Ilustración» o «Fotografía real pendiente». Informe en `docs/IMAGENES.md`.
9. Investigación de mercado, competencia, monetización y expansión: `docs/ESTRATEGIA.md`.

## Ficheros modificados

- `frontend/src/components/FormularioSolicitud.tsx`: codificación y valores iniciales.
- `frontend/src/components/FichaComercio.tsx`, `TarjetaComercio.tsx`, `src/lib/enlaces.ts`, `src/lib/seo.ts`, `src/app/alta-comercio/page.tsx`, `src/app/globals.css`.
- `backend/.../service/ResendHttpClient.java`: codificación de un mensaje.
- `backend/src/main/resources/db/migration/V5__supermercados_confirmados_el_molar.sql`: traída de la rama feature, sin cambios.
- `backend/src/main/resources/db/migration/V6__horario_oficial_bm_urban.sql`: nueva.
- `backend/src/test/java/es/localia/plataforma/CatalogoIntegrationTest.java`: test de V5 y V6.
- Nuevos: `docs/IMAGENES.md`, `docs/ESTRATEGIA.md`, `PROXIMOLAR_PROGRESS.md`.

## Decisiones técnicas

- Sin dependencias nuevas, sin cambios de esquema y sin endpoints nuevos.
- El estado «abierto» se calcula en el servidor en cada petición (las fichas ya son dinámicas). No se infiere nada si falta el horario del día.
- Las preguntas frecuentes se muestran en HTML, sin schema `FAQPage` (Google lo limita a webs oficiales o de salud).
- Las ilustraciones nunca entran en el JSON-LD `image`.
- Se mantiene el noindex de las combinaciones de filtros: es intencionado.

## Resultados de pruebas

- `npm run lint`: OK. `npm run typecheck`: OK (se corrigió un error de tipos propio). `npm run build`: OK.
- Prueba en local (`next start` contra la API pública, solo GET): fichas 200 con título, descripción, preguntas, enlaces y `hasMap` correctos. El alta se prerrellena y se ignoran slugs inválidos.
- Lógica de apertura: 6 casos (antes/después de la franja, al cierre exacto, horario de verano, día sin datos y sin horarios): OK.
- **No ejecutado:** `./mvnw verify` (no hay Java ni Docker en este entorno). Hay que ejecutarlo antes de desplegar.
- **No hecho:** capturas responsive en navegador. Los nuevos estilos reutilizan clases existentes y usan flex-wrap.

## Problemas conocidos

- `frontend/package-lock.json` desincronizado (`npm ci` falla por picomatch). Era previo a esta rama y no se ha modificado.
- La portada de elmolar.org contiene un enlace de spam (casino), posible web comprometida. Lo citamos como fuente en subpáginas.
- Sin rate limiting en los POST de solicitudes (riesgo medio ya documentado en `docs/SEGURIDAD.md`).
- `/comercios` y `/el-molar/comercios` muestran prácticamente el mismo listado (contenido duplicado).
- Sin analítica. El plan Hobby de Vercel no permite uso comercial.

## Cobertura de imágenes

12/12 con ilustración marcada · 0/12 con foto real · 12/12 pendientes de permiso. Detalle en `docs/IMAGENES.md`.

## Próximas acciones recomendadas

1. Ejecutar `cd backend && ./mvnw verify` con Docker, revisar el diff y fusionar.
2. Desplegar el backend (Flyway aplicará V6; V5 ya debería estar en el historial de producción: comprobar `flyway_schema_history`) y el frontend.
3. En GSC: enviar el sitemap y solicitar indexación de las 7 URLs «descubiertas».
4. Visitas presenciales para fotos y horarios: BM, El Puntito, Aerenisa y Mesón Elcano.
5. Decisiones pendientes: ver la sección 15 del informe final.
