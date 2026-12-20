import Link from "next/link";
import { BarraComparar } from "@/components/carreras/AccionesCarrera";

// Navegación propia de la vertical de carreras: explorar, comparar y mis carreras (guardadas en este navegador).
export default function LayoutCarreras({ children }: { children: React.ReactNode }) {
  return <div className="cr">
    <nav className="cr-subnav" aria-label="Carreras"><div className="container">
      <Link href="/carreras">Explorar</Link><Link href="/carreras/comparar">Comparar</Link><Link href="/carreras/mis-carreras">Mis carreras</Link>
    </div></nav>
    {children}
    <BarraComparar/>
  </div>;
}
