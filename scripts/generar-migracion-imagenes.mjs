#!/usr/bin/env node
// Uso: node scripts/generar-migracion-imagenes.mjs <lote.json> <V__.sql>
// Convierte fotos autorizadas a WebP 640/1280 en frontend/public/images/comercios, calcula el SHA-256 de la variante 1280
// y genera una migración idempotente que registra la imagen con su procedencia y marca la candidata como AUTORIZADO.
// Nunca procesa fotos sin permiso: el lote solo admite PROPIA, AUTORIZADA o LICENCIA_LIBRE con autor, licencia y fuente.
import { createHash } from "node:crypto";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { fileURLToPath } from "node:url";

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
// DESTINO_IMAGENES solo para pruebas; por defecto, la carpeta pública del frontend.
const destino = process.env.DESTINO_IMAGENES ?? path.join(raiz, "frontend/public/images/comercios");
const SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const FECHA = /^\d{4}-\d{2}-\d{2}$/;
const PERMISOS = ["PROPIA", "AUTORIZADA", "LICENCIA_LIBRE"];

// Escapa literales SQL; null se emite como NULL.
const sql = v => v === null || v === undefined ? "NULL" : `'${String(v).replace(/'/g, "''")}'`;

// Comprueba que cada imagen tiene permiso, procedencia completa y datos coherentes antes de tocar ningún fichero.
function validarLote(lote) {
  const errores = [];
  if (!FECHA.test(lote.fechaRevision ?? "")) errores.push("fechaRevision debe ser AAAA-MM-DD");
  if (lote.municipio !== "el-molar") errores.push("municipio debe ser el-molar");
  if (!Array.isArray(lote.imagenes) || !lote.imagenes.length) errores.push("imagenes vacío");
  const nombres = new Set();
  for (const [i, img] of (lote.imagenes ?? []).entries()) {
    const e = m => errores.push(`imagenes[${i}]: ${m}`);
    if (!SLUG.test(img.slug ?? "")) e("slug inválido");
    if (!SLUG.test(img.nombre ?? "")) e("nombre de fichero inválido (minúsculas y guiones)");
    if (nombres.has(img.nombre)) e("nombre repetido"); nombres.add(img.nombre);
    if (!PERMISOS.includes(img.estadoPermiso)) e(`estadoPermiso debe ser ${PERMISOS.join("/")}`);
    for (const campo of ["autor", "licencia", "fuenteUrl", "textoAlternativo", "requisitosAtribucion"]) if (!String(img[campo] ?? "").trim()) e(`falta ${campo}`);
    if (img.fuenteUrl && !/^https:\/\//.test(img.fuenteUrl)) e("fuenteUrl debe ser https");
    if (img.fechaCaptura != null && !FECHA.test(img.fechaCaptura)) e("fechaCaptura debe ser AAAA-MM-DD o null");
    if (typeof img.muestraEstablecimiento !== "boolean") e("muestraEstablecimiento debe ser booleano");
    if (!Number.isInteger(img.orden ?? 0) || (img.orden ?? 0) < 0) e("orden debe ser entero ≥ 0");
    if (!img.original || !existsSync(path.resolve(img.original))) e(`no existe el original ${img.original}`);
    if (existsSync(path.join(destino, `${img.nombre}-1280.webp`))) e(`ya existe ${img.nombre}-1280.webp; usa otro nombre`);
  }
  return errores;
}

// Genera las dos variantes WebP sin metadatos (se descartan EXIF y GPS) y devuelve el SHA-256 de la variante 1280.
async function convertir(sharp, img) {
  let hash;
  for (const ancho of [640, 1280]) {
    const datos = await sharp(path.resolve(img.original)).rotate().resize({ width: ancho, withoutEnlargement: true }).webp({ quality: 80 }).toBuffer();
    writeFileSync(path.join(destino, `${img.nombre}-${ancho}.webp`), datos, { flag: "wx" });
    if (ancho === 1280) hash = createHash("sha256").update(datos).digest("hex");
  }
  return hash;
}

// Emite el alta de la imagen (si no existe ya la misma URL) y la actualización de la candidata de esa fuente.
function sentencias(img, hash, fecha) {
  const url = `/images/comercios/${img.nombre}-1280.webp`;
  return `-- ${img.slug}: ${img.estadoPermiso}, ${img.autor}, ${img.licencia}
INSERT INTO imagen_comercio (comercio_id, url, texto_alternativo, orden, fuente_url, sitio_fuente, autor, licencia, estado_permiso,
    requisitos_atribucion, fecha_verificacion, checksum_sha256, muestra_establecimiento, fecha_captura)
SELECT c.id, ${sql(url)}, ${sql(img.textoAlternativo)}, ${img.orden ?? 0}, ${sql(img.fuenteUrl)}, ${sql(img.sitioFuente ?? null)}, ${sql(img.autor)},
    ${sql(img.licencia)}, ${sql(img.estadoPermiso)}, ${sql(img.requisitosAtribucion)}, DATE ${sql(fecha)}, ${sql(hash)}, ${img.muestraEstablecimiento ? "TRUE" : "FALSE"},
    ${img.fechaCaptura ? `DATE ${sql(img.fechaCaptura)}` : "NULL"}
FROM comercio c JOIN municipio m ON m.id = c.municipio_id
WHERE m.slug = 'el-molar' AND c.slug = ${sql(img.slug)}
  AND NOT EXISTS (SELECT 1 FROM imagen_comercio i WHERE i.comercio_id = c.id AND i.url = ${sql(url)});
${img.candidataUrl ? `UPDATE candidato_imagen SET estado = 'AUTORIZADO', fecha_revision = DATE ${sql(fecha)}
WHERE fuente_url = ${sql(img.candidataUrl)} AND estado <> 'AUTORIZADO'
  AND comercio_id = (SELECT c.id FROM comercio c JOIN municipio m ON m.id = c.municipio_id WHERE m.slug = 'el-molar' AND c.slug = ${sql(img.slug)});
` : ""}`;
}

// Punto de entrada: valida todo, convierte las fotos y escribe la migración sin sobrescribir ficheros existentes.
async function principal() {
  const [entrada, salida] = process.argv.slice(2);
  if (!entrada || !salida) { console.error("Uso: node scripts/generar-migracion-imagenes.mjs <lote.json> <V__.sql>"); process.exit(2); }
  if (!/^V\d+__[a-z0-9_]+\.sql$/.test(path.basename(salida))) { console.error("El nombre de salida debe seguir V<n>__descripcion.sql"); process.exit(2); }
  if (existsSync(salida)) { console.error(`No se sobrescribe ${salida}: las migraciones aplicadas no se editan.`); process.exit(2); }
  const lote = JSON.parse(readFileSync(entrada, "utf8"));
  const errores = validarLote(lote);
  if (errores.length) { console.error(errores.join("\n")); process.exit(1); }
  const sharp = createRequire(path.join(raiz, "frontend/package.json"))("sharp");
  const bloques = [];
  for (const img of lote.imagenes) bloques.push(sentencias(img, await convertir(sharp, img), lote.fechaRevision));
  writeFileSync(salida, `-- Generado por scripts/generar-migracion-imagenes.mjs desde ${path.basename(entrada)}. Idempotente; solo fotos con permiso.\n\n${bloques.join("\n")}`, { flag: "wx" });
  console.log(`${lote.imagenes.length} imagen(es) convertidas en ${destino}; migración ${salida}`);
}

await principal();
