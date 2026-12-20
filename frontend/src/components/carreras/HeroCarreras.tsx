import Link from "next/link";
import type { ReactNode } from "react";
import { PANORAMICA, fotosDeGrupo, type GrupoFotoCarrera } from "@/lib/fotos-carreras";
import { srcSetFoto } from "@/lib/fotos";

// Cabecera fotográfica de las páginas de carreras: foto ilustrativa a sangre (panorámica 21:9 o, en landings de una
// disciplina, una foto de esa disciplina) bajo un degradado que garantiza el contraste del texto blanco. Es la única
// imagen prioritaria de la página (LCP): carga inmediata con fetchpriority alto; el resto de fotos se difieren.
// La atribución va en la propia cabecera y en /creditos-fotos. «compacta» reduce la altura (búsqueda).
export function HeroCarreras({ grupo, compacta = false, children }: { grupo?: GrupoFotoCarrera; compacta?: boolean; children: ReactNode }) {
  // Segunda foto del grupo (la primera de trail ya es la panorámica de la portada) para no repetir cabecera.
  const fotos = grupo ? fotosDeGrupo(grupo) : [];
  const foto = fotos[1] ?? fotos[0];
  const credito = foto ?? PANORAMICA.foto;
  return <header className={`cr-hero${compacta ? " cr-hero-compacta" : ""}`}>
    {/* eslint-disable-next-line @next/next/no-img-element -- WebP local ya optimizado; tamaños responsivos propios. */}
    <img className="cr-hero-img" alt="" src={foto ? foto.archivo : PANORAMICA.src} srcSet={foto ? srcSetFoto(foto) : PANORAMICA.srcSet} sizes="100vw"
      width={foto ? foto.ancho : 2400} height={foto ? foto.alto : 1029} loading="eager" fetchPriority="high" decoding="async"/>
    <div className="container cr-hero-contenido">{children}</div>
    <p className="cr-hero-credito">Foto ilustrativa: {credito.autor ?? "autor desconocido"} · {credito.licencia} ·{" "}
      <Link href="/creditos-fotos">créditos</Link></p>
  </header>;
}
