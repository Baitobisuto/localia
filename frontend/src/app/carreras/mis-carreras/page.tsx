import { MisCarreras } from "@/components/carreras/MisCarreras";
import { crearMetadata } from "@/lib/seo";

// Página personal sin contenido propio para buscadores.
export function generateMetadata() {
  return crearMetadata("Mis carreras", "Carreras guardadas en este navegador.", "/carreras/mis-carreras", false);
}

// Carreras guardadas sin cuenta ni registro.
export default function PaginaMisCarreras() {
  return <>
    <header className="cr-cabecera"><div className="container"><p className="cr-eyebrow">Guardadas en este navegador</p><h1>Mis carreras</h1></div></header>
    <div className="container cr-contenido"><MisCarreras/></div>
  </>;
}
