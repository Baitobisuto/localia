# Cobertura de la agenda: diagnóstico de fuentes (2026-12-12)

Es una investigación hecha sin tocar producción. Comprobé cada fuente en su web oficial el 2026-12-12.

Para reproducir la ingesta usé un test temporal, que ya está borrado:
- tomaba los feeds reales descargados ese día y les aplicaba la clasificación y la política de publicación del backend actual;
- leía las páginas originales igual que producción;
- usaba la fecha del 12 de diciembre.

## Por qué solo aparece Bustarviejo

De las 35 fuentes registradas, 17 tienen la ingesta activada y 6 la publicación automática. La agenda de Bustarviejo es la
única fuente automática con eventos estructurados (The Events Calendar) y vigentes. El resto falla por una de estas causas:

| Causa | Fuentes afectadas | Efecto |
|---|---|---|
| Agenda oficial abandonada o vacía | El Molar (The Events Calendar: 0 futuros); Torrelaguna (web sin novedades desde mayo de 2025 y calendario vacío); San Agustín (agenda con «0 elementos»); Miraflores (The Events Calendar: 0) | 0 recibidos |
| Página sin datos legibles | VENTURADapp (aplicación JavaScript), Comunidad de Madrid, Federación de Atletismo de Madrid (sin JSON-LD) | 0 recibidos |
| Titular que «no parece una actividad» | Lozoyuela (3 eventos completos), Venturada (3), La Cabrera (2), Miraflores (1) | Quedan en REVISION_MANUAL aunque tengan fecha, hora y lugar con nombre propio |
| Lugar no detectado | Venturada «Programación Navidad» («la Plaza de Cotos de Monterrey se llenará…») | Sin lugar no se publica |
| Agenda iCagenda (Joomla) mal leída | Buitrago: la fecha del evento va en el `pubDate` del RSS y en la cabecera de la ficha, pero el extractor no la reconoce | 7 recibidos, 0 con fecha |
| Información solo en un cartel (imagen) | Rascafría (todas las entradas de diciembre), programa de Venturada | Sin texto: solo se pueden revisar a mano |
| Riesgo de seguridad | El Molar (la portada sigue enlazando a casinos `.co.ua` el 2026-12-12), Miraflores (RIESGO ALTO por spam) | Sin publicación automática; hay que revisarlas a mano |
| Fuente de otro municipio o de fuera del ámbito | Sierra Norte (El Atazar, Braojos), Venturada (Manzanares el Real) | FUERA_DE_AREA, como debe ser |

## Fuentes nuevas encontradas

- **La Cabrera, «Actividades y Eventos»:** `https://www.lacabrera.es/portfolio-types/actividades-y-eventos/feed/`
  - Es un RSS válido que solo trae eventos. La fuente registrada hoy (14) es el RSS general de noticias: avisos, plenos, licitaciones.
  - En la simulación, la política actual publicaría 3 eventos solos y dejaría el resto en revisión.
- **Buitrago, agenda iCagenda:** `https://www.buitrago.org/inicio/agenda?format=feed&type=rss` (ya registrada como fuente 25). Cada
  ficha trae la cabecera estructurada «miércoles, 16 de diciembre de 2026 17:00 Biblioteca».
- **Turismo de la Comunidad de Madrid:** el resumen de visitmadrid.es «Navidades 2026-2027 en los pueblos» sirve como señal (Miraflores).
  No se puede usar para publicar sin confirmarlo en la web municipal.
- **Sin novedades:**
  - Pedrezuela: su RSS da error 500, la API de WordPress da 401 y lo último publicado es de septiembre. Las páginas
    de Navidad que aparecen en los buscadores son de 2017, sin año visible; es justo lo que la política no debe publicar.
  - El Vellón: la web da 404 y el certificado no es válido.
  - Torrelaguna: la web está parada.

## Eventos reales de los próximos 30 días (comprobados en la fuente oficial)

| Fecha | Municipio | Evento | Lugar | Fuente | Con la política actual |
|---|---|---|---|---|---|
| 13 dic, 18:00 | Rascafría | La Gramola Navideña (villancicos) | Iglesia de San Andrés Apóstol | Cartel en rascafria.org | Revisión manual (cartel) |
| 13 dic, 12:00 | Miraflores | Carrera solidaria «I AM» | Salida en la Plaza de España | mirafloresdelasierra.es | Revisión manual (RIESGO) |
| 16 dic, 17:00 | Buitrago | Taller de Navidad y adornos navideños | Biblioteca | buitrago.org/inicio/agenda | Sin fecha (iCagenda) |
| 18 dic, 18:30 | Lozoyuela | Club de Lectura de Adultos | Centro de Lectura | lozoyuela.com | Revisión (programa de varias fechas) |
| 19 dic, 11:00 a 19:00 | Venturada | Navidad con sabor a pueblo: mercado de artesanos KM0 | Plaza Cotos de Monterrey | venturada.org | Revisión (lugar no detectado y titular) |
| 19 dic, 12:00 | Lozoyuela | Mercado Navideño de Artesanía | Casa de Cultura de Lozoyuela | lozoyuela.com | Revisión (titular) |
| 19 dic, 12:30 | Buitrago | Visita teatralizada «Las dos reinas de Castilla» | Buitrago del Lozoya | buitrago.org | Sin fecha (iCagenda) |
| 19 dic, 20:00 | La Cabrera | Concierto de Navidad con «Arte Facto» | Iglesia de la Inmaculada Concepción | lacabrera.es (feed nuevo) | Se publica solo |
| 19 dic, 20:00 | Rascafría | Certamen de Villancicos | Iglesia Parroquial de San Andrés Apóstol | Cartel en rascafria.org | Revisión manual (cartel) |
| 19 y 20 dic, 18:00 | **El Molar** | XVIII Belén Viviente | Bodegas de El Charcón | elmolar.org (RSS) | Cumple todo, pero la fuente no publica sola (dominio con spam): **aprobar en el panel** |
| 20 dic, 10:00 a 18:00 | La Cabrera | Mercabrera Navidad (mercado de artesanía) | C/ Luis Fernández Urosa | lacabrera.es (feed nuevo) | Revisión (titular) |
| 21 dic, 17:00 | Lozoyuela | Exhibición de Navidad de gimnasia rítmica | Polideportivo de Lozoyuela | lozoyuela.com | Revisión (titular) |
| 26 y 27 dic, 11:00 | La Cabrera | Exposición «Arte que nace del Color» | Salón de Actos del Ayuntamiento | lacabrera.es (feed nuevo) | Se publica solo |
| 2 ene, 19:00 | La Cabrera | Proyección de «La Peluquería no se cierra» | Salón de Actos del Ayuntamiento | lacabrera.es (feed nuevo) | Se publica solo |
| 5 ene, 18:00 | La Cabrera | Cabalgata de Reyes | Salida desde la plaza del Ayuntamiento (a las 15:00, visita a las residencias) | lacabrera.es (feed nuevo) | Revisión |
| 19 dic, 20 dic, 26 dic, 3 ene | Bustarviejo | Baile de Navidad, cuentacuentos, Electronic Play Ground, Coro de Navidad | | Agenda oficial | Ya publicados |

En Buitrago hay además un Belén Viviente los días 12, 13, 19 y 20 de diciembre, con las entradas agotadas, cine infantil y la San Silvestre.
Las fechas y lugares de esos eventos están en sus fichas y quedan para revisión.

## Propuestas, ordenadas por cobertura ganada y riesgo

1. **Sin cambiar código:**
   - Registrar el feed «Actividades y Eventos» de La Cabrera, verificado, con confianza ALTA y publicación automática.
   - Aprobar a mano en el panel el Belén Viviente de El Molar y los pendientes de la tabla anterior.
   - Bajar la frecuencia de las fuentes vacías (El Molar Events Calendar, Torrelaguna, San Agustín agenda, VENTURADapp) o desactivarlas.
2. **Corregir un riesgo, sin ampliar cobertura:** `lugarConNombrePropio` acepta el propio nombre del municipio
   («Miraflores de la Sierra (Madrid)») como lugar concreto. Habría que rechazar los lugares que sean solo el nombre de un municipio del ámbito.
3. **Extractor iCagenda para Buitrago:** leer la cabecera «día, DD de mes de AAAA HH:MM Lugar» de la ficha del
   propio dominio. Así esos eventos tendrían fecha y lugar estructurados y se aplicaría la política de siempre.
4. **Clasificación por el cuerpo del texto:** si el titular no lleva ninguna palabra de actividad, pero el texto tiene
   una sola fecha continua, hora y un lugar con nombre propio, y además una palabra de actividad (mercado, exhibición,
   concierto…), clasificarlo como PROXIMO_EVENTO.
   - La publicación automática seguiría exigiendo todas las condiciones actuales.
   - Recuperaría unos 5 eventos completos de Lozoyuela, La Cabrera y Venturada.
5. **Lugar como sujeto de la frase:** «la Plaza de X se llenará…» (Venturada).

No propongo leer carteles con OCR ni publicar desde portales de terceros: añadirían errores y dependencias que no hacen falta.
