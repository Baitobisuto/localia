import Link from "next/link";
import type { Carrera } from "@/lib/types";
import { FormularioRecordatorios } from "./FormularioRecordatorios";
import { DISTANCIA_PENDIENTE, TEXTO_INSCRIPCION, desnivelPorKm, opcionesAvisos, enlacesCalendario, nombreDisciplina, rutaFicha, textoDesnivel, textoDistancia, textoHora, textoPrecioRecorrido } from "@/lib/carreras";
import { formatearFecha, urlPublica } from "@/lib/enlaces";
import { Icono } from "../Icono";
import { BarraComparar, BotonGuardar, CasillaComparar } from "./AccionesCarrera";

// Datos de carrera de una ficha: inscripción oficial, recorridos con sus cifras publicadas (y «no publicado» cuando falta),
// comparar, guardar y calendario por recorrido en un clic. Fuente y fecha de verificación siempre visibles.
export function BloqueCarrera({ carrera: c }: { carrera: Carrera }) {
  const inscripcion = urlPublica(c.urlInscripcion), reglamento = urlPublica(c.urlReglamento), resultados = urlPublica(c.urlResultados), fuente = urlPublica(c.fuenteUrl);
  const vigente = !c.terminado && c.estadoEvento !== "CANCELADO";
  const ics = (id: number, avisos = false) => `${rutaFicha(c)}/calendario.ics?recorrido=${id}${avisos ? "&avisos=1" : ""}`;
  const plazo = [c.inscripcionAbre && `abre el ${formatearFecha(c.inscripcionAbre)}`,
    c.inscripcionCierra && `cierra el ${formatearFecha(c.inscripcionCierra)}${c.inscripcionCierraHora ? ` a las ${textoHora(c.inscripcionCierraHora)}` : ""}`].filter(Boolean).join(" y ");
  return <section className="cr-bloque" aria-labelledby="t-carrera">
    <h2 id="t-carrera">La carrera</h2>
    <ul className="cr-chips">
      <li>{nombreDisciplina(c.disciplina)}</li>
      {c.serie && <li><Link href={`/carreras/circuito/${c.serie.slug}`}>{c.serie.nombre}</Link></li>}
      {c.tematicas.map(t => <li key={t}>{t === "san-silvestre" ? "San Silvestre" : t.charAt(0).toUpperCase() + t.slice(1)}</li>)}
      {c.datosRevisados && <li>{c.fechaConfirmada ? "Fecha publicada por la organización" : "Fecha provisional"}</li>}
    </ul>
    <p className={`cr-inscripcion cr-ins-${c.estadoInscripcion.toLowerCase()}`}><strong>{TEXTO_INSCRIPCION[c.estadoInscripcion]}</strong>{plazo && ` · ${plazo}`}</p>
    {c.nota && <p className="cr-nota">{c.nota}</p>}
    <div className="fe-acciones">
      {vigente && inscripcion && <a className="button" data-medir="CLIC_INSCRIPCION" href={inscripcion} target="_blank" rel="noopener noreferrer">Inscripción oficial<Icono nombre="external" size={16}/></a>}
      {reglamento && <a className="button button-outline" href={reglamento} target="_blank" rel="noopener noreferrer">Reglamento<Icono nombre="external" size={16}/></a>}
      {resultados && <a className="button button-outline" href={resultados} target="_blank" rel="noopener noreferrer">Resultados<Icono nombre="external" size={16}/></a>}
      <BotonGuardar carrera={{ eventoId: c.eventoId, ruta: rutaFicha(c), titulo: c.titulo, fecha: c.fechaInicio, lugar: [c.nucleo, c.municipio.nombre].filter(Boolean).join(", ") }}/>
    </div>
    {vigente && <FormularioRecordatorios eventoId={c.eventoId} opciones={opcionesAvisos(c)}/>}
    {c.recorridos.length === 0 && <p className="cr-pendiente"><strong>{DISTANCIA_PENDIENTE}.</strong>{" "}
      {c.datosRevisados ? "La organización aún no ha publicado los recorridos." : "Aún no hemos revisado los recorridos, precios ni el plazo de inscripción de esta edición: consulta la información oficial."}</p>}
    {c.recorridos.length > 0 && <>
      <h3>Recorridos</h3>
      <ul className="cr-recorridos">{c.recorridos.map(r => {
        const pkm = desnivelPorKm(r);
        const enlaces = enlacesCalendario(c, r);
        const gpx = urlPublica(r.urlGpx);
        return <li key={r.id} id={`recorrido-${r.id}`} className="cr-recorrido">
          <div className="cr-recorrido-cabecera"><h4>{r.nombre}</h4>
            {r.modalidad === "MARCHA" ? <span className="cr-etiqueta">Marcha no competitiva</span> : <CasillaComparar id={r.id} etiqueta={`${c.titulo} · ${r.nombre}`}/>}</div>
          <dl className="cr-cifras">
            <div><dt>Distancia</dt><dd>{textoDistancia(r)}</dd></div>
            <div><dt>Desnivel +</dt><dd>{textoDesnivel(r)}{pkm !== undefined && <small> ({pkm} m/km, calculado)</small>}</dd></div>
            <div><dt>Salida</dt><dd>{textoHora(r.horaSalida) ?? "No publicada"}</dd></div>
            <div><dt>Precio</dt><dd>{textoPrecioRecorrido(r)}</dd></div>
          </dl>
          {(r.nota || r.notaPrecio || r.terreno) && <p className="cr-nota">{[r.nota, r.terreno && `Terreno: ${r.terreno}.`, r.notaPrecio].filter(Boolean).join(" ")}</p>}
          <p className="cr-recorrido-acciones">
            {gpx && <a href={gpx} target="_blank" rel="noopener noreferrer"><Icono nombre="download" size={15}/>Track oficial (GPX)</a>}
            {vigente && <>
              <a href={ics(r.id)} download><Icono nombre="calendar" size={15}/>Añadir al calendario</a>
              <a href={ics(r.id, true)} download>Con avisos 7 días y 1 día antes</a>
              <a href={enlaces.google} target="_blank" rel="noopener noreferrer">Google Calendar</a>
              <a href={enlaces.outlook} target="_blank" rel="noopener noreferrer">Outlook</a>
            </>}
          </p>
        </li>;
      })}</ul>
      {vigente && <p className="cr-ayuda">«Añadir al calendario» descarga un archivo .ics que abren Apple Calendar, Outlook y Google Calendar. Es una copia:
        si la organización cambia la fecha, no se actualiza sola. Los avisos dependen de cada aplicación.</p>}
    </>}
    <p className="fuente-evento"><Icono nombre="info" size={16}/><span>{c.datosRevisados ? "Datos de carrera comprobados" : "Evento consultado"}
      {c.fechaVerificacion && <> el {formatearFecha(c.fechaVerificacion)}</>}
      {fuente && <> en <a href={fuente} target="_blank" rel="noopener noreferrer">{new URL(fuente).hostname}</a></>}. Confirma siempre en la web oficial.</span></p>
    <nav className="cr-relacionados" aria-label="Más carreras"><ul>
      {c.provincia && <li><Link href={`/carreras/${c.provincia.slug}`}>Más carreras en {c.provincia.nombre}</Link></li>}
      {c.serie && <li><Link href={`/carreras/circuito/${c.serie.slug}`}>Calendario del {c.serie.nombre}</Link></li>}
      <li><Link href="/carreras">Buscar carreras</Link></li>
    </ul></nav>
    <BarraComparar/>
  </section>;
}
