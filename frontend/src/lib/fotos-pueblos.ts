import catalogo from "./fotos-pueblos.json";
import type { FotoTematica } from "./fotos";

// Fotografías reales de los pueblos (Wikimedia Commons, licencia libre): muestran el lugar, no un plan concreto.
export const FOTOS_PUEBLOS: FotoTematica[] = catalogo;

// Foto del pueblo por su slug, si la biblioteca la tiene.
export function fotoPueblo(slug: string): FotoTematica | undefined {
  return FOTOS_PUEBLOS.find(f => f.id === `pueblo-${slug}`);
}
