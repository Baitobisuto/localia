# Lista de control de fotografías (diciembre de 2026)

Archivo completo y ordenable: [`datos/fotos-checklist.csv`](../datos/fotos-checklist.csv). Incluye los 81 negocios reales con:
- prioridad;
- dirección y teléfono;
- foto actual;
- fuente candidata;
- autor y licencia observados;
- estado del permiso;
- acción siguiente;
- enlace de envío.

Situación de partida:
- **80 de 81** negocios usan ilustración. La única foto real es la de Mesón Elcano, una foto de archivo de 2002 con licencia CC BY 3.0 ES, marcada en la web como «Fotografía histórica · 2002» (columna `imagen_comercio.fecha_captura`, migración V10).
- **58** negocios tienen una fuente candidata localizada (tabla `candidato_imagen`, V9). Su estado es `PENDIENTE`: **ninguna** tiene licencia que permita reutilizarla, así que no se publica.
- **23** negocios no tienen fuente localizada (`SIN_FUENTE`).
- Revisión de Wikimedia Commons del 10/12/2026 (búsqueda «"El Molar" Madrid», unos 60 ficheros): son mapas, la iglesia, el Ayuntamiento, calles y la Plaza Mayor (ya usada en la guía).
  - La única fachada comercial con licencia libre es `File:El_Molar_11.jpg` (Zarateman, 22/07/2021, CC0), que muestra la «Floristería Seby» en los soportales de la Plaza Mayor.
  - Ese negocio **no está** en el directorio y no se ha encontrado ninguna fuente pública actual que confirme que sigue en activo, así que no se añade.
  - Si se verifica en el futuro con fuente, esa foto se puede usar como foto de 2021.
- La API de Openverse no devolvió resultados utilizables en esa consulta.

## Prioridad 1

| Negocio | Dirección | Teléfono | Fuente candidata | Licencia observada | Acción |
|---|---|---|---|---|---|
| BM Urban El Molar | Av. de España, 66 | 910 772 891 | bmsupermercados.es (ficha de tienda) | Web corporativa sin licencia | Pedir foto de fachada a la tienda o a BM, o hacerla desde la vía pública con permiso |
| Restaurante El Puntito | C/ la Salud, 1 | 918 412 086 | Facebook del restaurante | Red social: sin licencia | Pedir fotos propias al restaurante |
| Aerenisa Salón de Belleza | C/ Real, 15 | 918 411 836 | aerenisa.es (fotos de Sebas Calle según metadatos) | © derechos reservados | Autorización del salón **y** del fotógrafo |
| Café Plaza | C/ Real, 4 | 910 699 547 | cafeplaza.eatbu.com | Sin licencia comprobada | Pedir fotos propias al café |
| Mesón Elcano | Pl. Mayor, 5 | 918 440 333 | Solo existe la foto histórica de 2002 (Commons) | CC BY 3.0 ES | Sigue activo según reseñas de mayo a julio de 2026 (fuente en V10). Pedir una foto actual y conservar la de 2002 solo como histórica |

Después vienen los de **prioridad 2** (restauración, tiendas y salud, con más búsquedas locales) y los de **prioridad 3** (el resto).

## Cómo conseguir y publicar una foto

1. **Contacto.** Lo hace el responsable del proyecto, no un sistema automático: se escribe o se llama al negocio y se le da el enlace de la columna `enlace_envio` (`/alta-comercio?ficha=<slug>&motivo=fotos`). El formulario:
   - rellena los datos de la ficha;
   - pide un enlace https de descarga y la autoría;
   - exige dos confirmaciones: derechos de publicación, y que no aparezcan personas identificables ni datos personales.
   Todo llega como solicitud revisable. No se suben ficheros al servidor.
2. **Revisión.** Se descarga la foto y se comprueba lo siguiente: que no tenga marcas de agua, que no proceda de Google Maps ni de otras webs, y que no muestre personas ni matrículas. Se guarda la confirmación de derechos (correo o solicitud).
3. **Lote.** Se crea un lote JSON fuera del repositorio, con los datos personales del contacto fuera de Git, siguiendo este formato:
   ```json
   {"municipio":"el-molar","fechaRevision":"AAAA-MM-DD","imagenes":[{
     "slug":"bm-urban-el-molar","nombre":"bm-urban-fachada-2027","original":"/ruta/local/foto.jpg",
     "estadoPermiso":"AUTORIZADA","autor":"BM Supermercados","licencia":"Cesión de uso a ProxiMolar",
     "fuenteUrl":"https://www.bmsupermercados.es/tienda-14290.htm","sitioFuente":"bmsupermercados.es",
     "requisitosAtribucion":"Citar «Foto: BM Supermercados».","textoAlternativo":"Fachada del BM Urban de El Molar",
     "muestraEstablecimiento":true,"fechaCaptura":"AAAA-MM-DD","orden":0,
     "candidataUrl":"https://www.bmsupermercados.es/tienda-14290.htm"}]}
   ```
4. **Generación.** Ejecutar `node scripts/generar-migracion-imagenes.mjs lote.json backend/src/main/resources/db/migration/V<n>__fotos_<lote>.sql`. El script:
   - valida permiso, procedencia y nombres;
   - genera `frontend/public/images/comercios/<nombre>-{640,1280}.webp` sin metadatos EXIF ni GPS;
   - calcula el SHA-256 de la variante 1280;
   - escribe una migración idempotente: inserta la imagen si su URL no existe y pasa la candidata a `AUTORIZADO`.
   Nunca sobrescribe ficheros ni migraciones existentes.
5. **Comprobación.** Ejecutar `./mvnw verify` y `npm run build`, y revisar la ficha. Hay que actualizar `docs/IMAGENES.md` y esta lista (regenerar el CSV o cambiar la fila a mano).

Si un negocio deniega el permiso, la candidata pasa a `DENEGADO` en una migración nueva y la ficha conserva la ilustración.

## Ilustraciones de reserva

Mientras no haya foto, cada tarjeta muestra la ilustración de su categoría con:
- un tono propio, calculado de forma determinista a partir del slug;
- un monograma con las iniciales del negocio;
- la etiqueta visible «Ilustración».

Así, dos negocios de la misma categoría no se ven idénticos y nadie confunde el dibujo con una foto real.
