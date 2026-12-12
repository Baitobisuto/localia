"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Icono } from "./Icono";

const SECCIONES = [
  { ruta: "/", texto: "Inicio", icono: "home", activa: (r: string) => r === "/" },
  { ruta: "/agenda", texto: "Planes", icono: "calendar", activa: (r: string) => r.startsWith("/agenda") || /^\/[a-z0-9-]+\/agenda(\/|$)/.test(r) },
  { ruta: "/comercios", texto: "Explorar", icono: "search", activa: (r: string) => r.startsWith("/comercios") || /^\/[a-z0-9-]+\/(comercios|abierto-ahora)(\/|$)/.test(r) },
  { ruta: "/pueblos", texto: "Pueblos", icono: "compass", activa: (r: string) => r.startsWith("/pueblos") },
];

// Barra inferior del móvil con las cuatro secciones públicas; marca la actual. No se muestra en el panel.
export function NavegacionInferior() {
  const ruta = usePathname();
  if (ruta.startsWith("/admin")) return null;
  return <nav className="nav-inferior" aria-label="Secciones">
    {SECCIONES.map(s => <Link key={s.ruta} href={s.ruta} aria-current={s.activa(ruta) ? "page" : undefined}><Icono nombre={s.icono} size={22}/>{s.texto}</Link>)}
  </nav>;
}
