# Cobertura y procedencia de imágenes

Revisión: 2026-12-10. Inventario: 12 negocios publicados (V3, V5) + 69 nuevos (V8) = **81 negocios reales**.

## Resumen

| Indicador | Valor |
|---|---|
| Negocios reales en el directorio (tras V8) | 81 |
| Con fotografía real con licencia o permiso | **1** (Mesón Elcano, foto de archivo CC BY 3.0 ES) |
| Con ilustración de categoría marcada como tal | 80 (100 % de cobertura visual) |
| Fuentes potenciales registradas en `candidato_imagen` (no publicadas) | 58 |
| Pendientes de permiso del titular | 80 |
| Con horario registrado | 6 (BM Urban + 5 de V8; DIA sin horario) |

Que una imagen esté disponible en internet no da derecho a reutilizarla. No se usan fotos de Google Maps, Street View, webs corporativas, redes sociales ni directorios de terceros. Tampoco se generan escaparates con IA. La búsqueda en Wikimedia Commons («El Molar», búsqueda por coordenadas) solo dio fotos libres de espacios públicos.

## Fotografías publicadas

| Uso | Fichero local | Origen | Autor | Licencia | Atribución | Checksum SHA-256 (1280 px) | Muestra el local |
|---|---|---|---|---|---|---|---|
| Ficha Mesón Elcano | `/images/comercios/meson-elcano-plaza-mayor-2002-{640,1280}.webp` | https://commons.wikimedia.org/wiki/File:Plaza_Mayor_de_El_Molar.jpg | Dirección General de Turismo, Comunidad de Madrid (2002-07-11) | CC BY 3.0 ES | Pie con autor y licencia enlazada; se indica que es de archivo | `dcd5f7de…b3fcc7` | Sí: rótulo bajo los soportales |
| Guía `/el-molar` | `/images/el-molar/plaza-mayor-ayuntamiento-2021-{640,1280}.webp` | https://commons.wikimedia.org/wiki/File:El_Molar_10.jpg | Zarateman (2021-07-22) | CC0 | No exigida; se cita igualmente | `702f16ac…8a5f98` | No (espacio público) |

El SHA-1 del original de Commons se comprobó contra la API (`c785a20c…`). Las imágenes se redimensionaron y se convirtieron a WebP sin metadatos EXIF.

**Aviso:** la foto del Mesón Elcano es de 2002, y una reseña de 11/2025 sugiere un posible cierre que no se ha confirmado. Si se confirma el cierre, desactiva la ficha con una migración compensatoria.

## Estructura de procedencia (V7)

`imagen_comercio` guarda: `fuente_url`, `sitio_fuente`, `autor`, `licencia`, `estado_permiso` (`ILUSTRACION`, `PROPIA`, `AUTORIZADA`, `LICENCIA_LIBRE`), `requisitos_atribucion`, `fecha_verificacion`, `checksum_sha256` y `muestra_establecimiento`. Una restricción impide guardar una imagen no ilustrativa sin fuente, autor, licencia y fecha. `candidato_imagen` registra fuentes potenciales con su estado (`PENDIENTE`, `SOLICITADO`, `AUTORIZADO`, `DENEGADO`, `DESCARTADO`); es interna y no se expone en la API. El frontend solo trata como foto real las imágenes con `estadoPermiso` distinto de `ILUSTRACION`. Solo esas entran en el JSON-LD.

## Placeholders

Hay una ilustración propia por cada una de las 12 categorías (`frontend/public/images/*.svg`), etiquetada «Ilustración» en las tarjetas y «Ilustración · Fotografía real pendiente» en las fichas, con `alt=""`.

## Registro por negocio

| Negocio | Slug | Estado | Fuente potencial | Acción |
|---|---|---|---|---|
| Aerenisa Salón de Belleza | aerenisa-salon-de-belleza | PENDIENTE_PERMISO | https://www.aerenisa.es/ — fotos «©Sebas Calle» | Pedir autorización al salón y al fotógrafo |
| Autorecambios Hernández S.L. | autorecambios-hernandez | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Farmacia Real | farmacia-real | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Mesón Elcano | meson-elcano | LICENCIA_LIBRE (archivo 2002) | **Foto publicada** (ver abajo) | Confirmar que sigue abierto; pedir foto actual |
| Restaurante El Puntito | restaurante-el-puntito | PENDIENTE_PERMISO | Facebook (sin licencia) | Prioridad SEO: contacto directo |
| Ferretería El Molar | ferreteria-el-molar | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular |
| Taller Ruedas | taller-ruedas | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular |
| Taller Miguel | taller-miguel | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular; revisar nombre (el teléfono coincide con «Talleres Romero» del directorio municipal) |
| Peluquería Roxy | peluqueria-roxy | PENDIENTE_PERMISO | https://peluqueria-roxy7.webnode.es/ (derechos reservados) | Pedir autorización |
| Peluquería Rocío | peluqueria-rocio | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular |
| Supermercado DIA El Molar | supermercado-dia-el-molar | PENDIENTE_PERMISO | dia.es (corporativa) | Pedir a la franquicia |
| BM Urban El Molar | bm-urban-el-molar | PENDIENTE_PERMISO | bmsupermercados.es (corporativa) | Prioridad SEO máxima: pedir a la tienda |
| Hostal Azul | hostal-azul | PENDIENTE_PERMISO | https://www.hostalazul.es | Revisar fotos de su web y pedir autorización |
| Hostal Landhaus | hostal-landhaus | PENDIENTE_PERMISO | https://www.hostallandhaus.es | Revisar fotos de su web y pedir autorización |
| La Posada de Lola | la-posada-de-lola | PENDIENTE_PERMISO | https://www.posadadelola.com | Revisar fotos de su web y pedir autorización |
| Academy Centro de Enseñanza | academy-centro-de-ensenanza | PENDIENTE_PERMISO | https://www.centroacademy.com/ | Revisar fotos de su web y pedir autorización |
| Autoescuela El Chaparral | autoescuela-el-chaparral | PENDIENTE_PERMISO | https://autoescuelachaparral.es/ | Revisar fotos de su web y pedir autorización |
| Escuela Infantil Con Tus Manitas | escuela-infantil-con-tus-manitas | PENDIENTE_PERMISO | https://www.escuelainfantilcontusmanitas.com | Revisar fotos de su web y pedir autorización |
| Escuela Infantil la casita de Muriel | escuela-infantil-la-casita-de-muriel | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Escuela Infantil Santa Cecilia | escuela-infantil-santa-cecilia | PENDIENTE_PERMISO | https://escuelainfantil-santacecilia.com | Revisar fotos de su web y pedir autorización |
| Cerrajería Oñoro | cerrajeria-onoro | PENDIENTE_PERMISO | https://www.cerrajeriaonoro.com/ | Revisar fotos de su web y pedir autorización |
| Los Castaños Jardinería | los-castanos-jardineria | PENDIENTE_PERMISO | https://jardineria-loscastanos.com | Revisar fotos de su web y pedir autorización |
| Mafer | mafer | PENDIENTE_PERMISO | https://www.mafermat.es | Revisar fotos de su web y pedir autorización |
| Pinturas Isaval | pinturas-isaval | PENDIENTE_PERMISO | https://www.isaval.es/tiendas/isaval-el-molar | Revisar fotos de su web y pedir autorización |
| Piscina y Spa | piscina-y-spa | PENDIENTE_PERMISO | https://www.piscinayspa.com/es/ | Revisar fotos de su web y pedir autorización |
| Proner Electricidad | proner-electricidad | PENDIENTE_PERMISO | https://pronerelectricidad.com/ | Revisar fotos de su web y pedir autorización |
| PVC El Molar | pvc-el-molar | PENDIENTE_PERMISO | https://pvcmolar.es | Revisar fotos de su web y pedir autorización |
| SVM Materiales | svm-materiales | PENDIENTE_PERMISO | https://www.svmmateriales.com | Revisar fotos de su web y pedir autorización |
| TECVentana | tecventana | PENDIENTE_PERMISO | https://www.tecventana.com | Revisar fotos de su web y pedir autorización |
| Atika Inversiones Inmobiliaria | atika-inversiones-inmobiliaria | PENDIENTE_PERMISO | https://www.atikainversiones.com | Revisar fotos de su web y pedir autorización |
| Centro Clínico Veterinario Soraya Sebastián | centro-clinico-veterinario-soraya-sebastian | PENDIENTE_PERMISO | https://veterinariasorayasebastian.com | Revisar fotos de su web y pedir autorización |
| Durcan-Montelúa Escuela de Adiestramiento | durcan-montelua-escuela-de-adiestramiento | PENDIENTE_PERMISO | https://www.durcanmontelua.com/ | Revisar fotos de su web y pedir autorización |
| Residencia Canina Jasmi | residencia-canina-jasmi | PENDIENTE_PERMISO | https://www.jasmi.es/ | Revisar fotos de su web y pedir autorización |
| Cristalbox El Molar | cristalbox-el-molar | PENDIENTE_PERMISO | https://www.cristalbox.es/ | Revisar fotos de su web y pedir autorización |
| Estación de Servicio Repsol A-1 km 41 | estacion-de-servicio-repsol-a-1-km-41 | PENDIENTE_PERMISO | https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/a-1-41/ | Revisar fotos de su web y pedir autorización |
| Estación de Servicio Repsol N-I km 40,2 | estacion-de-servicio-repsol-n-i-km-40-2 | PENDIENTE_PERMISO | https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/cr-n-1-402/ | Revisar fotos de su web y pedir autorización |
| Lázaro Martín Toyota | lazaro-martin-toyota | PENDIENTE_PERMISO | https://lazaromartin.toyota.es/ | Revisar fotos de su web y pedir autorización |
| Motos & Cars | motos-cars | PENDIENTE_PERMISO | https://www.motos-cars.com | Revisar fotos de su web y pedir autorización |
| Power Regeneration | power-regeneration | PENDIENTE_PERMISO | https://powerregeneration.es/ | Revisar fotos de su web y pedir autorización |
| Talleres Fran | talleres-fran | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Talleres M. Sato | talleres-m-sato | PENDIENTE_PERMISO | https://www.msato.es | Revisar fotos de su web y pedir autorización |
| Centro Hípico La Dehesilla | centro-hipico-la-dehesilla | PENDIENTE_PERMISO | https://fincaladehesillamadrid.com | Revisar fotos de su web y pedir autorización |
| Escuela de Vuelo en Ultraligeros | escuela-de-vuelo-en-ultraligeros | PENDIENTE_PERMISO | https://www.aterriza.org/loring-el-molar-esc/ | Revisar fotos de su web y pedir autorización |
| Granja Escuela Once Olivos | granja-escuela-once-olivos | PENDIENTE_PERMISO | https://www.granjaescuelaonceolivos.com | Revisar fotos de su web y pedir autorización |
| Molar Gym | molar-gym | PENDIENTE_PERMISO | https://www.molargym.es | Revisar fotos de su web y pedir autorización |
| TRQM Rutas en Quad y Buggy Madrid | trqm-rutas-en-quad-y-buggy-madrid | PENDIENTE_PERMISO | https://www.rutasenquadmadrid.com | Revisar fotos de su web y pedir autorización |
| Asador El Molar | asador-el-molar | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Bar El Puerto | bar-el-puerto | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Bar Malibu | bar-malibu | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Bodega El Espada | bodega-el-espada | PENDIENTE_PERMISO | https://www.restaurantebodegaelespada.com | Revisar fotos de su web y pedir autorización |
| Bodega El Matador | bodega-el-matador | PENDIENTE_PERMISO | https://www.bodegaselmatador.com | Revisar fotos de su web y pedir autorización |
| Bodega El Tascón | bodega-el-tascon | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Bodega La Parra | bodega-la-parra | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Café Plaza | cafe-plaza | PENDIENTE_PERMISO | https://cafeplaza.eatbu.com/ | Revisar fotos de su web y pedir autorización |
| El Bodegón de Olivares | el-bodegon-de-olivares | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| El Patio de los Olivos | el-patio-de-los-olivos | PENDIENTE_PERMISO | https://www.elpatiodelosolivos.es | Revisar fotos de su web y pedir autorización |
| Finca Monteviejo | finca-monteviejo | PENDIENTE_PERMISO | https://www.fincamonteviejo.com/ | Revisar fotos de su web y pedir autorización |
| La Bodega del Picoteo | la-bodega-del-picoteo | PENDIENTE_PERMISO | https://la-bodega-del-picoteo.ueniweb.com/ | Revisar fotos de su web y pedir autorización |
| La Cueva de Krusty | la-cueva-de-krusty | PENDIENTE_PERMISO | https://la-cueva-de-krusty.eatbu.com/ | Revisar fotos de su web y pedir autorización |
| La Cueva del Lobo | la-cueva-del-lobo | PENDIENTE_PERMISO | https://www.lacuevadelobo.com | Revisar fotos de su web y pedir autorización |
| Las Nuevas Bruxas | las-nuevas-bruxas | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Mesón la Plazuela | meson-la-plazuela | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Normandie Ondarreta | normandie-ondarreta | PENDIENTE_PERMISO | https://ondarreta.es | Revisar fotos de su web y pedir autorización |
| Nostra Pizza | nostra-pizza | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Pizzería Toscana | pizzeria-toscana | PENDIENTE_PERMISO | https://pizzatoscana.es/ | Revisar fotos de su web y pedir autorización |
| Restaurante Las Cubas | restaurante-las-cubas | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Sidrería Paraíso Asturies | sidreria-paraiso-asturies | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Centro Psicotécnico COQ El Molar | centro-psicotecnico-coq-el-molar | PENDIENTE_PERMISO | https://www.certificados-medicos.com/el-molar/ | Revisar fotos de su web y pedir autorización |
| Farmacia El Molar | farmacia-el-molar | PENDIENTE_PERMISO | https://www.farmaciaelmolar.com/ | Revisar fotos de su web y pedir autorización |
| Molardent | molardent | PENDIENTE_PERMISO | https://www.molardent.eu/ | Revisar fotos de su web y pedir autorización |
| Residencia Isla de Kos | residencia-isla-de-kos | PENDIENTE_PERMISO | https://isladekos.com/ | Revisar fotos de su web y pedir autorización |
| Coprent | coprent | PENDIENTE_PERMISO | https://www.coprent.es/ | Revisar fotos de su web y pedir autorización |
| GonerStudio Creative Agency | gonerstudio-creative-agency | PENDIENTE_PERMISO | https://gonerstudio.com/ | Revisar fotos de su web y pedir autorización |
| Mapfre El Molar | mapfre-el-molar | PENDIENTE_PERMISO | https://www.mapfre.es/oficina/es_ES/el-molar/L6500/ | Revisar fotos de su web y pedir autorización |
| Taxis Norte | taxis-norte | PENDIENTE_PERMISO | https://www.taxisnorte.com/es | Revisar fotos de su web y pedir autorización |
| Viajes Zafiro Tours | viajes-zafiro-tours | PENDIENTE_PERMISO | https://booking.elmolar.zafirotours.es/ | Revisar fotos de su web y pedir autorización |
| Herbolario la Vid | herbolario-la-vid | PENDIENTE_PERMISO | https://www.herbolariolavid.com | Revisar fotos de su web y pedir autorización |
| La Frutería | la-fruteria | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Tinta Castiza | tinta-castiza | PENDIENTE_PERMISO | https://tintacastiza.com | Revisar fotos de su web y pedir autorización |
| Unide Market El Molar | unide-market-el-molar | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |
| Unide Supermercado C/ Murga | unide-supermercado-c-murga | PENDIENTE_PERMISO | Sin web oficial | Permiso del titular / foto propia |

## Proceso para conseguir fotos reales

1. Desde la ficha: «Enviar fotografías del negocio» (`/alta-comercio?ficha=…&motivo=fotos`). El formulario pide confirmar el derecho a ceder las fotos.
2. Visita presencial a los negocios con prioridad SEO (BM, El Puntito, Aerenisa, Café Plaza, Bodega El Espada) con un documento breve de cesión. Haz una foto propia de la fachada.
3. Convierte la foto a WebP en 640 y 1280 px (`<slug>-<n>-640.webp` y `-1280.webp`), calcula el SHA-256 y regístrala con una migración nueva: `estado_permiso` `PROPIA` o `AUTORIZADA`, autor, licencia («Cesión de uso a ProxiMolar»), `fuente_url` (enlace al documento interno o a la web del negocio) y fecha. Actualiza el candidato a `AUTORIZADO`.
