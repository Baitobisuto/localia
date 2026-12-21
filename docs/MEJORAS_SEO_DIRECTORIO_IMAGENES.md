# Mejoras SEO, directorio e imágenes (2026-12-21)

Cambios solo en el frontend. No se tocó la base de datos, el backend, las migraciones, el worktree `carreras-running`
ni producción. No hubo despliegue ni push.

## 1. SEO técnico

- **Indexación estable de la agenda.** Se eliminó `UMBRAL_INDEXACION_AGENDA`. `/agenda`, `/agenda/fin-de-semana`,
  `/agenda/gratis`, `/agenda/categoria/{slug}` y `/{municipio}/agenda` son siempre indexables. Su metadata ya no
  consulta eventos: solo valida que la categoría o el municipio existan, y si no existen da 404. Así el noindex no
  alterna según el número de planes.
- **Contenido útil sin planes.** Si una landing no tiene planes próximos, muestra:
  - un texto permanente municipal o general;
  - la sección «Celebrados recientemente», con planes reales terminados en los últimos 30 días (periodo `recientes`
    de la API);
  - las agendas de los pueblos cercanos;
  - los tipos de plan.

  No se inventan eventos.
- **Sitemap coherente.** `rutasPermanentesAgenda()` incluye las mismas landings que se marcan como indexables, más
  `/comercios` y `/pueblos` cuando hay pueblos publicados. Solo un 404 del backend deja el sitemap sin agenda; con un
  5xx responde con error, nunca con un sitemap parcial.
- **Canonical de `/comercios`.** Los parámetros de seguimiento (`o`, `utm_*`, `gclid`, `c`) conservan la canonical y
  la página sigue indexable. Solo `buscar`, `categoria`, `municipio` y `destacado` cuentan como filtro y llevan
  `noindex`.
- **Resiliencia y caché (T1).**
  - Como `force-dynamic` anula la caché de datos de Next (incluido `unstable_cache`), `lib/api.ts` usa una caché
    en memoria del proceso solo para lecturas públicas. Los datos se consideran frescos durante 60 s, y durante
    5 min en el caso de municipios y categorías.
  - Ante un 5xx o un fallo de red, sirve la última copia si tiene menos de 1 h.
  - No guarda errores ni 404. El panel admin (`api-admin.ts`) y lo autenticado siguen con `no-store`.
  - Sin copia, la portada (si fallan las 7 consultas), `/pueblos` y las landings responden 5xx, nunca 200 vacío.

## 2. Directorio: peluquerías y barberías

El criterio de `datos/comercios-el-molar-2026-12.json` exige el directorio municipal más una segunda fuente
independiente (web oficial, OSM o reseña de 2026). **No hay nuevos negocios verificados: 0.** Los candidatos quedan
pendientes de revisión humana y no se han publicado.

| Candidato | Directorio municipal (actualizado el 2021-08-25) | Segunda fuente / conflicto |
|---|---|---|
| Zebra Barber (Ramón Gabriel 26) | No figura | No encontrada; Ramón Gabriel 26 aparece como dirección de un supermercado |
| Barbería Hamed (Av. España 38) | No figura | Solo un agregador (Fresha): da Av. España 38 y también Av. España 49 con el teléfono de Peluquería Javier. Posible traspaso |
| Peluquería El Molar 43 / de caballeros (Av. España 70) | No figura | Agregadores contradictorios: Av. España 70 o C/ Paraíso Bajo |
| Mika Beauty Salon (Av. España 20) | No figura | No encontrada |
| Peluquería Javier | Av. España 46, local 2 | Sin segunda fuente admitida |
| Peluquería Plaza | No figura | No encontrada |
| Peluquería Del Norte | C/ Paraíso Bajo 2 | Un agregador dice nº 3 |
| Aerenisa | C/ Real 15 | Ya está en la BD |
| Roxy | Av. España 4 | El teléfono del directorio no coincide con el de la BD; un agregador coincide con la BD. Conviene revisarlo |
| Rocío | C/ Santa María 4 | Ya está en la BD |
| Salón D'Patty | C/ Ramón Gabriel 13 | Un agregador dice C/ Real 13 |
| Katy | Pl. Pedro Gabriel 5 | Sin segunda fuente |
| Gema | Av. España 62 | Sin segunda fuente |
| Nuria | C/ Gumersindo Ruiz 14 | Coincide con un agregador (no admitido) |
| Peluquería la Fuente, Monails, centro de estética en Av. España 68 | Figuran | Sin segunda fuente |

OpenStreetMap solo tiene una peluquería sin dirección. Los agregadores (Fresha y similares) no tienen fecha y no
cumplen el criterio. Para publicar cualquiera de estos negocios hace falta la web o red oficial del negocio, una
etiqueta en OSM o la confirmación del propio negocio, y darlo de alta desde el panel con `FUENTE_COMERCIO`.

**Posibles duplicados (sin fusionar, para revisar en `/admin/comercios/duplicados`):**
- Taller Miguel (`verificado=false`, C/ Tejera Vieja 11) y Talleres Fran (misma dirección; OSM confirma Talleres Fran).

Estos comparten dirección pero son negocios distintos y no se tocan: C/ Almirante Martell 1 (veterinaria y
Las Nuevas Bruxas) y Av. España 70.

## 3. Imágenes

Jerarquía de portada (`lib/imagenes-comercios.ts`):
1. Foto real autorizada desde el panel (`esFotoReal`).
2. Foto con licencia libre del tipo de negocio, con la etiqueta «Foto ilustrativa» y crédito.
3. Ilustración vectorial propia del tipo (`public/images/negocios/<tipo>.svg`, 1200×800, sin texto, logotipos ni
   personas).
4. Ilustración de la categoría.

El tipo se deduce de la subcategoría, después del nombre y por último de la categoría. Los negocios futuros reciben
portada automáticamente. Cuando hay varias fotos de un tipo, se reparten por id para variar.

- **18 fotos nuevas** de Wikimedia Commons (`src/lib/fotos-comercios.json`, consultadas el 2026-12-21), con
  licencias CC0, CC BY 2.0, CC BY-SA 3.0 y CC BY-SA 4.0. Autor, licencia y origen están en cada ficha y en
  `/creditos-fotos`.
- Se descartaron las fotos con personas identificables, rótulos o marcas, o la fachada de otro negocio.
- Se reutilizan dos fotos ya licenciadas de la agenda: `mercadillos-3` (frutería) y `gastronomia-2` (variedad en
  restaurantes).
- Los WebP son las miniaturas que genera el propio Wikimedia (`…/NNNpx-<archivo>.webp`), de 1280 px de ancho (960 px
  en las fotos verticales) y 500 px. Pesan menos de 500 KB y se sirven en local, sin hotlinks. En este entorno no se
  pudo ejecutar `sharp`; la ausencia de EXIF la comprueba `tests/fotos-comercios.test.mjs`.
- Las ilustrativas nunca se usan en el JSON-LD ni en `og:image`. El alt dice «Foto ilustrativa (…); no muestra este
  establecimiento».
- No hay ningún servicio de generación de imágenes IA disponible ni autorizado, así que no se ha generado ninguna
  imagen con IA.
- Tipos que siguen con ilustración propia por falta de una foto libre adecuada: gasolinera, mascotas, ocio, jardinería,
  carnicería, ropa, transporte y residencia.

## 4. Rollback

```
git checkout -- frontend/src frontend/tests
rm -rf frontend/public/images/negocios frontend/public/fotos/comercios \
  frontend/src/lib/fotos-comercios.json frontend/src/lib/imagenes-comercios.ts frontend/tests/fotos-comercios.test.mjs
```

No hay migraciones ni cambios de datos, así que no hace falta restaurar una copia de seguridad.

## 5. Validación técnica posterior

- TypeScript: correcto.
- ESLint: correcto.
- Build de Next.js: correcto.
- 36 archivos WebP revisados.
- 16 archivos reprocesados con sharp para eliminar metadatos.
- 20 archivos no necesitaron modificaciones.
- Se mantienen los créditos y las licencias de origen.
- Restaurado next-env.d.ts tras la compilación.
- Tests automatizados: 46 correctos, 0 fallidos.
- Pendiente revisión visual y despliegue.
- Pendiente ampliación del directorio comercial.
