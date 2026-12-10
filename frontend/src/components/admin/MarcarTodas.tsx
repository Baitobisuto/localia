"use client";

// Casilla «marcar todas» de una tabla con selección masiva: marca o desmarca las casillas «ids» unidas al formulario
// indicado (atributo form). No tiene name, así que nunca se envía; sin JavaScript no hace nada y se marcan una a una.
export function MarcarTodas({ formulario, etiqueta }: { formulario: string; etiqueta: string }) {
  return <input type="checkbox" aria-label={etiqueta} title={etiqueta} onChange={evento => {
    const marcar = evento.currentTarget.checked;
    document.querySelectorAll<HTMLInputElement>(`input[type="checkbox"][name="ids"][form="${formulario}"]`).forEach(casilla => { casilla.checked = marcar; });
  }}/>;
}
