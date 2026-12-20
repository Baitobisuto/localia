import Link from "next/link";
import { redirect } from "next/navigation";
import { compararRecorridos } from "@/lib/api";
import { TEXTO_INSCRIPCION, desnivelPorKm, nombreDisciplina, rutaFicha, textoDesnivel, textoDistancia, textoHora, textoPrecioRecorrido } from "@/lib/carreras";
import { textoFechaEvento } from "@/lib/agenda";
import { urlPublica, formatearFecha } from "@/lib/enlaces";
import { crearMetadata } from "@/lib/seo";
import type { Carrera, Recorrido } from "@/lib/types";
import { FotoCarrera } from "@/components/carreras/FotoCarrera";

export const dynamic = "force-dynamic";
type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };

// El comparador no se indexa: sus combinaciones no son contenido propio.
export function generateMetadata() {
  return crearMetadata("Comparar recorridos de carreras", "Compara hasta tres recorridos: fecha, distancia, desnivel, precio e inscripción.", "/carreras/comparar", false);
}

type Fila = { titulo: string; valor: (c: Carrera, r: Recorrido) => React.ReactNode };
const FILAS: Fila[] = [
  { titulo: "Fecha", valor: c => textoFechaEvento({ ...c, horaInicio: null, horaFin: null }) },
  { titulo: "Salida", valor: (c, r) => textoHora(r.horaSalida) ?? textoHora(c.horaInicio) ?? "No publicada" },
  { titulo: "Lugar", valor: c => [c.lugar, c.nucleo, c.municipio.nombre, c.provincia?.nombre].filter(Boolean).join(", ") },
  { titulo: "Tipo", valor: c => c.disciplina ? nombreDisciplina(c.disciplina) : "No publicado" },
  { titulo: "Distancia", valor: (_, r) => <>{textoDistancia(r)}{r.nota && <small>{r.nota}</small>}</> },
  { titulo: "Desnivel positivo", valor: (_, r) => textoDesnivel(r) },
  { titulo: "Desnivel por km", valor: (_, r) => { const v = desnivelPorKm(r); return v === undefined ? "Sin datos suficientes" : <>{v} m/km <small>Calculado por ProxiMolar</small></>; } },
  { titulo: "Terreno", valor: (_, r) => r.terreno ?? "No publicado" },
  { titulo: "Precio", valor: (_, r) => <>{textoPrecioRecorrido(r)}{r.notaPrecio && <small>{r.notaPrecio}</small>}</> },
  { titulo: "Inscripción", valor: c => TEXTO_INSCRIPCION[c.estadoInscripcion] },
  { titulo: "Track oficial (GPX)", valor: (_, r) => { const u = urlPublica(r.urlGpx); return u ? <a href={u} target="_blank" rel="noopener noreferrer">Descargar de la web oficial</a> : "No publicado"; } },
  { titulo: "Verificado", valor: c => { const u = urlPublica(c.fuenteUrl); return <>{c.fechaVerificacion ? formatearFecha(c.fechaVerificacion) : "Sin fecha"}{u && <> · <a href={u} target="_blank" rel="noopener noreferrer">fuente</a></>}</>; } },
];

// Comparador de 2 o 3 recorridos con los datos publicados, unidades homogéneas y «no publicado» explícito. No hay puntuación
// de dificultad: los factores (distancia, desnivel, desnivel por km, terreno) se muestran sin combinarlos.
export default async function Comparar({ searchParams }: Props) {
  const r = (await searchParams).r;
  const ids = typeof r === "string" && /^\d{1,12}(,\d{1,12}){0,2}$/.test(r) ? [...new Set(r.split(",").map(Number))] : [];
  if (typeof r === "string" && ids.length === 0) redirect("/carreras/comparar");
  const carreras = ids.length ? await compararRecorridos(ids.join(",")) : [];
  const columnas = ids.flatMap(id => carreras.flatMap(c => c.recorridos.filter(x => x.id === id && x.modalidad === "CARRERA").map(x => ({ c, r: x }))));
  return <>
    <header className="cr-cabecera"><div className="container"><p className="cr-eyebrow">Hasta tres recorridos</p><h1>Comparar recorridos</h1></div></header>
    <div className="container cr-contenido">
    {columnas.length < 2 ? <section className="cr-vacio">
      <p>Marca «Comparar» en dos o tres recorridos desde la ficha de cada carrera. La selección se guarda solo en este navegador.</p>
      {ids.length > 0 && columnas.length < ids.length && <p role="note">Alguno de los recorridos ya no está publicado o es una marcha no competitiva.</p>}
      <p><Link className="button" href="/carreras">Buscar carreras</Link></p></section>
      : <div className="cr-tabla-envoltorio" tabIndex={0} role="region" aria-label="Tabla comparativa">
        <table className="cr-tabla">
          <caption className="sr-only">Comparación de {columnas.length} recorridos</caption>
          <thead><tr><td/>{columnas.map(({ c, r: x }) => <th key={x.id} scope="col"><FotoCarrera carrera={c} tamanos="240px"/><Link href={rutaFicha(c)}>{c.titulo}</Link><span>{x.nombre}</span>
            {c.estadoEvento !== "PROGRAMADO" && <em>{c.estadoEvento === "CANCELADO" ? "Cancelada" : c.estadoEvento === "APLAZADO" ? "Aplazada" : "Nueva fecha"}</em>}</th>)}</tr></thead>
          <tbody>{FILAS.map(f => <tr key={f.titulo}><th scope="row">{f.titulo}</th>{columnas.map(({ c, r: x }) => <td key={x.id}>{f.valor(c, x)}</td>)}</tr>)}</tbody>
        </table>
      </div>}
    <p className="cr-nota">El desnivel por km es un cálculo a partir de las cifras publicadas por cada organización; no es un dato oficial ni una
      medida de dificultad. Los tracks GPX y los perfiles se enlazan solo si la organización los publica. Las fotos son ilustrativas de cada
      disciplina, no de la carrera.</p>
  </div></>;
}
