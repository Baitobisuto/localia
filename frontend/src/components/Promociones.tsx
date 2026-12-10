import { obtenerPromociones } from "@/lib/api";
import { MedirVista } from "@/components/Medicion";
import { TarjetaComercio } from "@/components/TarjetaComercio";
import { TarjetaEvento } from "@/components/TarjetaEvento";

const EXPLICACION = {
  EDITORIAL: "Selección del equipo de ProxiMolar.",
  PROMOCION: "Posición promocionada por ProxiMolar, sin coste para el negocio.",
  PATROCINADO: "Contenido patrocinado.",
} as const;

// Posiciones promocionadas de una ubicación, siempre con su etiqueta visible y separadas de las listas por popularidad.
// Si la API falla o no hay campañas vigentes, no se pinta nada.
export async function Promociones({ ubicacion, municipio = "", categoria = "", contenedor = true }:
  { ubicacion: "INICIO" | "MUNICIPIO" | "CATEGORIA" | "AGENDA"; municipio?: string; categoria?: string; contenedor?: boolean }) {
  const promociones = await obtenerPromociones(ubicacion, municipio, categoria).catch(() => []);
  if (!promociones.length) return null;
  return <section className={`${contenedor ? "container " : ""}seccion promociones`} aria-labelledby={`promociones-${ubicacion}`}>
    <h2 id={`promociones-${ubicacion}`} className="sr-only">Recomendaciones y promociones</h2>
    <div className="business-grid">{promociones.map(p => <div key={p.campanaId} className="promocion" data-medir-campana={p.campanaId}>
      <MedirVista tipo="IMPRESION_PROMOCION" campanaId={p.campanaId}/>
      <p className="promocion-etiqueta"><span className="pill">{p.etiqueta}</span> <span className="small-note">{EXPLICACION[p.tipo]}</span></p>
      {p.comercio ? <TarjetaComercio comercio={p.comercio} campana={p.campanaId}/> : p.evento ? <TarjetaEvento evento={p.evento} campana={p.campanaId}/> : null}
    </div>)}</div>
  </section>;
}
