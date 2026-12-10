import { Icono } from "./Icono";

// Envía una búsqueda nativa que funciona también sin JavaScript y sugiere ejemplos frecuentes.
export function Buscador({ valor = "", municipio = "el-molar" }: { valor?: string; municipio?: string }) {
  return <form action="/comercios" className="buscador" role="search">
    <label htmlFor="buscar-inicio" className="sr-only">Buscar negocios por nombre</label>
    <Icono nombre="search" />
    <input id="buscar-inicio" name="buscar" defaultValue={valor} maxLength={120} placeholder="Busca un bar, un taller, una farmacia…" enterKeyHint="search"/>
    <input type="hidden" name="municipio" value={municipio} />
    <button className="button" type="submit">Buscar</button>
  </form>;
}
