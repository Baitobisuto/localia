# Mantenimiento

Tareas periódicas del propietario. Ninguna está automatizada fuera de lo indicado.

## Automático (backend, zona Europe/Madrid)

| Hora | Tarea |
|---|---|
| 03:15 | Marca como `CADUCADO` los candidatos de eventos pendientes cuya fecha ya pasó. |
| 03:40 | Borra contadores de analítica de más de 25 meses. |

Los eventos pasados dejan de aparecer solos en la agenda (`fin_efectivo`); su página sigue existiendo con el aviso «ya se celebró».

## Semanal (≈ 30–45 min)

1. `/admin` → pendientes: solicitudes, fotos subidas y candidatos de eventos.
2. `/admin/ingesta`: revisa candidatos; abre siempre el enlace original antes de crear el borrador. Publica desde Agenda solo lo
   comprobado (fuente y fecha de consulta obligatorias).
3. `/admin/ingesta/fuentes`: fuentes con errores consecutivos (el flujo de n8n «informe de calidad» los resume el lunes si está activo).
4. Jueves: resumen del fin de semana (n8n o `/agenda/fin-de-semana`), revisado y publicado **a mano** (plantilla en `CRECIMIENTO.md` §3).
5. `/admin/campanas`: pausa lo que ya no tenga sentido (las campañas caducan solas al pasar su fecha de fin).

## Mensual

- Revisa `/admin/analitica` del mes y Search Console. Anota la línea base (`CRECIMIENTO.md` §5).
- `/admin/auditoria`: comprueba que todas las acciones son tuyas.
- `/admin/ingesta/credenciales`: revoca credenciales sin uso; crea una nueva y rota si sospechas una filtración.
- Revisa negocios con datos antiguos (fecha de verificación > 12 meses) y vuelve a comprobarlos con su fuente.
- Actualiza dependencias en una rama (`npm outdated`, `./mvnw versions:display-dependency-updates`) y pasa todas las comprobaciones.

## Copias de seguridad

- Base de datos: `pg_dump -Fc` diario o semanal, conservado fuera del servidor. Prueba a restaurarlo una vez al trimestre en un
  PostgreSQL de pruebas.
- Medios: copia del volumen `MEDIA_DIR` (las fotos aprobadas no se pueden regenerar).

## Problemas frecuentes

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| El panel devuelve 404 | `ADMIN_HABILITADO` no es `true` en esa instancia | Es lo esperado en Vercel; en el homelab, revisa la variable. |
| «Debes cambiar la contraseña» | Primer acceso o restablecimiento | Cámbiala en «Mi cuenta». |
| Cuenta bloqueada | 5 intentos fallidos | Espera 15 minutos o `--restablecer-contrasena=usuario` por CLI. |
| Una fuente siempre da error | Feed caído, cambio de URL, robots.txt o host fuera de la lista | Revisa la URL del feed; desactiva su ingesta si no se arregla. |
| No aparecen métricas | `ANALITICA_PRODUCCION` sin activar, GPC/DNT en tu navegador o «No medir» activado | Marca «Incluir tráfico de prueba» en el informe para comprobarlo. |
| Una foto no se ve | No está aprobada o falta el volumen `MEDIA_DIR` | Apruébala en la ficha; revisa el volumen. |
