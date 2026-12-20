import type { Carrera } from "@/lib/types";
import { fotoCarrera } from "@/lib/fotos-carreras";
import { srcSetFoto } from "@/lib/fotos";
import { EscenaEvento } from "../EscenaEvento";

// Portada 16:9 de una carrera: foto ilustrativa de su disciplina (WebP local de 640/1280 px, dimensiones reservadas y
// carga diferida salvo «prioridad») siempre con la etiqueta «Foto ilustrativa»; sin foto adecuada, la ilustración propia.
// En tarjetas es decorativa (alt vacío: el título ya es el enlace); en la ficha lleva un alt descriptivo en español.
export function FotoCarrera({ carrera, tamanos = "(max-width: 640px) 100vw, (max-width: 1100px) 50vw, 400px", prioridad = false, descriptiva = false }:
  { carrera: Pick<Carrera, "eventoId" | "titulo" | "disciplina" | "tematicas" | "recorridos">; tamanos?: string; prioridad?: boolean; descriptiva?: boolean }) {
  const foto = fotoCarrera(carrera);
  if (!foto) return <div className="crf">
    <EscenaEvento className="crf-img" tipo="deporte" semilla={carrera.eventoId * 2654435761} prioridad={prioridad}/>
    <span className="crf-etiqueta">Ilustración</span></div>;
  return <div className="crf">
    {/* eslint-disable-next-line @next/next/no-img-element -- WebP local ya optimizado en 640 y 1280 px. */}
    <img className="crf-img" src={foto.archivo} srcSet={srcSetFoto(foto)} sizes={tamanos} width={foto.ancho} height={foto.alto}
      alt={descriptiva ? `Foto ilustrativa (no es de esta carrera): ${foto.alt.charAt(0).toLowerCase()}${foto.alt.slice(1)}` : ""}
      loading={prioridad ? "eager" : "lazy"} decoding="async" fetchPriority={prioridad ? "high" : undefined}/>
    <span className="crf-etiqueta">Foto ilustrativa</span></div>;
}
