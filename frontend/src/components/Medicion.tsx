"use client";

import { useEffect } from "react";
import { usePathname } from "next/navigation";
import { medir, type EventoMetrica, type TipoMetrica } from "@/lib/medicion";

// Vistas de página en cada navegación y clics en enlaces marcados con data-medir. El objetivo (negocio, evento o campaña)
// se toma del contenedor más cercano con data-medir-comercio / data-medir-evento / data-medir-campana. El panel no se mide.
export function Medicion() {
  const ruta = usePathname();
  useEffect(() => {
    if (!ruta.startsWith("/admin")) medir({ tipo: "VISTA_PAGINA" });
  }, [ruta]);
  useEffect(() => {
    const alPulsar = (e: MouseEvent) => {
      const enlace = (e.target as Element | null)?.closest?.("a[data-medir]");
      if (!enlace) return;
      const tipo = enlace.getAttribute("data-medir") as TipoMetrica;
      const comercio = enlace.closest("[data-medir-comercio]")?.getAttribute("data-medir-comercio");
      const evento = enlace.closest("[data-medir-evento]")?.getAttribute("data-medir-evento");
      const campana = enlace.closest("[data-medir-campana]")?.getAttribute("data-medir-campana");
      medir({ tipo, ...(comercio ? { comercioId: Number(comercio) } : {}), ...(evento ? { eventoId: Number(evento) } : {}), ...(campana ? { campanaId: Number(campana) } : {}) });
    };
    document.addEventListener("click", alPulsar, { capture: true });
    return () => document.removeEventListener("click", alPulsar, { capture: true });
  }, []);
  return null;
}

// Registra una vista concreta (ficha, evento, municipio, búsqueda o impresión de promoción) una vez por montaje.
export function MedirVista(evento: EventoMetrica) {
  const clave = JSON.stringify(evento);
  useEffect(() => { medir(JSON.parse(clave) as EventoMetrica); }, [clave]);
  return null;
}
