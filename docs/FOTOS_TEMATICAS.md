# Biblioteca local de fotografías

Fotografías reales con licencia libre, descargadas una sola vez de Wikimedia Commons (consulta: 2026-12-12), convertidas a WebP (1280 y 640 px de ancho, calidad 76/72, sin metadatos EXIF/GPS) y servidas desde `frontend/public/fotos/`. Nunca se enlazan imágenes externas (sin hotlinks) ni se usan servicios de pago.

## Reglas

- **Jerarquía de imagen de un plan** (`MediaEvento` en `TarjetaEvento.tsx`):
  1. **Imagen propia** alojada en ProxiMolar (`imagenUrl` bajo `/images/` o `MEDIA_URL_PUBLICA`). Aquí va el **cartel oficial** cuando su reutilización esté autorizada por el organizador. Se sube desde el panel con su `imagenCredito`. A 2026-12-12 ningún plan publicado tiene cartel con reutilización autorizada, así que todos usan el nivel 2.
  2. **Foto temática** de la biblioteca, elegida por `fotoTematicaEvento` (`src/lib/fotos.ts`) según palabras del título/resumen y, si no bastan, la categoría. Siempre lleva la etiqueta **«Foto ilustrativa»**. En la ficha se explica que no corresponde al plan y se dan autor, licencia y enlace al origen.
  3. **Ilustración propia** (`EscenaEvento`) solo como último recurso, cuando el plan no da pistas fiables.
- Las fotos ilustrativas **no** se incluyen en el JSON-LD `Event` ni en `og:image` (la tarjeta social sigue siendo la generada `/tarjeta.png`).
- Las fotos de **pueblos** sí muestran el lugar (cabecera de la agenda municipal y tarjetas de `/pueblos`).
- Solo licencias CC0, dominio público, CC BY y CC BY-SA (2.0–4.0). Se descartan las fotos marcadas en Commons con *personality rights* (personas identificables, sobre todo menores).
- Al ser CC BY-SA, las versiones WebP redimensionadas se distribuyen con la misma licencia. Atribución completa en la página pública `/creditos-fotos` (enlazada en el pie) y en cada ficha.
- Para añadir fotos: buscar en Commons, comprobar licencia y restricciones, convertir con `sharp` a `<id>-1280.webp` y `<id>-640.webp`, y añadir la entrada al JSON con autor, licencia, URL de licencia y página de origen. `tests/fotos.test.mjs` valida ficheros, formato, peso y procedencia.

## Foto elegida para cada plan publicado (2026-12-12)

| Plan | Foto |
|---|---|
| Carrera solidaria «I AM» (Miraflores de la Sierra) | carreras-populares → `carreras-populares-2` |
| La Gramola Navideña: concierto participativo de villancicos (Rascafría) | villancicos → `villancicos-1` |
| Taller de Navidad y adornos navideños (Buitrago del Lozoya) | actividades-infantiles → `actividades-infantiles-1` |
| Club de Lectura de Adultos (Lozoyuela-Navas-Sieteiglesias) | lectura → `lectura-1` |
| Navidad con sabor a pueblo: mercado de artesanos y productores KM 0 (Venturada) | mercadillos-navidenos → `mercadillos-navidenos-3` |
| Mercado Navideño de Artesanía (Lozoyuela-Navas-Sieteiglesias) | mercadillos-navidenos → `mercadillos-navidenos-2` |
| Visita teatralizada «Las dos reinas de Castilla» (Buitrago del Lozoya) | teatro → `teatro-2` |
| XVIII Belén Viviente (El Molar) | belenes-vivientes → `belenes-vivientes-1` |
| Baile de Navidad (Bustarviejo) | fiestas → `fiestas-2` |
| Concierto de Navidad con Arte Facto (La Cabrera) | villancicos → `villancicos-3` |
| Certamen de Villancicos (Rascafría) | villancicos → `villancicos-3` |
| Mercabrera Navidad (La Cabrera) | mercadillos-navidenos → `mercadillos-navidenos-1` |
| Cuentacuentos: Alicia descubre la Navidad (Bustarviejo) | actividades-infantiles → `actividades-infantiles-3` |
| Exhibición de Navidad de gimnasia rítmica (Lozoyuela-Navas-Sieteiglesias) | gimnasia → `gimnasia-2` |
| Exposición «Arte que nace del color», de Juan Fabián Guardado (La Cabrera) | exposiciones → `exposiciones-2` |
| Electronic Play Ground (Bustarviejo) | ilustración (sin pistas fiables) |
| Proyección de «La Peluquería no se cierra» (La Cabrera) | cine → `cine-3` |
| Coro de Navidad: Voces de la sierra (Bustarviejo) | villancicos → `villancicos-2` |
| Cabalgata de Reyes (La Cabrera) | cabalgata → `cabalgata-2` |

## Fotos temáticas (`src/lib/fotos-tematicas.json`)

| Id | Contenido | Autor | Licencia | Origen |
|---|---|---|---|---|
| `carreras-populares-1` | Corredores con dorsal en una carrera popular por una avenida | Universidad Pablo de Olavide from Sevilla, España | [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:V_Carrera_Popular_UPO_(32598157447).jpg) |
| `carreras-populares-2` | Salida multitudinaria de una carrera popular bajo el arco | Mark Hillary from São Paulo, Brazil | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Corrida_S%C3%A3o_Silvestre_2012.jpg) |
| `carreras-populares-3` | Corredores en una carrera popular bajo la lluvia | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Marta_Higueras_dio_el_pistoletazo_de_salida_a_La_San_Silvestre_Vallecana_02.jpg) |
| `conciertos-1` | Grupo de música folk tocando en un escenario iluminado | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Villa_de_Vallecas_se_llena_de_m%C3%BAsica_y_cantes_tradicionales_de_la_mano_de_Coetus_03.jpg) |
| `conciertos-2` | Público bailando delante del escenario en un concierto nocturno | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Villa_de_Vallecas_se_llena_de_m%C3%BAsica_y_cantes_tradicionales_de_la_mano_de_Coetus_04.jpg) |
| `conciertos-3` | Banda de música tocando al aire libre en una plaza | Horacio Cambeiro | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Banda_de_M%C3%BAsica_de_la_Polic%C3%ADa_de_Misiones_-_Concierto_en_la_Plaza_Col%C3%B3n_de_Jard%C3%ADn_Am%C3%A9rica_(1996).jpg) |
| `villancicos-1` | Coro cantando en un auditorio | Gerda Arendt | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:RMF_Tenebrae,_Kurhaus_Wiesbaden,_English_Christmas.jpg) |
| `villancicos-2` | Coro con jerséis rojos cantando villancicos en una escalinata | John Cummings | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:A_choir_of_Natural_History_Museum,_Science_Museum_and_Victoria_and_Albert_Museum_staff_members_sing_carols_in_the_central_hall_of_the_Natural_History_Museum_02.jpg) |
| `villancicos-3` | Coro cantando junto a un árbol de Navidad iluminado | Irish Defence Forces | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Christmas_Carol_Service_(4174105513).jpg) |
| `belenes-vivientes-1` | Belén viviente con vecinos disfrazados junto al portal en una plaza | Jan Beránek | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Nativity_play_in_Kada%C5%88_36.jpg) |
| `belenes-vivientes-2` | Escena del nacimiento representada por personas en un establo de madera | Jan Beránek | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Nativity_play_in_Kada%C5%88_42.jpg) |
| `mercadillos-navidenos-1` | Puestos de madera iluminados en un mercado navideño de noche | Dietmar Rabich | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:D%C3%BClmen,_Arkaden_an_der_M%C3%BCnsterstra%C3%9Fe,_Weihnachtsmarkt_--_2013_--_5374.jpg) |
| `mercadillos-navidenos-2` | Caseta de un mercadillo de Navidad con guirnaldas de luces | Dietmar Rabich | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:D%C3%BClmen,_Arkaden_an_der_M%C3%BCnsterstra%C3%9Fe,_Weihnachtsmarkt_--_2013_--_5379.jpg) |
| `mercadillos-navidenos-3` | Calle con puestos de un mercado navideño de artesanía | Daniel Capilla | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Christmas_Market_in_Parque_de_M%C3%A1laga.jpg) |
| `mercadillos-1` | Mercadillo al aire libre con puestos de ropa en una calle | Rodelar | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Mercado_semanal,_Astorga.jpg) |
| `mercadillos-2` | Puestos de un mercadillo semanal bajo toldos | Toni Hermoso Pulido from Barcelona, Catalonia | [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Mercadet_de_Bonavista,_Tarragona_-_20180617_-_1.jpeg) |
| `mercadillos-3` | Puesto de fruta de temporada en un mercado | Wilfredo Rodríguez (Wilfredor) | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Puesto_de_frutas_en_el_Mercado_Municipal_de_Sao_Paulo_01.jpg) |
| `teatro-1` | Actores en un escenario iluminado en tonos morados | Martín Vasco | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Ainecur_by_LaFamilia_at_Escenarios_del_Mundo_(19th_Ed)_-_Purple_stage.jpg) |
| `teatro-2` | Siluetas de actores sobre un fondo naranja en el escenario | Martín Vasco | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Painecur_by_LaFamilia_at_Escenarios_del_Mundo_(19th_Ed)_-_Silhouettes_on_orange.jpg) |
| `teatro-3` | Escena de una obra de teatro con actores alrededor de mesas | Martín Vasco | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Painecur_by_LaFamilia_at_Escenarios_del_Mundo_(19th_Ed)_-_Ensemble_at_tables.jpg) |
| `cine-1` | Público viendo una película en un cine de verano al aire libre | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:El_Madrid_popular_de_los_a%C3%B1os_20_en_una_sesi%C3%B3n_de_cine,_zarzuela_y_m%C3%BAsica_05.jpg) |
| `cine-2` | Gran pantalla de cine al aire libre con espectadores al atardecer | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Astronom%C3%ADa_y_cine_para_celebrar_el_D%C3%ADa_Internacional_del_Asteroide_04.jpg) |
| `cine-3` | Sesión de cine al aire libre de noche en un parque | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Astronom%C3%ADa_y_cine_para_celebrar_el_D%C3%ADa_Internacional_del_Asteroide_05.jpg) |
| `senderismo-1` | Dos senderistas por un camino entre prados de montaña | desconocido (dominio público) | [Public domain](https://creativecommons.org/publicdomain/mark/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Alta_via_meranese_2005-05.JPG) |
| `senderismo-2` | Señal de sendero entre pinos en la sierra de Guadarrama | Discasto | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Indicador_de_ruta_(2_de_mayo_de_2015,_parque_natural_Sierra_Norte_de_Guadarrama)_02.jpg) |
| `senderismo-3` | Rocas de granito de La Pedriza, en la sierra de Guadarrama | Miguel303xm | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:12_La_Pedriza_Anterior.JPG) |
| `fiestas-1` | Noria y atracciones de feria en unas fiestas | Barcex | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Madrid_-_Fiestas_de_San_Isidro_-_20070515-45.jpg) |
| `fiestas-2` | Vecinos vestidos de chulapos en las fiestas de San Isidro | Benjamín Núñez González | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Fiestas_de_San_Isidro,_Madrid,_2016_16.JPG) |
| `fiestas-3` | Pradera de fiestas iluminada al anochecer | Nicolas Vigier | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Fiestas_de_San_Isidro_-_34279097760.jpg) |
| `cabalgata-1` | Carroza de un rey mago en una cabalgata de Reyes | El Pantera | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Cabalgata_de_Reyes_Magos_2022-JErez-IMG_20220105_172451.jpg) |
| `cabalgata-2` | Rey mago saludando desde su carroza en la cabalgata | El Pantera | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Cabalgata_de_Reyes_Magos_2022-JErez-IMG_20220105_173734.jpg) |
| `cabalgata-3` | Carrozas de la cabalgata de Reyes entre el público | El Pantera | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Cabalgata_de_Reyes_Magos_2022-JErez-IMG_20220105_173809.jpg) |
| `gastronomia-1` | Cocineros preparando una paella gigante al aire libre | chatani from Tokyo, Japan | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Un_granito_por_Haiti.jpg) |
| `gastronomia-2` | Plato de cocido madrileño con garbanzos, verdura y embutido | Rubendene | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Cocido.jpg) |
| `gastronomia-3` | Taza de chocolate caliente con churros | Toni Kaarttinen from Espoo, Finland | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Chocolate_con_churros_en_Barcelona.jpg) |
| `actividades-infantiles-1` | Manos de niños recortando papel en un taller de manualidades | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:La_Navide%C3%B1a_mira_a_la_infancia_desde_las_propuestas_m%C3%A1s_internacionales_07.jpg) |
| `actividades-infantiles-2` | Niños haciendo manualidades en una mesa de taller | Max Kuznetsov (photographer), Inna Ismailova (producer) | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Reality_Fairytale_of_the_Horse_and_the_Deer_children_craft_workshop_at_folk_fair_in_Berendeyevo_2013.jpg) |
| `actividades-infantiles-3` | Espectáculo de títeres al aire libre con público infantil | Diario de Madrid | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Gigantes_y_cabezudos,_pasacalles_castizos,_m%C3%BAsica_y_talleres_culturales_para_ni%C3%B1os_y_ni%C3%B1as_en_el_d%C3%ADa_grande_de_San_Isidro_02.jpg) |
| `exposiciones-1` | Sala de exposición con cuadros iluminados en las paredes | Krzysztof Popławski | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Gallery_of_Polish_Painting_and_European_Decorative_Arts,_National_Museum_in_Kielce,_czerwiec_2025,_SOULinPIX_092.jpg) |
| `exposiciones-2` | Visitantes recorriendo una sala de exposiciones | Luciana Paparo | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Sala_de_exposici%C3%B3n_MACBA.jpg) |
| `exposiciones-3` | Personas mirando obras en una galería de arte | Luis Alvaz | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Sala_de_exposici%C3%B3n_del_Museo_Nacional_de_las_Culturas_04.jpg) |
| `lectura-1` | Reunión de un club de lectura en una biblioteca | MaraFergo | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Club_de_lectura.jpg) |
| `lectura-2` | Grupo de lectores conversando alrededor de una mesa en la biblioteca | MaraFergo | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Club_de_lectura_de_La_Camocha.jpg) |
| `lectura-3` | Mesa con libros en una sesión de lectura | Bloargzaz1 | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Club_de_lectura_para_adultos_Legazpiko_Udal_Liburutegia.jpg) |
| `gimnasia-2` | Ejercicio de gimnasia rítmica con cinta de colores | Republic of Korea | [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Incheon_AsianGames_Gymnastics_Rhythmic_26.jpg) |

## Fotos de pueblos (`src/lib/fotos-pueblos.json`)

| Id | Contenido | Autor | Licencia | Origen |
|---|---|---|---|---|
| `pueblo-el-molar` | Plaza de El Molar con terrazas | Zarateman | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:El_Molar_08.jpg) |
| `pueblo-san-agustin-del-guadalix` | Iglesia de San Agustín en San Agustín del Guadalix | Zarateman | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:San_Agustin_de_Guadalix_-_Iglesia_de_San_Agustin_05.jpg) |
| `pueblo-venturada` | Atalaya de Venturada entre encinas | Anita1000 | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Atalaya_de_Venturada_3.jpg) |
| `pueblo-la-cabrera` | Iglesia de La Cabrera | Dirección General de Turismo. Consejería de Economía e Innovación Tecnológica. Comunidad de Madrid | [CC BY 3.0 es](https://creativecommons.org/licenses/by/3.0/es/) | [Commons](https://commons.wikimedia.org/wiki/File:Iglesia_de_La_Cabrera.jpg) |
| `pueblo-bustarviejo` | Iglesia de la Inmaculada Concepción y casas de Bustarviejo | Dirección General de Turismo. Consejería de Economía e Innovación Tecnológica. Comunidad de Madrid | [CC BY 3.0 es](https://creativecommons.org/licenses/by/3.0/es/) | [Commons](https://commons.wikimedia.org/wiki/File:Vista_de_la_Iglesia_de_la_Inmaculada_Concepci%C3%B3n_de_Bustarviejo.jpg) |
| `pueblo-miraflores-de-la-sierra` | Fuente en una plaza de Miraflores de la Sierra | Dirección General de Turismo. Consejería de Economía e Innovación Tecnológica. Comunidad de Madrid | [CC BY 3.0 es](https://creativecommons.org/licenses/by/3.0/es/) | [Commons](https://commons.wikimedia.org/wiki/File:Fuente_en_Miraflores_de_la_Sierra.jpg) |
| `pueblo-lozoyuela` | Iglesia parroquial de Lozoyuela | Dirección General de Turismo. Consejería de Economía e Innovación Tecnológica. Comunidad de Madrid | [CC BY 3.0 es](https://creativecommons.org/licenses/by/3.0/es/) | [Commons](https://commons.wikimedia.org/wiki/File:Parroquia_en_Lozoyuela.jpg) |
| `pueblo-buitrago-del-lozoya` | Murallas de Buitrago del Lozoya junto al río | Carlos Delgado | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Buitrago_del_Lozoya_-_04.jpg) |
| `pueblo-rascafria` | Monasterio de El Paular, en Rascafría, desde el río Lozoya | Miguel303xm | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:El_Paular_desde_el_Lozoya.JPG) |
| `pueblo-pedrezuela` | Iglesia de San Miguel Arcángel de Pedrezuela | Dirección General de Turismo. Consejería de Economía e Innovación Tecnológica. Comunidad de Madrid | [CC BY 3.0 es](https://creativecommons.org/licenses/by/3.0/es/) | [Commons](https://commons.wikimedia.org/wiki/File:Parroquia_de_San_Miguel_Arc%C3%A1ngel_de_Pedrezuela.jpg) |
| `pueblo-el-vellon` | Vista nocturna de El Vellón con la sierra al fondo | Fred 801 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:El_Vell%C3%B3n_(_Madrid_)_(cropped).jpg) |
| `pueblo-torrelaguna` | Iglesia de Santa María Magdalena de Torrelaguna | Zarateman | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Torrelaguna_-_Iglesia_de_Santa_Mar%C3%ADa_Magdalena_07.jpg) |

## Fotos de carreras (`src/lib/fotos-carreras.json`, consulta: 2026-12-20)

Fotos ILUSTRATIVAS por disciplina para `/carreras` (ver `docs/CARRERAS.md` §11). Recortadas a 16:9 (`<id>-1280.webp` y
`<id>-640.webp`, calidad 76/72, sin EXIF) en `frontend/public/fotos/carreras/`; `carreras-trail-1` tiene además una
panorámica 21:9 (960, 1600 y 2400 px) para la cabecera. Se descargaron por la API de Commons con pausas y respetando sus
límites (429). Asfalto usa también `carreras-populares-1` y `carreras-populares-2`. Siempre con la etiqueta «Foto
ilustrativa»; nunca en el JSON-LD ni en `og:image`.

| Id | Contenido | Autor | Licencia | Origen |
|---|---|---|---|---|
| `carreras-trail-1` | Corredor de montaña en un sendero de alta montaña con cumbres nevadas y lagos al fondo | iamsch | [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Mountain_Race_(14221679748).jpg) |
| `carreras-trail-2` | Corredor de montaña avanzando por una cresta herbosa entre cumbres | Rollopack | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Mountain_Runner_on_Becca_d%27Aver.jpg) |
| `carreras-trail-3` | Corredor por un camino de montaña entre prados y muros de piedra | Martin Alvarez Espinar | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:La_Batallona_de_Somiedo.jpg) |
| `carreras-trail-4` | Corredor con dorsal en una ladera de montaña con valles al fondo | Robin McConnell | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Helvellyn_Trail_race.jpg) |
| `carreras-asfalto-1` | Zapatillas de un grupo de corredores sobre el asfalto durante una carrera | Josiah Mackenzie from San Francisco, USA | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Marathon_shoes.jpg) |
| `carreras-asfalto-2` | Corredores por una calle del centro de una ciudad durante una carrera en asfalto | Jonas Tisell | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Streets_of_Oslo_during_the_BMW_Oslo_Maraton.jpg) |
| `carreras-maraton-1` | Salida multitudinaria de un maratón por una avenida arbolada | Molowikico | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Marat%C3%B3n_Medell%C3%ADn_2019.jpg) |
| `carreras-maraton-2` | Cientos de corredores en la salida de un maratón bajo el arco | Jaan Künnap | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Tallinna_Maraton_2023_(019).jpg) |
| `carreras-maraton-3` | Corredores de un maratón saliendo de un túnel por una avenida | DemieK07 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Runners_exiting_a_road_tunnel_during_the_2024_Sofia_Marathon.jpg) |
| `carreras-nocturna-1` | Pelotón de una carrera nocturna bajo las farolas de una calle | Holger.Ellgaard | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Midnattsloppet_2009a.jpg) |
| `carreras-nocturna-2` | Corredores de una carrera nocturna por una calle iluminada | Holger.Ellgaard | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Midnattsloppet_2009.jpg) |
| `carreras-nocturna-3` | Corredores en una carrera urbana al anochecer | AleWi | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Midnattsloppet_2015_-_2.JPG) |
| `carreras-cross-1` | Dos corredores campo a través subiendo por una pradera junto a un bosque | Minnekon | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Haanja_triatlon_2023_c.jpg) |
| `carreras-obstaculos-1` | Corredores superando un muro de escalada en una carrera de obstáculos con montañas al fondo | Strandkind13 | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Kletterhindernis.jpg) |
| `carreras-obstaculos-2` | Corredores trepando por un obstáculo de neumáticos | Ally tg | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Commons](https://commons.wikimedia.org/wiki/File:True_Grit_Obstacles.jpg) |
| `carreras-obstaculos-3` | Corredores cruzando agua embarrada hacia un muro en una carrera de obstáculos | Capt. Monika Comeaux | [Public domain](https://creativecommons.org/publicdomain/mark/1.0/) | [Commons](https://commons.wikimedia.org/wiki/File:Modenr_warriors_participate_in_Spartan_Race_120519-A-UN001-003.jpg) |
