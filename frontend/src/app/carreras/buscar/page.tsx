import Link from "next/link";
import { permanentRedirect, redirect } from "next/navigation";
import { BuscadorCarreras } from "@/components/carreras/BuscadorCarreras";
import { ListadoCarreras } from "@/components/carreras/ListadoCarreras";
import { buscarCarreras, buscarMunicipiosOficiales, ErrorApi, obtenerIndiceCarreras } from "@/lib/api";
import { busquedaPorRadio, consultaBusqueda, landingEquivalente, leerBusqueda, normalizarTexto, opcionesLugar, resolverTextoLugar, urlBusqueda } from "@/lib/carreras";
import { crearMetadata } from "@/lib/seo";
import { MigasPan } from "@/components/MigasPan";
import { HeroCarreras } from "@/components/carreras/HeroCarreras";

export const dynamic = "force-dynamic";
type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };

// Las búsquedas libres no se indexan (noindex, follow) y su canonical es la portada de carreras: las combinaciones
// indexables son solo las landings curadas, a las que se redirige cuando la búsqueda equivale exactamente a una.
export function generateMetadata() {
  return crearMetadata("Buscar carreras", "Busca carreras por lugar, radio, fecha, tipo y distancia.", "/carreras", false);
}

// Búsqueda con filtros normalizados: los parámetros desconocidos o vacíos se eliminan con una redirección a la URL limpia
// (compartible y estable para volver atrás).
export default async function BuscarCarreras({ searchParams }: Props) {
  const crudos = await searchParams;
  const b = leerBusqueda(crudos);
  const indice = await obtenerIndiceCarreras();
  // Texto libre en «Dónde» sin lugar elegido: se resuelve contra el índice y la geografía oficial (todas las poblaciones).
  const q = typeof crudos.q === "string" ? crudos.q.trim().slice(0, 80) : "";
  let aviso: string | undefined;
  if (q && !b.lugar && b.lat === undefined) {
    const opciones = opcionesLugar(indice);
    let oficiales: Awaited<ReturnType<typeof buscarMunicipiosOficiales>> = [];
    if (normalizarTexto(q).length >= 2 && !resolverTextoLugar(q, opciones).lugar) {
      try { oficiales = await buscarMunicipiosOficiales(q); } catch { /* sin geografía: se busca en toda España */ }
    }
    const r = resolverTextoLugar(q, opciones, oficiales);
    if (r.lugar && !r.aviso) redirect(urlBusqueda({ ...b, lugar: r.lugar }));
    if (r.lugar) b.lugar = r.lugar;
    aviso = r.aviso ?? (r.lugar ? undefined : `No reconocemos «${q}» como un lugar de España. Mostramos todas las carreras; elige un lugar de la lista.`);
  }
  const curada = landingEquivalente(b, indice);
  if (curada && !aviso) permanentRedirect(curada);
  const limpia = urlBusqueda(b);
  const actual = new URLSearchParams(Object.entries(crudos).flatMap(([k, v]) => typeof v === "string" ? [[k, v]] : [])).toString();
  if (!aviso && limpia !== `/carreras/buscar?${actual}`) redirect(limpia);
  let r;
  try { r = await buscarCarreras(consultaBusqueda(b)); }
  catch (error) {
    if (error instanceof ErrorApi && error.estado === 404) return <Aviso texto="No encontramos ese lugar de origen. Elige otro en el buscador." opciones={opcionesLugar(indice)} b={b}/>;
    throw error;
  }
  if (b.pagina > 1 && b.pagina > r.totalPaginas) redirect(urlBusqueda(b, 1));
  const radio = busquedaPorRadio(b);
  return <>
    <HeroCarreras compacta>
      <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: "Carreras", ruta: "/carreras" }, { nombre: "Búsqueda", ruta: limpia }]}/>
      <h1>{r.total} {r.total === 1 ? "carrera encontrada" : "carreras encontradas"}</h1>
      {aviso && <p className="lead" role="status">{aviso}</p>}
      {r.origen && <p className="lead">A {r.origen.radioKm} km o menos de {r.origen.nombre}, en línea recta (no por carretera). Cuando la salida
        no está publicada se usa el centro del pueblo.</p>}
      {b.radio && !radio && <p className="lead">Para buscar alrededor elige un pueblo concreto o usa tu ubicación; se muestran las carreras del ámbito elegido.</p>}
    </HeroCarreras>
    <div className="container cr-buscador-zona"><BuscadorCarreras opciones={opcionesLugar(indice)} valores={b} compacto/></div>
    <div className="container cr-contenido">
      {radio && r.sinUbicacion > 0 && <p className="cr-nota" role="note">{r.sinUbicacion} {r.sinUbicacion === 1 ? "carrera que cumple" : "carreras que cumplen"} los demás
        filtros no {r.sinUbicacion === 1 ? "tiene" : "tienen"} ubicación conocida y no se {r.sinUbicacion === 1 ? "puede" : "pueden"} incluir en una búsqueda por distancia.{" "}
        <Link href={urlBusqueda({ ...b, radio: undefined, lat: undefined, lon: undefined, orden: undefined, pagina: 1 })}>Ver sin radio</Link></p>}
      {r.total === 0 ? <section className="cr-vacio"><h2>No hay carreras con estos filtros</h2>
        <p>Prueba a ampliar las fechas, el radio o quitar la distancia. Solo publicamos carreras comprobadas en una fuente oficial.</p>
        <p><Link className="button" href="/carreras">Ver todas las carreras</Link></p></section>
        : <ListadoCarreras carreras={r.elementos} pagina={b.pagina} totalPaginas={r.totalPaginas} enlacePagina={n => urlBusqueda(b, n)} agrupar={b.orden !== "distancia"}/>}
    </div>
  </>;
}

// Aviso de lugar no encontrado con la cabecera compacta y el buscador para elegir otro.
function Aviso({ texto, opciones, b }: { texto: string; opciones: ReturnType<typeof opcionesLugar>; b: ReturnType<typeof leerBusqueda> }) {
  return <><HeroCarreras compacta><h1>Buscar carreras</h1><p className="lead" role="alert">{texto}</p></HeroCarreras>
    <div className="container cr-buscador-zona"><BuscadorCarreras opciones={opciones} valores={{ ...b, lugar: undefined }} compacto/></div></>;
}
