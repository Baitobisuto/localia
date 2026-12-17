# Cobertura deportiva: fuentes y pruebas verificadas (2026-12-17)

Consulta de solo lectura del 2026-12-17 (robots.txt, página servida y presencia de JSON-LD `Event`/`SportsEvent`, iCal, RSS
o API de The Events Calendar). Se reutiliza la ingesta existente: la estrategia `HTML` ya lee JSON-LD `SportsEvent`.

## Fuentes evaluadas

| Fuente | Resultado | Uso |
|---|---|---|
| Iberika Trail (iberikatrail.es, Enphorma) | Sin JSON-LD ni feed; el pie prohíbe reproducir contenidos sin permiso escrito | Revisión editorial con datos factuales y enlace (ya registrada en V16; V21 actualiza su evidencia) |
| GoTrail (gotrail.run, páginas por municipio) | `ItemList` con 12–17 `SportsEvent` por página; robots.txt permite la ruta; 29 pruebas distintas en 11 páginas | V21: 5 páginas nuevas (Rascafría, Buitrago, Miraflores, El Molar, El Boalo) además de la de Torrelaguna (V16). Ingesta semanal; agregador: **nunca** se publica solo |
| YouEvent | La portada no sirve contenido (188 bytes) | Ya registrada como MANUAL (V16). Enlaces de inscripción desde la ficha oficial |
| RockTheSport | Calendario cargado con JavaScript, sin eventos en el HTML | V21: MANUAL, solo como señal |
| Deporticket | HTTP 403 a clientes automáticos | V21: MANUAL, no se consulta de forma automatizada |
| Federación Madrileña de Montañismo (fmm.es) | Sin API de eventos ni JSON-LD `Event` | Ya registrada (V16) |
| Federación de Atletismo de Madrid | Sin JSON-LD `Event` ni iCal | Ya registrada (V16), revisión manual por temporada |
| Federación Madrileña de Orientación (femado.org) | WordPress sin API de eventos; RSS solo de noticias | V21: MANUAL |
| Federación Madrileña de Triatlón | Calendario sin datos estructurados | V21: MANUAL |
| ClubRunning | El dominio no respondió | No se registra |
| Comunidad de Madrid (`/agenda`) | 404 | No se registra |
| Agendas municipales ya registradas | RSS y API de The Events Calendar | Siguen aportando carreras, torneos y marchas (10 eventos de Deporte publicados el 2026-12-17) |

Total de fuentes registradas tras V21: 84 (75 + 9).

## Pruebas verificadas (`eventos-deportivos-2026-12.json`)

Calendario oficial 2026-2027 de Iberika Trail, comprobado en el reglamento, el programa y las áreas de salida de cada
edición. GoTrail coincide en la fecha de las 8 pruebas que lista.

| Fecha | Municipio | Prueba | Distancias |
|---|---|---|---|
| 2026-12-19 | Pedrezuela | Iberika Trail San Silvestre Pedrezuela | 9 km / 330 m+ y 22 km / 930 m+ |
| 2027-01-31 | Torrelaguna | Iberika Trail Torrelaguna | Fast Trail 4–8 km, 9 km / 300 m+, 25 km / 1.258 m+ y marcha |
| 2027-02-21 | Guadalix de la Sierra | Iberika Trail Guadalix de la Sierra | Fast Trail, 12,56 km / 195 m+, 28,2 km / 889 m+ y marcha |
| 2027-03-06 | El Boalo (Mataelpino) | Iberika Trail Mataelpino | Fast Trail, 8,5 km / 280 m+, 20 km / 1.300 m+ y marcha |
| 2027-04-18 | San Agustín del Guadalix | Iberika Trail San Agustín del Guadalix | 11 km / 400 m+ y 19 km / 850 m+ |
| 2027-05-30 | Lozoyuela | Iberika Trail Lozoyuela | 11 km / 400 m+, 25 km / 1.100 m+ y marcha |
| 2027-06-19 | Valdemanco | Iberika Trail Nocturna Valdemanco (no puntuable) | 11,4 km / 569 m+, 16,5 km / 959 m+ y marcha |
| 2027-10-24 | La Cabrera | Iberika Trail La Cabrera | 15,7 km / 685 m+ y 23,5 km / 1.500 m+ |
| 2027-11-20 | El Molar | Iberika Trail El Molar | Fast Trail 4–8 km; corta y larga sin distancia publicada |

Precios del circuito: Fast Trail 22 €, corta 24 €, larga 32 € y marcha 19 € (no federados en montaña, 3 € más) y 5 € más
desde el lunes de la tercera semana previa; más gastos de gestión. Pedrezuela ya está en el último plazo (29–40 €).
La edición 2027 de Pedrezuela aún no tiene página propia: no se publica.

## Reglas aplicadas

- Solo datos factuales (fecha, hora, distancias, desnivel, precio, lugar, organizador) con enlace al reglamento oficial y a
  su página de inscripción; ningún texto copiado.
- Sin año ni número de edición en el título: la deduplicación exige los mismos números en el título y la fecha distingue
  la edición. Así «Iberika Trail Torrelaguna» de GoTrail se reconoce como la misma prueba.
- Precio desconocido: null (nunca gratuito). Lugar no publicado o desactualizado (La Cabrera cita 2025): null; la ficha
  muestra el municipio.
- Publicación automática: las fuentes del grupo DEPORTES con datos estructurados tienen un horizonte de 365 días; lo leído
  del texto sigue limitado a 30 días. Los agregadores (confianza MEDIA) solo generan candidatos para revisión.
- Las fuentes comarcales o regionales comparan ahora sus candidatos con los eventos ya publicados del municipio que sugiere
  el clasificador: una carrera publicada por la revisión editorial no se repite cuando la trae GoTrail.
