import { MisCarreras } from "@/components/carreras/MisCarreras";
import { crearMetadata } from "@/lib/seo";

// Página personal sin contenido propio para buscadores.
export function generateMetadata() {
  return crearMetadata("Mis carreras", "Carreras guardadas en este navegador.", "/carreras/mis-carreras", false);
}

// Carreras guardadas sin cuenta ni registro.
export default function PaginaMisCarreras() {
  return <div className="container cr-contenido"><h1 className="cr-h1-sencillo">Mis carreras</h1><MisCarreras/></div>;
}
