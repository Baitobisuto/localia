import Link from "next/link";
import type { Carrera } from "@/lib/types";
import { avisoEstado, diaYMes, textoFechaEvento } from "@/lib/agenda";
import { TEXTO_INSCRIPCION, nombreDisciplina, recorridosCompetitivos, resumenDistancias, rutaFicha, textoPrecioRecorrido } from "@/lib/carreras";
import { Icono } from "../Icono";

// Tarjeta de carrera: fecha, nombre (único enlace a la ficha), lugar, disciplina, distancias publicadas, desde qué precio,
// estado de inscripción y, en búsquedas por radio, la distancia en línea recta. Sin datos inventados ni urgencias falsas.
export function TarjetaCarrera({ carrera: c }: { carrera: Carrera }) {
  const fecha = diaYMes(c.fechaInicio);
  const aviso = avisoEstado(c);
  const distancias = resumenDistancias(c);
  const precios = recorridosCompetitivos(c).filter(r => r.precioMin != null).map(r => r.precioMin!);
  const desde = precios.length ? textoPrecioRecorrido({ precioMin: Math.min(...precios), precioMax: null }) : undefined;
  return <article className="cr-tarjeta">
    <div className="cr-fecha" aria-hidden="true"><small>{fecha.semana}</small><strong>{fecha.dia}</strong><small>{fecha.mes}</small></div>
    <div className="cr-cuerpo">
      <p className="cr-meta"><span className={`cr-disciplina cr-${(c.disciplina ?? "pie").toLowerCase()}`}>{nombreDisciplina(c.disciplina)}</span>
        {c.tematicas.includes("nocturna") && <span className="cr-etiqueta">Nocturna</span>}
        {c.tematicas.includes("san-silvestre") && <span className="cr-etiqueta">San Silvestre</span>}
        {c.tematicas.includes("solidaria") && <span className="cr-etiqueta">Solidaria</span>}
        {c.tematicas.includes("infantil") && <span className="cr-etiqueta">Infantil</span>}
        {!c.fechaConfirmada && <span className="cr-etiqueta cr-provisional">Fecha provisional</span>}</p>
      <h3><Link href={rutaFicha(c)}>{c.titulo}</Link></h3>
      {aviso && <p className="cr-aviso" role="note">{aviso}</p>}
      <p className="cr-linea"><Icono nombre="calendar" size={15}/><span>{textoFechaEvento({ ...c, horaFin: null })}</span></p>
      <p className="cr-linea"><Icono nombre="pin" size={15}/><span>{[c.nucleo, c.municipio.nombre, c.provincia?.nombre].filter(Boolean).join(", ")}
        {c.distanciaKm != null && <> · a {c.distanciaKm.toLocaleString("es-ES")} km en línea recta{c.ubicacionAproximada ? " (centro del pueblo)" : ""}</>}</span></p>
      <ul className="cr-datos">
        {distancias && <li>{distancias}</li>}
        {desde && <li>Desde {desde}</li>}
        <li className={`cr-inscripcion cr-ins-${c.estadoInscripcion.toLowerCase()}`}>{TEXTO_INSCRIPCION[c.estadoInscripcion]}</li>
      </ul>
    </div>
  </article>;
}
