# Cobertura y procedencia de imágenes

Revisión: 2026-12-10. Fuente del inventario: API pública de producción (`/api/comercios`, 12 negocios reales activos, 0 demo).

## Resumen

| Indicador | Valor |
|---|---|
| Negocios registrados (reales, activos) | 12 |
| Con fotografía real verificada y con permiso | **0** |
| Con ilustración de categoría marcada como tal | 12 (100 % de cobertura visual) |
| Pendientes de permiso del titular | 12 |
| Con información incompleta | 12 sin horario salvo BM Urban (tras desplegar V6); DIA sin teléfono |

Ninguna fotografía se ha descargado ni publicado. Que una imagen esté disponible en internet no da derecho a reutilizarla. Google Maps, Street View, las webs corporativas y los directorios de terceros no conceden licencia de reutilización. Se ha descartado el uso de IA para generar escaparates.

## Placeholders implementados

- Restauración: `/images/restaurante.svg`. Belleza: `/images/belleza.svg`. Motor: `/images/taller.svg`. Resto: `/images/local.svg`. Son ilustraciones propias del proyecto.
- Tarjetas: etiqueta visible «Ilustración». Ficha: «Ilustración · Fotografía real pendiente», con `alt=""`, porque es decorativa y no describe el local.
- El JSON-LD `image` solo incluye imágenes registradas en `imagen_comercio`, así que nunca incluye ilustraciones.

## Registro por negocio

Estado de verificación de imagen: `PENDIENTE_PERMISO` en todos los casos. Las columnas autor/licencia/ruta local/alt quedan vacías mientras no haya imagen autorizada.

| ID | Negocio | Fuente potencial | Derechos observados | Acción necesaria |
|---|---|---|---|---|
| 1 | Aerenisa Salón de Belleza | https://www.aerenisa.es/ | Las fotos incluyen metadatos «©Sebas Calle». Copyright explícito. | Pedir al salón fotos propias o una autorización escrita del fotógrafo. |
| 2 | Autorecambios Hernández S.L. | Sin web oficial. Ficha de Páginas Amarillas. | Directorio de terceros, sin licencia. | Visita con permiso para fotografiar la fachada, o envío por el titular. |
| 3 | Farmacia Real | Sin web oficial. | Sin licencia. | Permiso del titular. Fotografiar la fachada desde la vía pública con su consentimiento. |
| 4 | Mesón Elcano | Sin web oficial. | Sin licencia. | Permiso del titular (es un buen candidato para foto de fachada en la Plaza Mayor). |
| 5 | Restaurante El Puntito | Sin web oficial (solo Google Maps). | Las fotos de Maps son de usuarios o de Google: no reutilizables. | Contacto directo. La consulta «restaurante el puntito» tiene 74 impresiones: prioridad alta. |
| 6 | Ferretería El Molar | Sin web oficial. | Sin licencia. | Permiso del titular. |
| 7 | Taller Ruedas | Sin web oficial. | Sin licencia. | Permiso del titular. |
| 8 | Taller Miguel | Sin web oficial. | Sin licencia. | Permiso del titular. |
| 9 | Peluquería Roxy | https://peluqueria-roxy7.webnode.es/ | No se declara licencia: todos los derechos reservados por defecto. | Pedir autorización para usar las fotos de su web o recibir fotos nuevas. |
| 10 | Peluquería Rocío | Sin web oficial (ficha en mispelus.com). | Directorio de terceros. | Permiso del titular. |
| 11 | Supermercado DIA El Molar | dia.es | Web corporativa (403 a herramientas automáticas), sin licencia. | Pedir a la franquicia o a DIA. Alternativa: foto propia de la fachada, tras consultarlo. |
| 12 | BM Urban El Molar | bmsupermercados.es | Web corporativa, sin licencia. | Pedir a la tienda o al departamento de comunicación de BM. La consulta «bm el molar» tiene 267 impresiones: prioridad máxima. |

## Proceso recomendado para conseguir fotos reales

1. La ficha ofrece «Enviar fotografías del negocio» (`/alta-comercio?ficha=…&motivo=fotos`). El formulario pide confirmar el derecho a ceder las fotos.
2. La vía más rápida y limpia: visitar los negocios con prioridad SEO (BM, El Puntito, Aerenisa, Mesón Elcano) con un documento breve de cesión (negocio, fotógrafo, uso en proximolar.es y redes, fecha, revocable). Hacer la foto propia de la fachada.
3. Guardar cada foto en `frontend/public/images/comercios/<slug>-1.webp` (1200 px de ancho, WebP con calidad ~80, menos de 200 KB) y registrarla en `imagen_comercio` con una migración nueva y un `texto_alternativo` descriptivo en español.
4. El esquema actual no guarda la procedencia de la imagen. Antes de la primera foto conviene una migración aditiva que añada a `imagen_comercio` las columnas `fuente_url`, `autor`, `licencia`, `fecha_verificacion` y `estado` (nulables). **Requiere aprobación**: es un cambio de esquema.
