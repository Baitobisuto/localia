# Modelo de negocio

El análisis de mercado, los escenarios y los referentes están en `ESTRATEGIA.md` §4 (todos los ingresos son supuestos, no
promesas). El plan de crecimiento sin monetización está en `CRECIMIENTO.md`. Este documento resume **qué permite hoy el producto**
y qué queda fuera.

## 1. Qué hay implementado (sin cobro)

- **Directorio gratuito**: aparecer es gratis y no depende de pagar. Los datos llevan fuente y fecha de consulta.
- **Campañas de promoción sin cobro** (`/admin/campanas`): el propietario coloca un negocio o un evento en la portada, la guía
  municipal, una categoría o la agenda, con ámbito, fechas, prioridad y pausa. Tres tipos, siempre etiquetados en público:
  - `EDITORIAL` → «Recomendado por ProxiMolar» (criterio propio).
  - `PROMOCION` → «Promocionado» (promoción gratuita, p. ej. para lanzar un negocio nuevo o un evento benéfico).
  - `PATROCINADO` → «Patrocinado». **Reservado** para un futuro acuerdo comercial; hoy no hay contratos, importes ni facturas.
- **Medición** de impresiones e interacciones por campaña, separada de la popularidad orgánica (ver `ANALITICA.md`).
- **Informes individuales de actividad** (`/admin/analitica/comercios/{id}`): vistas de la ficha, intenciones de contacto por
  canal (llamar, WhatsApp, cómo llegar, web), veces compartida, impresiones promocionadas, canales de llegada, evolución y
  comparación de periodos, en CSV o impresos. Hoy los genera el administrador y puede entregarlos gratis a cualquier negocio.
- **Formulario de interés publicitario** (`/publicidad`), que solo recoge la solicitud.

## 2. Qué NO hay (y no se debe activar sin una decisión expresa del propietario)

Pagos, pasarelas, Stripe, suscripciones, facturación automática, contratos, precios publicados, descuentos o reseñas. Ninguna tabla
guarda importes. La palabra «Patrocinado» no implica un pago hoy: si algún día lo implica, habrá que revisar la información legal
(identificación de publicidad, facturación e IVA) antes de usarla.

## 3. Reglas que protegen la confianza

1. Lo promocionado **nunca** se presenta como popular ni se mezcla en «lo más visto».
2. «Destacado» y «Recomendado» son criterio editorial; «Datos revisados» solo significa que se revisaron los datos básicos, nunca
   una certificación ni una relación comercial.
3. No se inventan precios, descuentos, valoraciones, visitas ni métricas para vender una promoción: el informe de la campaña muestra
   solo lo medido.

## 4. Cómo podrían encajar los informes en un plan futuro (sin implementar)

El informe ya separa bloques (actividad propia; en el futuro, un bloque «Google Search» de Search Console) y periodos, de modo que
un posible plan podría ofrecer, por ejemplo, el envío mensual del informe o el bloque de Search Console. Reglas si se decide:
- La ficha y su visibilidad orgánica nunca dependerían del pago; solo el servicio de informes o la promoción etiquetada.
- Ningún informe mostrará cifras estimadas, proyectadas ni «de ejemplo»: solo lo medido, con sus limitaciones.
- Antes de vender nada: decisión expresa del propietario, revisión legal (contrato, facturación, IVA, RGPD si el negocio accede
  a datos) y, si los negocios tuvieran acceso propio, un sistema de cuentas y autorización por negocio que hoy **no existe**.

## 5. Siguiente paso posible (fuera de esta fase)

Validar con 3–5 negocios reales si pagarían por una ficha completa (fotos propias, horario verificado, posición destacada
etiquetada) antes de construir cualquier cobro. Ver experimentos en `CRECIMIENTO.md` §4.
