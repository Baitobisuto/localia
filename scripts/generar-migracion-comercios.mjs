#!/usr/bin/env node
// Valida un lote de comercios reales (JSON) y genera una migración Flyway idempotente.
// Uso: node scripts/generar-migracion-comercios.mjs [--horarios] datos/<lote>.json backend/src/main/resources/db/migration/V<n>__<nombre>.sql
// Solo inserta comercios cuyo slug no exista en el municipio; fuentes y horarios no se duplican.
// Con --horarios el lote solo aporta horarios verificados (slug, horario, notaHorario, fuente) para negocios ya existentes.
import { readFileSync, writeFileSync, existsSync, readdirSync } from "node:fs";
import { basename, dirname, join } from "node:path";
import { buscarDuplicado, normalizarTelefono, textoPlano } from "./normalizacion-comercios.mjs";

const CATEGORIAS = new Set(["restauracion", "salud", "belleza", "tiendas", "hogar-y-reparaciones", "motor", "formacion",
  "inmobiliaria", "servicios-profesionales", "ocio-y-actividades", "alojamiento", "mascotas"]);
const TIPOS_FUENTE = new Set(["WEB_OFICIAL", "AYUNTAMIENTO", "GOOGLE_MAPS", "RED_SOCIAL", "OTRO"]);
const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const FECHA = /^\d{4}-\d{2}-\d{2}$/;
// Medianoche se guarda como 23:59: LocalTime no representa 24:00.
const HORA = /^(?:[01]\d|2[0-3]):[0-5]\d$/;

// Acumula todos los errores del lote para corregirlos de una vez.
function validarLote(lote) {
  const errores = [];
  const slugs = new Set();
  if (!SLUG.test(lote.municipio ?? "")) errores.push("municipio inválido");
  for (const [n, c] of (lote.comercios ?? []).entries()) {
    const e = (m) => errores.push(`#${n} ${c.slug ?? "?"}: ${m}`);
    if (!SLUG.test(c.slug ?? "") || c.slug.length > 160) e("slug inválido");
    if (slugs.has(c.slug)) e("slug duplicado");
    slugs.add(c.slug);
    if (!c.nombre?.trim() || c.nombre.length > 160) e("nombre vacío o largo");
    if (!CATEGORIAS.has(c.categoria)) e(`categoría desconocida ${c.categoria}`);
    if (!c.descripcion || c.descripcion.length < 30 || c.descripcion.length > 600) e("descripción fuera de 30-600 caracteres");
    if (!c.direccion && !c.telefono) e("falta dirección o teléfono");
    if (c.codigoPostal && !/^\d{5}$/.test(c.codigoPostal)) e("código postal inválido");
    if (c.telefono && !/^\d{9}$/.test(c.telefono)) e("teléfono debe tener 9 cifras");
    for (const campo of ["web", "instagram"]) if (c[campo] && !/^https?:\/\/[^\s'"<>]+$/.test(c[campo])) e(`${campo} inválida`);
    if ((c.latitud == null) !== (c.longitud == null)) e("coordenadas incompletas");
    if (c.latitud != null && (Math.abs(c.latitud) > 90 || Math.abs(c.longitud) > 180)) e("coordenadas fuera de rango");
    if (c.verificado !== (c.fechaVerificacion != null)) e("verificado y fechaVerificacion deben ir juntos");
    if (c.fechaVerificacion && !FECHA.test(c.fechaVerificacion)) e("fechaVerificacion inválida");
    if (!Array.isArray(c.fuentes) || c.fuentes.length < 2) e("se exigen al menos dos fuentes");
    for (const f of c.fuentes ?? []) {
      if (!TIPOS_FUENTE.has(f.tipo) || !/^https?:\/\/\S+$/.test(f.url ?? "") || !FECHA.test(f.fecha ?? "")) e(`fuente inválida ${f.url}`);
    }
    validarHorario(c.horario, e);
  }
  return errores;
}

// Exige días 1-7, franjas HH:MM crecientes y sin solapes; los días ausentes quedan sin dato.
function validarHorario(horario, e) {
  for (const [dia, franjas] of Object.entries(horario ?? {})) {
    if (!/^[1-7]$/.test(dia)) e(`día ${dia} inválido`);
    if (franjas === "cerrado") continue;
    if (!Array.isArray(franjas) || !franjas.length) { e(`día ${dia} sin franjas`); continue; }
    let anterior = "";
    for (const [apertura, cierre] of franjas) {
      if (!HORA.test(apertura) || !HORA.test(cierre) || apertura >= cierre || apertura < anterior) e(`franja ${dia} ${apertura}-${cierre} inválida`);
      anterior = cierre;
    }
  }
}

// Valida un lote de horarios: negocio por slug, horario no vacío y una fuente con URL y fecha.
function validarLoteHorarios(lote) {
  const errores = [];
  const slugs = new Set();
  if (!SLUG.test(lote.municipio ?? "")) errores.push("municipio inválido");
  for (const [n, c] of (lote.comercios ?? []).entries()) {
    const e = (m) => errores.push(`#${n} ${c.slug ?? "?"}: ${m}`);
    if (!SLUG.test(c.slug ?? "") || slugs.has(c.slug)) e("slug inválido o duplicado");
    slugs.add(c.slug);
    if (!c.horario || !Object.keys(c.horario).length) e("horario vacío");
    if (c.notaHorario != null && (typeof c.notaHorario !== "string" || c.notaHorario.length > 300)) e("nota de horario inválida");
    const f = c.fuente ?? {};
    if (!TIPOS_FUENTE.has(f.tipo) || !/^https?:\/\/\S+$/.test(f.url ?? "") || !FECHA.test(f.fecha ?? "")) e("fuente inválida");
    validarHorario(c.horario, e);
  }
  return errores;
}

// Escapa literales SQL y representa ausencias como NULL.
const sql = (v) => v == null ? "NULL" : typeof v === "number" ? String(v) : typeof v === "boolean" ? (v ? "TRUE" : "FALSE") : `'${String(v).replaceAll("'", "''")}'`;

// Nombre compacto comparable en SQL: minúsculas sin tildes ni signos (equivale a regexp_replace(translate(lower(...)))).
const nombreCompacto = nombre => textoPlano(nombre).replaceAll(" ", "");

// Construye las sentencias de un comercio con guardas NOT EXISTS para no duplicar ni sobrescribir: no se inserta si en el
// municipio ya hay un negocio con el mismo slug, el mismo nombre normalizado o el mismo teléfono (aunque esté en la
// papelera). La dirección compartida no bloquea: en un mismo local pueden convivir negocios distintos.
function sentenciasComercio(municipio, c) {
  const comercio = idComercio(municipio, c.slug);
  const telefono = normalizarTelefono(c.telefono);
  const duplicado = [`x.slug = ${sql(c.slug)}`,
    `regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = ${sql(nombreCompacto(c.nombre))}`,
    ...(telefono ? [`regexp_replace(coalesce(x.telefono, ''), '\\D', '', 'g') = ${sql(telefono)}`] : [])].join(" OR ");
  const partes = [`-- ${c.nombre}
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, ${sql(c.nombre)}, ${sql(c.slug)}, ${sql(c.descripcion)}, ${sql(c.direccion)}, ${sql(c.codigoPostal)}, ${sql(c.telefono)},
    ${sql(c.web)}, ${sql(c.instagram)}, ${sql(c.subcategoria)}, ${sql(c.servicios)}, ${sql(c.latitud)}, ${sql(c.longitud)},
    FALSE, TRUE, FALSE, ${sql(c.verificado)}, ${c.fechaVerificacion ? `DATE ${sql(c.fechaVerificacion)}` : "NULL"}
FROM municipio m JOIN categoria cat ON cat.slug = ${sql(c.categoria)}
WHERE m.slug = ${sql(municipio)} AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (${duplicado}));`];
  const fuentes = c.fuentes.map(f => `(${sql(f.tipo)}, ${sql(f.url)}, DATE ${sql(f.fecha)})`).join(", ");
  partes.push(`INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT ${comercio}, v.tipo, v.url, v.fecha FROM (VALUES ${fuentes}) AS v(tipo, url, fecha)
WHERE ${comercio} IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = ${comercio} AND f.url = v.url AND f.tipo_fuente = v.tipo);`);
  const horario = sentenciaHorario(comercio, c.horario);
  if (horario) partes.push(horario);
  return partes.join("\n");
}

// Subconsulta que resuelve el id del comercio por municipio y slug.
const idComercio = (municipio, slug) => `(SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = ${sql(municipio)} AND co.slug = ${sql(slug)})`;

// Inserta todas las franjas solo si el negocio no tiene ningún horario, para no mezclar fuentes.
function sentenciaHorario(comercio, horario) {
  const franjas = Object.entries(horario ?? {}).flatMap(([dia, valor]) => valor === "cerrado"
    ? [`(${dia}, NULL::time, NULL::time, TRUE)`]
    : valor.map(([a, b]) => `(${dia}, TIME ${sql(a)}, TIME ${sql(b)}, FALSE)`));
  if (!franjas.length) return "";
  return `INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT ${comercio}, v.dia, v.apertura, v.cierre, v.cerrado FROM (VALUES ${franjas.join(", ")}) AS v(dia, apertura, cierre, cerrado)
WHERE ${comercio} IS NOT NULL AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = ${comercio});`;
}

// Añade horario, nota y fuente a un negocio existente; la nota solo se fija si el horario es nuevo.
function sentenciasHorarios(municipio, c) {
  const comercio = idComercio(municipio, c.slug);
  const f = c.fuente;
  return [`-- ${c.slug}`,
    c.notaHorario == null ? "" : `UPDATE comercio SET nota_horario = ${sql(c.notaHorario)} WHERE id = ${comercio} AND nota_horario IS NULL
  AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = ${comercio});`,
    sentenciaHorario(comercio, c.horario),
    `INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT ${comercio}, ${sql(f.tipo)}, ${sql(f.url)}, DATE ${sql(f.fecha)}
WHERE ${comercio} IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio x WHERE x.comercio_id = ${comercio} AND x.url = ${sql(f.url)} AND x.tipo_fuente = ${sql(f.tipo)});`,
    `UPDATE comercio SET fecha_verificacion = DATE ${sql(f.fecha)} WHERE id = ${comercio} AND verificado
  AND (fecha_verificacion IS NULL OR fecha_verificacion < DATE ${sql(f.fecha)});`].filter(Boolean).join("\n");
}

// Compara el lote con los demás lotes de comercios del mismo directorio de datos (mismo municipio, nombre normalizado o
// teléfono) para no generar altas de negocios ya incorporados con otro slug.
function duplicadosEnOtrosLotes(lote, entrada) {
  const carpeta = dirname(entrada);
  const otros = readdirSync(carpeta).filter(f => /^comercios-.*\.json$/.test(f) && f !== basename(entrada))
    .flatMap(f => {
      const otro = JSON.parse(readFileSync(join(carpeta, f), "utf8"));
      return (otro.comercios ?? []).filter(c => c.nombre).map(c => ({ ...c, municipio: otro.municipio, lote: f }));
    });
  return (lote.comercios ?? []).flatMap(c => {
    const d = buscarDuplicado({ ...c, municipio: lote.municipio }, otros);
    return d ? [`${c.slug}: posible duplicado de ${d.slug} (${d.lote})`] : [];
  });
}

const argumentos = process.argv.slice(2);
const soloHorarios = argumentos[0] === "--horarios";
const [entrada, salida] = soloHorarios ? argumentos.slice(1) : argumentos;
if (!entrada || !salida) { console.error("Uso: node scripts/generar-migracion-comercios.mjs [--horarios] <lote.json> <V__migracion.sql>"); process.exit(2); }
if (existsSync(salida)) { console.error(`${salida} ya existe: no se sobrescriben migraciones (pueden estar aplicadas).`); process.exit(2); }
const lote = JSON.parse(readFileSync(entrada, "utf8"));
const errores = soloHorarios ? validarLoteHorarios(lote) : [...validarLote(lote), ...duplicadosEnOtrosLotes(lote, entrada)];
if (errores.length) { console.error(errores.join("\n")); process.exit(1); }
const cabecera = `-- Generado por scripts/generar-migracion-comercios.mjs desde ${entrada}. No editar a mano una vez aplicado.
-- Revisión: ${lote.fechaRevision}. Criterio: ${lote.criterio}
-- Idempotente: no inserta negocios con slug, nombre normalizado o teléfono ya presentes en el municipio ni duplica fuentes u horarios.\n`;
const generar = soloHorarios ? sentenciasHorarios : sentenciasComercio;
writeFileSync(salida, cabecera + "\n" + lote.comercios.map(c => generar(lote.municipio, c)).join("\n\n") + "\n");
console.log(`${lote.comercios.length} comercios validados -> ${salida}`);
