# PROXIMOLAR — Progreso

Última actualización: 2026-12-10 · Rama: `mejora-proximolar-claude` · **Fase 2 completada en el workspace. Pendiente: `./mvnw verify` con Docker en tu host, revisión y despliegue por el propietario.**

## Contexto verificado

- Frontend Next.js 16 en Vercel (proximolar.es). Backend Spring Boot + PostgreSQL detrás de Caddy (api.proximolar.es).
- Este workspace no es producción: no tiene Docker ni base de datos. Se intentó levantar un PostgreSQL embebido para validar migraciones, pero **el control de permisos lo denegó**, y no se ha sorteado. No se ha desplegado nada ni se ha tocado ningún servicio, ni producción, ni el homelab.
- Los ficheros no versionados preexistentes (`Caddyfile`, `compose.yml`, `backend/Dockerfile`, el borrado de `frontend/.env.example`, `PROMPT_*.md`) **no se han modificado ni versionado**.

## Commits locales (sin push)

| Commit | Contenido |
|---|---|
| a53261b | Lockfile sincronizado (`npm ci` funciona) |
| 92231f6 | V5 recuperada (idéntica a producción) + V6 horario BM + test |
| cc2608b | SEO y UX de fichas, codificación corregida |
| 7dd5fba | Auditoría, imágenes y estrategia (fase 1) |
| 2d2614d | Límite de solicitudes (por visitante, origen y global) |
| bdabf31 | V7 procedencia de imágenes, V8 +69 negocios, V9 primera foto y candidatas, generador de importación |
| 9649ef3 | Frontend: fotos con atribución, 12 ilustraciones, landings nuevas, redirección canónica, analítica preparada |
| (este) | Documentación de fase 2 y enlaces útiles en la guía |

## Fase 2: tareas completadas

1. **Directorio ampliado de 12 a 81 negocios reales** (`datos/comercios-el-molar-2026-12.json` → V8).
   - Origen: los 238 registros del directorio municipal. Se excluyen personas físicas, servicios públicos, código postal ajeno, entidades cerradas o dudosas, juego y asociaciones.
   - Cada negocio exige una segunda fuente independiente: web oficial activa que menciona El Molar, nodo OSM coincidente o reseña fechada en 2026.
   - 58 de los 69 nuevos tienen `verificado=true` (web oficial u OSM). Los otros 11 quedan con `false`.
   - No se ha inventado ningún dato. Las descripciones son neutras y se basan en la actividad declarada.
2. **Importación validada e idempotente:** `scripts/generar-migracion-comercios.mjs`. Valida slugs, categorías, teléfonos, URL, fuentes y horarios, y no sobrescribe migraciones existentes.
3. **Procedencia de imágenes (V7):** columnas de licencia, autor, permiso, checksum y si la foto muestra el local; tabla interna `candidato_imagen`; restricción que impide fotos sin procedencia.
4. **Primera foto real con licencia:** Mesón Elcano, Commons, CC BY 3.0 ES, de archivo (2002), con atribución visible. Foto CC0 de la Plaza Mayor en la guía. 58 candidatas registradas sin publicar.
5. **12 ilustraciones de categoría** e iconos para Alojamiento y Mascotas. Landings `/el-molar/alojamiento` y `/el-molar/mascotas`, que se activan con 2 o más negocios.
6. **Límite de solicitudes** con cabeceras de proxy seguras: `X-Cliente-IP` solo se acepta con token, y X-Forwarded-For solo desde proxies privados. 4 tests unitarios.
7. **Canonical:** `/comercios/[slug]` redirige con 308 a `/{municipio}/comercios/{slug}`. El listado `/comercios` con filtros ya era `noindex`.
8. **Cloudflare Web Analytics** preparado y desactivado sin token. CSP y aviso de privacidad condicionados al token.
9. **Ficha:** servicios, coordenadas en JSON-LD, crédito de OpenStreetMap (ODbL) y solo fotos reales en `image`.
10. **Guía de El Molar:** enlaces útiles oficiales (farmacias de guardia del COFM, agenda municipal).
11. **Checksums Flyway V1–V9** calculados con la clase de Flyway 11.7.2, procedimiento de verificación, estrategia de recuperación y comandos de test: `docs/OPERACIONES.md`.

## Resultados de pruebas

- `npm ci`, `npm run lint`, `npm run typecheck`, `npm run build`: OK.
- Backend: `package -DskipTests` compila; `LimiteSolicitudesFilterTest`: 4/4 OK (JDK 21 temporal en el scratchpad).
- Generador: el lote real valida (69). Un lote erróneo de prueba se rechaza con 6 errores y sale con código 1.
- **No ejecutado:** `./mvnw verify` (necesita Docker). V7, V8 y V9 y los tests de integración **no se han ejecutado contra PostgreSQL**. Es obligatorio antes de desplegar.

## Problemas conocidos y avisos

- Mesón Elcano: una reseña de 11/2025 sugiere un posible cierre (sin confirmar). Comprobar en persona.
- «Taller Miguel» comparte teléfono con «Talleres Romero» del directorio municipal. Posible cambio de nombre; no se ha tocado.
- La portada de elmolar.org contiene spam (casino), y dedaloasesoria.com aloja ahora contenido de apuestas (excluido).
- El directorio municipal está desactualizado (aún lista Bankia). Por eso se exige una segunda fuente.
- El plan Hobby de Vercel no admite uso comercial: hay que tenerlo en cuenta antes de monetizar.

## Cobertura de imágenes

81 negocios: 1 con foto real con licencia, 80 con ilustración marcada y 58 candidatas pendientes de permiso. Detalle en `docs/IMAGENES.md`.

## Próximas acciones recomendadas

1. En tu host: `cd backend && ./mvnw verify`. Comparar `flyway_schema_history` de producción con la tabla de `docs/OPERACIONES.md`. Ensayar V6–V9 sobre una copia (`pg_dump`).
2. Definir `SOLICITUDES_TOKEN_FRONTEND` en el backend y en Vercel. Desplegar el backend antes que el frontend: el frontend tolera la API antigua.
3. Enviar el sitemap en GSC (pasará de unas 20 a unas 90 URLs).
4. Visitas para fotos y horarios: BM, El Puntito, Aerenisa, Café Plaza y Mesón Elcano (confirmar si sigue abierto).
5. Siguientes funcionalidades: página «Abierto ahora» (cuando haya 15 o más horarios), QR para escaparates, ampliar a San Agustín del Guadalix.
