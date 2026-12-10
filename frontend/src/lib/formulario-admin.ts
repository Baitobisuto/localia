// Lectura segura de campos de formularios del panel: solo texto, nunca ficheros; vacíos como "" o null.

// Texto recortado de un campo (cadena vacía si falta o no es texto).
export function texto(f: FormData, nombre: string): string {
  const valor = f.get(nombre);
  return typeof valor === "string" ? valor.trim() : "";
}

// Casilla de verificación marcada.
export function casilla(f: FormData, nombre: string): boolean {
  return f.get(nombre) === "on";
}

// Entero positivo o null.
export function entero(f: FormData, nombre: string): number | null {
  const valor = texto(f, nombre);
  return /^\d{1,12}$/.test(valor) ? Number(valor) : null;
}

// Número decimal (admite coma) o null.
export function numero(f: FormData, nombre: string): number | null {
  const valor = texto(f, nombre).replace(",", ".");
  return valor && Number.isFinite(Number(valor)) ? Number(valor) : null;
}

// Identificadores numéricos de un campo repetido (casillas de selección masiva), sin repetidos ni valores no válidos.
export function enteros(f: FormData, nombre: string): number[] {
  const valores = f.getAll(nombre).filter((v): v is string => typeof v === "string" && /^\d{1,12}$/.test(v)).map(Number);
  return [...new Set(valores)];
}
