import type { FotoTematica } from "@/lib/fotos";
import { srcSetFoto } from "@/lib/fotos";

// Foto de la biblioteca local como imagen de fondo o miniatura decorativa (texto alternativo vacío): WebP en 640 y 1280 px.
export function FotoLocal({ foto, className, prioridad = false, tamanos = "100vw" }: { foto: FotoTematica; className?: string; prioridad?: boolean; tamanos?: string }) {
  // eslint-disable-next-line @next/next/no-img-element -- WebP local ya optimizado; no necesita el optimizador de imágenes.
  return <img className={["escena", className].filter(Boolean).join(" ")} src={foto.archivo} srcSet={srcSetFoto(foto)} sizes={tamanos} alt="" width={1280} height={853}
    loading={prioridad ? "eager" : "lazy"} decoding="async" fetchPriority={prioridad ? "high" : undefined}/>;
}
