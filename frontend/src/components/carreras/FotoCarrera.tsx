import type { Carrera } from "@/lib/types";
import { fotoCarrera } from "@/lib/fotos-carreras";
import { srcSetFoto } from "@/lib/fotos";
import { imagenEvento } from "@/lib/agenda";
import { EscenaEvento } from "../EscenaEvento";

// Portada 16:9 de una carrera. Prioridad: 1) la imagen propia del evento, subida por un administrador con permiso y crédito
// (solo si está en el almacén de medios de ProxiMolar; nunca enlaces externos), con su crédito visible; 2) foto ilustrativa de su disciplina (WebP local de 640/1280 px, dimensiones reservadas y
// carga diferida salvo «prioridad») siempre con la etiqueta «Foto ilustrativa»; sin foto adecuada, la ilustración propia.
// En tarjetas es decorativa (alt vacío: el título ya es el enlace); en la ficha lleva un alt descriptivo en español.
export function FotoCarrera({ carrera, tamanos = "(max-width: 640px) 100vw, (max-width: 1100px) 50vw, 400px", prioridad = false, descriptiva = false }:
  { carrera: Pick<Carrera, "eventoId" | "titulo" | "disciplina" | "tematicas" | "recorridos" | "imagenUrl" | "imagenCredito">; tamanos?: string; prioridad?: boolean; descriptiva?: boolean }) {
  const propia = imagenEvento(carrera.imagenUrl ?? null);
  if (propia) return <div className="crf">
    {/* eslint-disable-next-line @next/next/no-img-element -- imagen propia ya optimizada al subirla al almacén de medios. */}
    <img className="crf-img" src={propia} width={1280} height={720} alt={descriptiva ? `Imagen de ${carrera.titulo}` : ""}
      loading={prioridad ? "eager" : "lazy"} decoding="async" fetchPriority={prioridad ? "high" : undefined}/>
    {carrera.imagenCredito && <span className="crf-etiqueta">{`Imagen: ${carrera.imagenCredito}`.slice(0, 80)}</span>}</div>;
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
