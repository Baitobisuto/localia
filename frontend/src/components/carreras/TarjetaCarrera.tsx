import Link from "next/link";
import type { Carrera } from "@/lib/types";
import { avisoEstado, diaYMes, textoFechaEvento } from "@/lib/agenda";
import { TEXTO_INSCRIPCION, nombreDisciplina, recorridosCompetitivos, resumenDistancias, rutaFicha, textoPrecioRecorrido } from "@/lib/carreras";
import { Icono } from "../Icono";
import { FotoCarrera } from "./FotoCarrera";

const numero = new Intl.NumberFormat("es-ES");

// Desnivel positivo publicado para la tarjeta: el único recorrido con dato o «hasta» el mayor; nada si no consta.
function resumenDesnivel(c: Carrera): string | undefined {
  const valores = recorridosCompetitivos(c).map(r => r.desnivelPositivoM).filter((v): v is number => v != null && v > 0);
  if (!valores.length) return undefined;
  const max = Math.max(...valores);
  return `${valores.length > 1 ? "hasta " : ""}${numero.format(max)} m+`;
}

// Tarjeta de carrera: portada 16:9 (foto ilustrativa de su disciplina) con un indicador de fecha compacto; debajo, tipo,
// nombre (único enlace a la ficha), lugar, fecha, distancias, desnivel y precio publicados, y estado de inscripción. En
// búsquedas por radio, la distancia en línea recta. Sin datos inventados ni urgencias falsas.
export function TarjetaCarrera({ carrera: c }: { carrera: Carrera }) {
  const fecha = diaYMes(c.fechaInicio);
  const aviso = avisoEstado(c);
  const distancias = resumenDistancias(c);
  const desnivel = resumenDesnivel(c);
  const precios = recorridosCompetitivos(c).filter(r => r.precioMin != null).map(r => r.precioMin!);
  const desde = precios.length ? textoPrecioRecorrido({ precioMin: Math.min(...precios), precioMax: null }) : undefined;
  const etiquetas = [c.tematicas.includes("nocturna") && "Nocturna", c.tematicas.includes("san-silvestre") && "San Silvestre",
    c.tematicas.includes("solidaria") && "Solidaria", c.tematicas.includes("infantil") && "Infantil"].filter(Boolean) as string[];
  return <article className="cr-tarjeta">
    <div className="cr-tarjeta-media">
      <FotoCarrera carrera={c}/>
      <span className="cr-fecha" aria-hidden="true"><small>{fecha.semana}</small><strong>{fecha.dia}</strong><small>{fecha.mes}</small></span>
    </div>
    <div className="cr-cuerpo">
      <p className="cr-meta"><span className={`cr-disciplina cr-${(c.disciplina ?? "pie").toLowerCase()}`}>{nombreDisciplina(c.disciplina)}</span>
        {etiquetas.map(t => <span key={t} className="cr-etiqueta">{t}</span>)}
        {!c.fechaConfirmada && <span className="cr-etiqueta cr-provisional">Fecha provisional</span>}</p>
      <h3><Link href={rutaFicha(c)}>{c.titulo}</Link></h3>
      {aviso && <p className="cr-aviso" role="note">{aviso}</p>}
      <p className="cr-linea"><Icono nombre="pin" size={15}/><span>{[c.nucleo, c.municipio.nombre, c.provincia?.nombre].filter(Boolean).join(", ")}
        {c.distanciaKm != null && <> · a {c.distanciaKm.toLocaleString("es-ES")} km en línea recta{c.ubicacionAproximada ? " (centro del pueblo)" : ""}</>}</span></p>
      <p className="cr-linea"><Icono nombre="calendar" size={15}/><span>{textoFechaEvento({ ...c, horaFin: null })}</span></p>
      {(distancias || desnivel || desde) && <ul className="cr-datos" aria-label="Datos publicados">
        {distancias && <li><span className="sr-only">Distancias: </span>{distancias}</li>}
        {desnivel && <li><span className="sr-only">Desnivel positivo: </span>{desnivel}</li>}
        {desde && <li>Desde {desde}</li>}
      </ul>}
      <p className={`cr-inscripcion cr-ins-${c.estadoInscripcion.toLowerCase()}`}>{TEXTO_INSCRIPCION[c.estadoInscripcion]}</p>
    </div>
  </article>;
}
