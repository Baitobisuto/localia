import Link from "next/link";
import { MigasPan } from "@/components/MigasPan";
import { FOTOS } from "@/lib/fotos";
import { FOTOS_PUEBLOS } from "@/lib/fotos-pueblos";
import { FOTOS_CARRERAS_PROPIAS } from "@/lib/fotos-carreras";
import { FOTOS_COMERCIOS } from "@/lib/imagenes-comercios";
import { crearMetadata } from "@/lib/seo";

export const metadata = crearMetadata("Créditos de las fotografías", "Autoría, licencia y procedencia de las fotografías que usa ProxiMolar.", "/creditos-fotos", false);

const NOMBRES: Record<string, string> = {
  "carreras-populares": "Carreras populares", conciertos: "Conciertos", villancicos: "Villancicos y coros", "belenes-vivientes": "Belenes vivientes",
  "mercadillos-navidenos": "Mercadillos navideños", mercadillos: "Mercadillos", teatro: "Teatro", cine: "Cine", senderismo: "Senderismo",
  fiestas: "Fiestas", cabalgata: "Cabalgatas de Reyes", gastronomia: "Gastronomía", "actividades-infantiles": "Actividades infantiles",
  exposiciones: "Exposiciones", lectura: "Lectura", gimnasia: "Gimnasia", pueblos: "Pueblos",
  "carreras-trail": "Carreras: trail y montaña", "carreras-asfalto": "Carreras: asfalto", "carreras-maraton": "Carreras: maratón y media maratón",
  "carreras-nocturna": "Carreras: nocturnas", "carreras-cross": "Carreras: cross", "carreras-obstaculos": "Carreras: obstáculos",
};

// Créditos de todas las fotos de la biblioteca local (atribución exigida por las licencias CC BY y CC BY-SA). Las
// temáticas y las de carreras son ilustrativas: no muestran los planes ni las carreras concretas.
export default function CreditosFotos() {
  const grupos = [...new Set(FOTOS.map(f => f.subtipo))].map(s => ({ subtipo: s, fotos: FOTOS.filter(f => f.subtipo === s) }));
  if (FOTOS_PUEBLOS.length) grupos.push({ subtipo: "pueblos", fotos: FOTOS_PUEBLOS });
  for (const s of [...new Set(FOTOS_CARRERAS_PROPIAS.map(f => f.subtipo))]) grupos.push({ subtipo: s, fotos: FOTOS_CARRERAS_PROPIAS.filter(f => f.subtipo === s) });
  return <div className="container section creditos-fotos">
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: "Créditos de las fotos", ruta: "/creditos-fotos" }]}/>
    <h1>Créditos de las fotografías</h1>
    <p className="lead">Cuando un plan no tiene cartel o foto propia con permiso de uso, mostramos una <strong>foto ilustrativa</strong> de su tipo de
      actividad, marcada como tal: no corresponde a ese plan. Lo mismo ocurre con las carreras: la foto ilustra su disciplina, no la carrera. Todas proceden de Wikimedia Commons con licencias libres y se citan aquí con su autor,
      licencia y origen. Las fotos de pueblos sí muestran el lugar. Los negocios sin foto propia autorizada muestran una foto
      ilustrativa de su tipo de negocio, que tampoco muestra el establecimiento.</p>
    <p>¿Eres autor de alguna y quieres cambiar cómo se te cita? <Link className="text-link" href="/alta-comercio?motivo=fotos">Escríbenos</Link>.</p>
    <section aria-labelledby="c-comercios" className="seccion">
      <h2 id="c-comercios">Negocios (fotos ilustrativas por tipo de negocio)</h2>
      <p>Se muestran en las fichas sin foto propia autorizada. No corresponden a ningún negocio del directorio.</p>
      <ul className="creditos-lista">{FOTOS_COMERCIOS.map(f => <li key={f.id}>
        {/* eslint-disable-next-line @next/next/no-img-element -- miniatura local ya optimizada. */}
        <img src={f.miniatura} alt={f.alt} width={320} height={213} loading="lazy" decoding="async"/>
        <p><strong>{f.alt}</strong><br/>
          <a href={f.fuente} target="_blank" rel="noopener noreferrer">{f.tituloOriginal}</a>, de {f.autor ?? "autor desconocido"},{" "}
          {f.licenciaUrl ? <a href={f.licenciaUrl} target="_blank" rel="noopener noreferrer license">{f.licencia}</a> : f.licencia}.
          Redimensionada y convertida a WebP por Wikimedia Commons.</p>
      </li>)}</ul>
    </section>
    {grupos.map(g => <section key={g.subtipo} aria-labelledby={`c-${g.subtipo}`} className="seccion">
      <h2 id={`c-${g.subtipo}`}>{NOMBRES[g.subtipo] ?? g.subtipo}</h2>
      <ul className="creditos-lista">{g.fotos.map(f => <li key={f.id}>
        {/* eslint-disable-next-line @next/next/no-img-element -- miniatura local ya optimizada. */}
        <img src={f.archivo.replace(/-1280\.webp$/, "-640.webp")} alt={f.alt} width={320} height={213} loading="lazy" decoding="async"/>
        <p><strong>{f.alt}</strong><br/>
          <a href={f.fuente} target="_blank" rel="noopener noreferrer">{f.tituloOriginal}</a>, de {f.autor ?? "autor desconocido"},{" "}
          {f.licenciaUrl ? <a href={f.licenciaUrl} target="_blank" rel="noopener noreferrer license">{f.licencia}</a> : f.licencia}.
          {f.subtipo.startsWith("carreras-") ? "Recortada a 16:9, redimensionada y convertida a WebP." : "Redimensionada y convertida a WebP."}</p>
      </li>)}</ul>
    </section>)}
  </div>;
}
