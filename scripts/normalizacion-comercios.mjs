// Normalización compartida para detectar negocios duplicados (generador de migraciones y descubrimiento recurrente).
// Criterio: mismo municipio y (mismo nombre normalizado o mismo teléfono). Compartir dirección NO es duplicado: en un
// mismo portal o local conviven negocios distintos, así que la dirección solo se usa para señalar conflictos.

const PALABRAS_VACIAS = /\b(peluqueria|peluqueros?|barberia|salon|centro|estetica|bellezas?|unisex|de|del|la|el|los|las|y|sl|slu|cb)\b/g;

// Minúsculas sin tildes ni signos, con espacios simples.
export function textoPlano(texto) {
  return String(texto ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase()
    .replace(/[^a-z0-9ñ]+/g, " ").trim().replace(/\s+/g, " ");
}

// Nombre comparable: sin tildes, signos ni palabras genéricas («Peluquería Nuria» ≈ «Nuria Peluquería y Estética» y
// «Salón D'Patty» ≈ «Peluquería D'PATTY»). Si solo quedan palabras genéricas, devuelve el texto plano completo.
export function normalizarNombre(nombre) {
  const plano = textoPlano(nombre).replace(/\bd (?=[a-z])/g, "d");
  const nucleo = plano.replace(PALABRAS_VACIAS, " ").trim().replace(/\s+/g, " ");
  return nucleo || plano;
}

// Teléfono español de 9 cifras sin prefijo +34 ni separadores; null si no es válido.
export function normalizarTelefono(telefono) {
  const cifras = String(telefono ?? "").replace(/\D/g, "").replace(/^0034|^34(?=\d{9}$)/, "");
  return /^\d{9}$/.test(cifras) ? cifras : null;
}

// Dirección comparable: tipo de vía abreviado, sin tildes y con el número separado («Avd. de España, 49» → «av espana 49»).
export function normalizarDireccion(direccion) {
  return textoPlano(direccion)
    .replace(/^(calle|c)\b/, "c").replace(/^(avenida|avda|avd|av)\b/, "av").replace(/^(plaza|pl|pza)\b/, "pl")
    .replace(/\b(de|del|la|el|los|las)\b/g, " ").replace(/\s+/g, " ").trim();
}

// Busca en «existentes» el negocio que duplicaría a «candidato» (mismo municipio y nombre o teléfono); null si no hay.
export function buscarDuplicado(candidato, existentes) {
  const nombre = normalizarNombre(candidato.nombre);
  const telefono = normalizarTelefono(candidato.telefono);
  return existentes.find(e => e.municipio === candidato.municipio && (
    normalizarNombre(e.nombre) === nombre || (telefono && normalizarTelefono(e.telefono) === telefono))) ?? null;
}
