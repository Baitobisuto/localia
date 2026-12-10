"use client";

// Abre el diálogo de impresión del navegador (también permite guardar el informe como PDF).
export function BotonImprimir() {
  return <button type="button" className="button button-outline" onClick={() => window.print()}>Imprimir o guardar como PDF</button>;
}
