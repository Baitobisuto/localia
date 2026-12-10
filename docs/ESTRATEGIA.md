# Estrategia de ProxiMolar: SEO, crecimiento, monetización y expansión

Fecha: 2026-12-10. **[V]** marca un dato verificado con su fuente. **[S]** marca un supuesto. Ninguna cifra de ingresos es una promesa.

## 1. Diagnóstico de las URLs de Search Console

Comprobado con el user-agent de Googlebot contra producción el 2026-12-10:

| URL | Estado actual | Diagnóstico |
|---|---|---|
| `/comercios` | 200, `index`, canonical propio | El noindex que vio GSC es anterior al commit d95058d. Ya es indexable. Duplica en gran parte `/el-molar/comercios` (ver decisiones). |
| `/comercios?…categoria=salud`, `…hogar-y-reparaciones` (3 URLs) | 200, `noindex, follow` | Noindex **intencionado**: son combinaciones de filtros sin landing (salud y hogar tienen menos de 2 negocios). Se mantiene. Desaparecerán del informe con el tiempo. |
| `/el-molar/comercios`, `/el-molar/tiendas` | 200, `index`, en el sitemap | «Descubierta, no indexada» se debe a la baja autoridad del dominio nuevo y al contenido escaso, no a un error técnico. |
| 5 fichas (`autorecambios-hernandez`, `meson-elcano`, `peluqueria-rocio`, `supermercado-dia-el-molar`, `taller-miguel`) | 200, `index`, canonical correcto, en el sitemap | Lo mismo. Mejorado: preguntas frecuentes basadas en datos, enlaces internos entre fichas, título y descripción con dirección y teléfono. |

No hay errores 4xx/5xx, canonicals incorrectos ni bloqueos en robots.txt. El cuello de botella es el **CTR (0,1 % en posición ~8)** y la **autoridad**.

## 2. Estrategia SEO local

1. **CTR primero.** Los títulos de las fichas pasan de «BM Urban El Molar en El Molar» a «BM Urban El Molar: horario, teléfono y cómo llegar». La descripción incluye dirección, horario (si existe) y teléfono. Responde a la intención real («horario bm el molar»).
2. **Horarios verificados** de los negocios con impresiones: BM (hecho en V6), El Puntito, Aerenisa y Mesón Elcano. Solo con fuente oficial o confirmación del titular.
3. **Autoridad local legítima:** enlace desde el directorio del Ayuntamiento, asociaciones de comerciantes, medios locales y las webs de los propios negocios («Estamos en ProxiMolar», con QR). Nada de compra de enlaces.
4. **Contenido útil recurrente,** solo con fuentes fiables: agenda (elmolar.org/eventos), farmacias de guardia (enlazar al COFM, sin copiar turnos sin permiso) y teléfonos de emergencia municipales.
5. **Google Business Profile:** no se compite con él. Se complementa y se ofrece como servicio.

## 3. Competencia

| Competidor | Fortaleza | Debilidad / oportunidad |
|---|---|---|
| Directorio municipal (elmolar.org) [V], unas 235 fichas | Autoridad institucional | Sin buscador, mapa, horarios ni fotos. Datos sucios. **Su portada contiene un enlace de spam a un casino**: web posiblemente comprometida. |
| Páginas Amarillas / QDQ [V] | Autoridad SEO nacional | Fichas genéricas, sin contenido local. |
| Google Maps / GBP | Domina el local pack | No cuenta la vida local ni da contexto. |
| Grupos de Facebook vecinales [S] | Comunidad activa | Información efímera, no buscable. Canal de difusión, no rival. |

Referentes de monetización: mallorca.com (freemium a 0 / 9,90 / 29,90 €/mes) [V], Patch.com (EE. UU.) [V].

## 4. Monetización

Activos que un negocio local pagaría de verdad [S]: aparecer bien en Google para su nombre, fotos profesionales, ficha completa y actualizada, «destacado» en su categoría, y servicios (web sencilla, gestión de la ficha de Google, carta QR).

Principios: el listado básico es siempre gratuito y verificado. Todo lo patrocinado se etiqueta como tal (el campo `destacado` ya existe, con la etiqueta «✦ Destacado»). No se activan pagos sin aprobación.

### Escenarios (todos [S], salvo los precios de referencia)

Actualización 2026-12-10: el inventario pasa de 12 a **81 negocios reales con fuente** (V8). Así, el escenario conservador tiene una base de captación de unos 80 negocios (antes, 12). Con una conversión prudente del 5–10 % [S], salen 4–8 fichas de pago en El Molar, en línea con el escenario conservador. Los escenarios no cambian de orden de magnitud: el límite sigue siendo el tamaño del municipio.

| Escenario | Supuestos | Ingreso mensual recurrente | Ingresos puntuales |
|---|---|---|---|
| Conservador (El Molar, 12 meses) | 10 fichas premium a 10 €, 1 patrocinio a 40 € | ~140 € | 2–3 webs/año a 600 € → ~1.500 €/año |
| Realista (4 municipios, 24 meses; unos 32.800 habitantes [V]) | 40 premium a 12 €, 4 patrocinios a 50 € | ~680 € | 1 web/mes a 600 € → ~600 €/mes |
| Optimista (8–10 municipios del norte de Madrid, 36 meses) | 150 premium a 15 €, 15 patrocinios a 60 € | ~3.150 € | Servicios ~1.500 €/mes |

- **Costes:** dominio ~1 €/mes; backend en el homelab (electricidad marginal); Resend en plan gratuito. **Ojo: el plan Hobby de Vercel no admite uso comercial.** Al monetizar haría falta Vercel Pro (~20 $/mes) o servir el frontend desde el homelab. Total estimado: 25–40 €/mes más tu tiempo.
- **Coste de adquisición:** sobre todo tiempo de visita presencial (1–2 h por negocio de pago) [S].
- **Punto de equilibrio:** 3–4 fichas premium cubren la infraestructura.
- **Objetivo de 5.000 €/mes:** **no es alcanzable solo con fichas en El Molar** (hay unos 250–400 negocios a pie de calle [S]). Solo es plausible combinando expansión regional (escenario optimista), servicios de mayor margen (webs y gestión de presencia digital) y patrocinios institucionales. Es un horizonte de 3 o más años, sin garantía.

## 5. Crecimiento: próximos 90 días

| Plazo | Acciones | Objetivo medible |
|---|---|---|
| 0–30 días | Desplegar esta rama. Pedir reindexación en GSC de las 7 URLs. Visitar BM, El Puntito, Aerenisa y Mesón Elcano (fotos, horario y autorización). Activar analítica sin cookies. | ≥ 4 fichas con foto real y horario. CTR > 1 %. ≥ 20 URLs indexadas. |
| 30–60 días | Añadir 20–30 negocios con fuente (directorio municipal + verificación). QR «Encuéntranos en ProxiMolar» para escaparates (con permiso). Publicar en grupos vecinales **manualmente** y con transparencia. | ≥ 35 negocios. ≥ 100 clics orgánicos/mes. ≥ 5 solicitudes de alta. |
| 60–90 días | Página «Abierto ahora», en cuanto haya ≥ 15 horarios verificados. Agenda local con fuente municipal (previo permiso). Ofrecer el primer «destacado» de pago (requiere aprobación). | ≥ 300 clics/mes. ≥ 1 negocio de pago. Tasa de retorno medible. |

Funcionalidades con más potencial recurrente [S]: «abierto ahora», farmacias de guardia (enlace oficial), agenda y fiestas, menús del día (enviados por los restaurantes) y empleo local. No se publica información sin fuente ni se automatiza la publicación en redes.

## 6. Expansión

La arquitectura ya es multimunicipio en datos (tabla `municipio`, rutas `/{municipio}/comercios/{slug}`, API filtrada). Las páginas editoriales siguen fijadas a `el-molar` (`seo-local.ts`, `[municipioSlug]/page.tsx`). Para expandir:

1. Generalizar `obtenerCatalogoLocal(municipioSlug)` y publicar un municipio solo si tiene **≥ 10 negocios reales con fuente**. Así se evitan páginas vacías.
2. Orden recomendado: San Agustín del Guadalix (13.947 hab. [V]), Pedrezuela (6.604 [V]) y El Vellón (2.273 [V]).
3. Revisar la marca: «ProxiMolar» limita fuera de El Molar. Se puede mantener el dominio y usar el subtítulo «Guía local del norte de Madrid», o valorar un dominio paraguas más adelante.

## 7. Analítica (pendiente de aprobación)

**Estado a 2026-12-10:** Cloudflare Web Analytics está **preparado y desactivado**. Se activa solo con definir `CLOUDFLARE_WEB_ANALYTICS_TOKEN` en Vercel (ver `docs/OPERACIONES.md`). Eso añade el beacon, amplía la CSP de observación y muestra el aviso en `/privacidad`. Sin token, no se carga nada.

Ahora mismo no hay analítica en el sitio; solo Search Console (meta de verificación configurable). Propuesta:

- **Cloudflare Web Analytics o Vercel Web Analytics:** sin cookies y con un impacto RGPD mínimo. Requiere un token o activarlo en el panel, y ampliar `script-src`/`connect-src` en la CSP.
- Eventos (clic en llamar, WhatsApp, cómo llegar, web): con GA4 habría que gestionar el consentimiento. Alternativa ligera: Plausible o Umami autoalojado en el homelab.
- KPIs: impresiones, clics, CTR y posición por consulta (GSC); visitas a fichas; clics de contacto/cómo llegar por ficha; solicitudes de alta; categorías más vistas.
