# Descubrimiento y verificación de comercios

Actualizado el 2026-12-21.

## 1. Flujo

1. **Pistas**: `node scripts/descubrir-comercios.mjs [--municipio=<slug>] [--categoria=<categoria>] [--api=<url>]` consulta
   OpenStreetMap (Overpass, gratuito, ODbL) según `datos/descubrimiento-comercios.json` y escribe
   `datos/revision-comercios/descubrimiento-<municipio>-<fecha>.json`. Cada candidato se marca como `NUEVO` o `CONFLICTO`.
   Los ya publicados sin diferencias se omiten.
2. **Verificación humana**: cada pista necesita dos fuentes públicas concordantes en nombre y teléfono, o una fuente
   primaria fiable (web oficial). Sin evidencia, el dato va a `null`. `verificado=true` solo con web oficial u OSM
   comprobados (criterio de V8).
3. **Lote**: los negocios confirmados pasan a `datos/comercios-<municipio>-<tema>-<fecha>.json`. Lo no resuelto se queda
   en `datos/revision-comercios/` con lo que falta.
4. **Migración**: `node scripts/generar-migracion-comercios.mjs datos/<lote>.json backend/src/main/resources/db/migration/V<n>__<nombre>.sql`.
   El generador:
   - valida el lote;
   - rechaza posibles duplicados de otros lotes por nombre normalizado o teléfono;
   - genera SQL idempotente que no inserta un negocio si en el municipio ya existe uno con el mismo slug, nombre
     normalizado o teléfono, aunque esté en la papelera.

   La dirección compartida no bloquea el alta, porque en un local pueden convivir negocios distintos.

## 2. Garantías

- El descubrimiento nunca escribe en la base de datos, nunca publica y nunca borra. Las migraciones generadas solo
  insertan; no hay `UPDATE` ni `DELETE` de negocios.
- **Incremental**: cada cola conserva `primeraDeteccion` de las colas anteriores.
- **Límites de uso**: una consulta por municipio y categoría, en serie, con 15 s de pausa y reintentos con espera
  creciente ante 429/502/503/504. Hay un `User-Agent` propio, conforme a la política de uso de Overpass.
- No se usan APIs de pago, no se raspa Google Maps y no se copian fotos ni textos de terceros.
- **Ejecución semanal**: `scripts/descubrimiento-comercios.cron.ejemplo`. **No está activada**; la instala el propietario
  cuando lo apruebe.

## 3. Lote 2026-12-21: peluquerías, barberías y estética de El Molar (V32)

| Negocio | Dirección | Teléfono | Fuentes |
|---|---|---|---|
| Zebra Barber | C/ Ramón Gabriel (sin número confirmado) | 637840323 | santys.es/zebra-barber, JobToday |
| Peluquería de Caballeros Javier | Av. de España, 49 | 629607543 | Directorio municipal, santys.es, Fresha |
| Peluquería del Norte | C/ Paraíso Bajo, 3 | 631175317 | Directorio municipal, santys.es, barberias.com |
| Nuria Peluquería y Estética | C/ Gumersindo Ruiz, 14 | 918410771 | Directorio municipal, santys.es |
| Salón D'Patty | C/ Real, 13 | 675734733 | Directorio municipal, santys.es |
| Peluquería de Caballeros El Molar 43 | Av. de España, 70 | 635471351 | santys.es, barberias.com |
| Mayra Centeno Centro de Estética | C/ la Fuente, 7 | 642854080 | santys.es, Treatwell |
| Monails Esthetic | C/ Lobera, 2 | 681258761 | Directorio municipal, santys.es |

Los ocho tienen `verificado=false`: ninguno tiene web oficial ni nodo OSM comprobado. No se publican horarios porque solo
constan en agregadores. Los conflictos resueltos y los candidatos pendientes están en
`datos/revision-comercios/el-molar-belleza-2026-12.json`.

## 4. Fotos ilustrativas

La causa de la portada repetida era que `fotos-comercios.json` tenía una sola foto por tipo, así que `id % 1` siempre
elegía la misma. Ahora:

- Hay 4 fotos de peluquería, 4 de barbería y 3 de estética, todas de Wikimedia Commons con CC0, CC BY o CC BY-SA. Son
  WebP sin EXIF y tienen autor, licencia y fuente en el catálogo y en `/creditos-fotos`.
- `portadasDeLista` reparte las fotos dentro de cada lista para que no se repitan mientras haya variantes del tipo.
  Agotadas las variantes, nunca coloca dos iguales seguidas. El reparto es determinista: el mismo orden da las mismas
  portadas en cada recarga.
- `RejillaComercios` aplica ese reparto en todas las rejillas de negocios.
- «Peluquería de caballeros» usa las fotos de barbería.
