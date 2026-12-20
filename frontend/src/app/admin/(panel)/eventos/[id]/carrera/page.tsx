import Link from "next/link";
import { notFound } from "next/navigation";
import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import type { EventoAdmin } from "@/lib/tipos-admin";
import type { Carrera } from "@/lib/types";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { accionCarrera, analizarGpx, guardarCarrera } from "./acciones";

export const metadata = { title: "Datos de carrera" };

type Opcion = { slug: string; nombre: string };
type EstadoCarreraAdmin = { situacion: "REVISADA" | "DETECTADA" | "EXCLUIDA" | "NO_DETECTADA"; carrera: Carrera | null;
  motivoExclusion: string | null; excluidaPor: string | null; series: Opcion[]; nucleos: Opcion[] };

const SITUACION: Record<EstadoCarreraAdmin["situacion"], string> = {
  REVISADA: "Datos de carrera revisados: se publican tal cual en /carreras.",
  DETECTADA: "Detectada por el título como carrera a pie. Aparece en /carreras con «Distancia pendiente de confirmar» hasta que guardes datos revisados.",
  EXCLUIDA: "Excluida de /carreras por decisión editorial.",
  NO_DETECTADA: "El título no parece una carrera a pie. Si lo es, guarda sus datos revisados y aparecerá en /carreras.",
};
const DISCIPLINAS = [["ASFALTO", "Asfalto / urbana"], ["TRAIL", "Trail / montaña"], ["CROSS", "Cross"], ["OBSTACULOS", "Obstáculos"], ["PISTA", "Pista"], ["MIXTA", "Mixta"]];
const INSCRIPCION = [["DESCONOCIDO", "No consta"], ["PROXIMAMENTE", "Próximamente"], ["ABIERTA", "Abierta"], ["CERRADA", "Cerrada"], ["COMPLETA", "Completa (sin plazas)"]];

// Edición de la capa de carrera de un evento: tipo, temáticas, inscripción, recorridos, fuente y fecha de verificación;
// exclusión editorial de detecciones erróneas y análisis de un GPX oficial. Cada guardado queda en la auditoría.
export default async function DatosCarrera({ params }: { params: Promise<{ id: string }> }) {
  const { id: crudo } = await params;
  if (!/^\d{1,12}$/.test(crudo)) notFound();
  const id = Number(crudo);
  let e: EventoAdmin, s: EstadoCarreraAdmin;
  try { [e, s] = await Promise.all([peticionAdmin<EventoAdmin>("GET", `/eventos/${id}`), peticionAdmin<EstadoCarreraAdmin>("GET", `/eventos/${id}/carrera`)]); }
  catch (error) { if (error instanceof ErrorAdmin && error.estado === 404) notFound(); throw error; }
  const c = s.carrera, revisada = s.situacion === "REVISADA";
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  const filas = [...(revisada && c ? c.recorridos : []), ...Array.from({ length: 2 }, () => undefined)].slice(0, 12);
  const nucleo = s.nucleos.find(n => n.nombre === c?.nucleo)?.slug ?? "";
  return <>
    <p><Link href={`/admin/eventos/${id}`}>← {e.titulo}</Link></p>
    <h1>Datos de carrera</h1>
    <p role="status" className="admin-nota">{SITUACION[s.situacion]}{s.situacion === "EXCLUIDA" && s.motivoExclusion && ` Motivo: ${s.motivoExclusion} (${s.excluidaPor}).`}</p>

    {s.situacion === "EXCLUIDA" ? <FormularioAdmin accion={accionCarrera.bind(null, id, "readmitir")} boton="Volver a considerarla carrera" className="admin-acciones"/> : <>
    <section aria-labelledby="t-capa"><h2 id="t-capa">Datos revisados</h2>
      <p className="admin-nota">Rellena solo lo que publica la organización. Lo que no conste, déjalo vacío: se mostrará como «pendiente».</p>
      <FormularioAdmin accion={guardarCarrera.bind(null, id)} boton="Guardar datos de carrera">
        <input type="hidden" name="filas" value={filas.length}/>
        <div className="admin-rejilla">
          <div className="admin-campo"><label htmlFor="disciplina">Tipo</label><select id="disciplina" name="disciplina" defaultValue={c?.disciplina ?? ""}>
            <option value="">No consta</option>{DISCIPLINAS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
          <div className="admin-campo"><label htmlFor="serie">Circuito</label><select id="serie" name="serie" defaultValue={c?.serie?.slug ?? ""}>
            <option value="">Ninguno</option>{s.series.map(o => <option key={o.slug} value={o.slug}>{o.nombre}</option>)}</select></div>
          <div className="admin-campo"><label htmlFor="nucleo">Núcleo de población</label><select id="nucleo" name="nucleo" defaultValue={nucleo}>
            <option value="">El municipio</option>{s.nucleos.map(o => <option key={o.slug} value={o.slug}>{o.nombre}</option>)}</select></div>
          <div className="admin-campo"><label htmlFor="estadoInscripcion">Inscripción</label><select id="estadoInscripcion" name="estadoInscripcion" defaultValue={revisada ? c?.estadoInscripcion : "DESCONOCIDO"}>
            {INSCRIPCION.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
          <div className="admin-campo"><label htmlFor="inscripcionAbre">Abre el</label><input id="inscripcionAbre" name="inscripcionAbre" type="date" defaultValue={c?.inscripcionAbre ?? ""}/></div>
          <div className="admin-campo"><label htmlFor="inscripcionCierra">Cierra el</label><input id="inscripcionCierra" name="inscripcionCierra" type="date" defaultValue={c?.inscripcionCierra ?? ""}/></div>
          <div className="admin-campo"><label htmlFor="inscripcionCierraHora">Hora de cierre</label><input id="inscripcionCierraHora" name="inscripcionCierraHora" type="time" defaultValue={c?.inscripcionCierraHora?.slice(0, 5) ?? ""}/></div>
          <div className="admin-campo"><label htmlFor="urlInscripcion">Enlace de inscripción (https)</label><input id="urlInscripcion" name="urlInscripcion" type="url" defaultValue={c?.urlInscripcion ?? ""}/></div>
          <div className="admin-campo"><label htmlFor="urlReglamento">Reglamento (https)</label><input id="urlReglamento" name="urlReglamento" type="url" defaultValue={c?.urlReglamento ?? ""}/></div>
          <div className="admin-campo"><label htmlFor="urlResultados">Resultados (https)</label><input id="urlResultados" name="urlResultados" type="url" defaultValue={c?.urlResultados ?? ""}/></div>
          <div className="admin-campo"><label htmlFor="nota">Nota visible</label><input id="nota" name="nota" maxLength={300} defaultValue={c?.nota ?? ""}/></div>
        </div>
        <fieldset><legend>Temáticas y fecha</legend>
          {([["nocturna", "Nocturna"], ["solidaria", "Solidaria"], ["infantil", "Con pruebas infantiles"], ["san-silvestre", "San Silvestre"]] as const).map(([t, n]) =>
            <label key={t} className="admin-check"><input type="checkbox" name={t === "san-silvestre" ? "sanSilvestre" : t} defaultChecked={c?.tematicas.includes(t)}/> {n}</label>)}
          <label className="admin-check"><input type="checkbox" name="fechaConfirmada" defaultChecked={revisada && c?.fechaConfirmada}/> Fecha confirmada por la organización</label>
        </fieldset>
        <h3>Recorridos</h3>
        <p className="admin-nota">Deja el nombre vacío para quitar un recorrido. Distancia en km (p. ej. 10 o 21,097); desnivel positivo en metros.</p>
        {filas.map((r, i) => <fieldset key={i} className="admin-rejilla"><legend>{r ? r.nombre : "Nuevo recorrido"}</legend>
          <div className="admin-campo"><label htmlFor={`r${i}_nombre`}>Nombre</label><input id={`r${i}_nombre`} name={`r${i}_nombre`} maxLength={120} defaultValue={r?.nombre ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_modalidad`}>Modalidad</label><select id={`r${i}_modalidad`} name={`r${i}_modalidad`} defaultValue={r?.modalidad ?? "CARRERA"}>
            <option value="CARRERA">Carrera</option><option value="MARCHA">Marcha / andarines</option></select></div>
          <div className="admin-campo"><label htmlFor={`r${i}_km`}>Distancia (km)</label><input id={`r${i}_km`} name={`r${i}_km`} inputMode="decimal" defaultValue={r?.distanciaM != null ? String(r.distanciaM / 1000).replace(".", ",") : ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_desnivel`}>Desnivel + (m)</label><input id={`r${i}_desnivel`} name={`r${i}_desnivel`} inputMode="numeric" defaultValue={r?.desnivelPositivoM ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_hora`}>Salida</label><input id={`r${i}_hora`} name={`r${i}_hora`} type="time" defaultValue={r?.horaSalida?.slice(0, 5) ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_precioMin`}>Precio desde (€)</label><input id={`r${i}_precioMin`} name={`r${i}_precioMin`} inputMode="decimal" defaultValue={r?.precioMin ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_precioMax`}>Precio hasta (€)</label><input id={`r${i}_precioMax`} name={`r${i}_precioMax`} inputMode="decimal" defaultValue={r?.precioMax ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_notaPrecio`}>Nota de precio</label><input id={`r${i}_notaPrecio`} name={`r${i}_notaPrecio`} maxLength={300} defaultValue={r?.notaPrecio ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_terreno`}>Terreno</label><input id={`r${i}_terreno`} name={`r${i}_terreno`} maxLength={120} defaultValue={r?.terreno ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_urlGpx`}>GPX oficial (https)</label><input id={`r${i}_urlGpx`} name={`r${i}_urlGpx`} type="url" defaultValue={r?.urlGpx ?? ""}/></div>
          <div className="admin-campo"><label htmlFor={`r${i}_nota`}>Nota</label><input id={`r${i}_nota`} name={`r${i}_nota`} maxLength={300} defaultValue={r?.nota ?? ""}/></div>
        </fieldset>)}
        <div className="admin-rejilla">
          <div className="admin-campo"><label htmlFor="fuenteUrl">Fuente oficial consultada (https, obligatoria)</label><input id="fuenteUrl" name="fuenteUrl" type="url" required defaultValue={revisada ? c?.fuenteUrl ?? "" : ""}/></div>
          <div className="admin-campo"><label htmlFor="fechaVerificacion">Fecha de verificación</label><input id="fechaVerificacion" name="fechaVerificacion" type="date" required max={hoy} defaultValue={hoy}/></div>
        </div>
      </FormularioAdmin>
    </section>

    <section aria-labelledby="t-gpx"><h2 id="t-gpx">Analizar un GPX oficial</h2>
      <p className="admin-nota">Calcula distancia y desnivel de un GPX de la organización (o con su permiso). No se guarda el fichero; tú decides qué cifras publicar.</p>
      <FormularioAdmin accion={analizarGpx} boton="Analizar GPX">
        <div className="admin-campo"><label htmlFor="gpx">Fichero GPX (máx. 5 MB)</label><input id="gpx" name="gpx" type="file" accept=".gpx,application/gpx+xml,application/xml,text/xml" required/></div>
      </FormularioAdmin>
    </section>

    <section aria-labelledby="t-otras"><h2 id="t-otras">Otras acciones</h2>
      {revisada ? <FormularioAdmin accion={accionCarrera.bind(null, id, "retirar")} boton="Retirar datos de carrera" peligro className="admin-acciones"
        confirmar="Se borrarán los datos de carrera y sus recorridos (el evento sigue en la agenda). ¿Continuar?"/>
        : <FormularioAdmin accion={accionCarrera.bind(null, id, "excluir")} boton="No es una carrera a pie" className="admin-acciones" confirmar="Dejará de aparecer en /carreras. ¿Continuar?">
          <div className="admin-campo"><label htmlFor="motivo">Motivo</label><input id="motivo" name="motivo" required maxLength={300} placeholder="p. ej. Es una marcha en bici"/></div>
        </FormularioAdmin>}
    </section></>}
  </>;
}
