import { esFotoReal } from "@/lib/enlaces";
import { portadasDeLista } from "@/lib/imagenes-comercios";
import type { ComercioResumen } from "@/lib/types";
import { TarjetaComercio } from "./TarjetaComercio";

// Rejilla de tarjetas de negocios: reparte las fotos ilustrativas entre los negocios sin foto real para que las tarjetas
// de una misma lista no repitan imagen mientras haya variantes de su tipo (asignación estable para el mismo orden).
export function RejillaComercios({ comercios, ahora }: { comercios: ComercioResumen[]; ahora?: Date }) {
  const portadas = portadasDeLista(comercios.filter(c => !esFotoReal(c.imagenPrincipal)));
  return <div className="business-grid">
    {comercios.map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora} portada={portadas.get(c.id)}/>)}
  </div>;
}
