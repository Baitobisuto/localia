import { FormularioSolicitud } from "@/components/FormularioSolicitud";
import { ErrorApi, obtenerComercioPorSlug } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";
import { motivosSolicitud, type MotivoSolicitud } from "@/lib/solicitudes";

export const metadata = crearMetadata("Añade tu negocio", "Solicita aparecer en ProxiMolar o actualizar una ficha publicada. Revisaremos tus datos antes de publicar cambios.", "/alta-comercio", false);

type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };

// Recupera la ficha indicada para rellenar el formulario; si no existe o la API falla, se continúa sin datos previos.
async function cargarFicha(slug: string) {
  try { return await obtenerComercioPorSlug(slug, "el-molar"); }
  catch (error) { if (error instanceof ErrorApi) return undefined; throw error; }
}

// Presenta el alta como solicitud de revisión y adapta textos y campos al motivo (corrección, fotos, horario, menú u oferta).
export default async function AltaComercio({ searchParams }: Props) {
  const { ficha, motivo } = await searchParams;
  const slugValido = typeof ficha === "string" && ficha.length <= 160 && /^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(ficha) ? ficha : undefined;
  const clave = typeof motivo === "string" && motivo in motivosSolicitud ? motivo as MotivoSolicitud : undefined;
  const peticion = clave ? motivosSolicitud[clave] : undefined;
  const comercio = slugValido ? await cargarFicha(slugValido) : undefined;
  const iniciales: Record<string, string> = {};
  if (comercio) Object.assign(iniciales, { nombreNegocio: comercio.nombre, categoria: comercio.subcategoria ?? comercio.categoria.nombre,
    direccion: comercio.direccion ?? "", descripcion: comercio.descripcion ?? "", web: comercio.web ?? "" });
  if (peticion) iniciales.observaciones = `${comercio ? `Solicitud sobre la ficha publicada "${comercio.slug}"` : "Solicitud"}: ${peticion.texto}.`;
  return <div className="container section solicitud-pagina"><span className="eyebrow">UN SITIO PARA LO LOCAL</span><h1>{peticion?.titulo ?? "Añade tu negocio"}</h1>
    <p className="lead">{peticion?.intro ?? "¿Tienes un comercio o trabajas por tu cuenta en El Molar? Aparecer es gratis. Revisaremos la información antes de publicar una ficha."}</p>
    <ol className="pasos" aria-label="Cómo funciona"><li><strong>Envías</strong> la solicitud</li><li><strong>Revisamos</strong> los datos y, si hace falta, te contactamos</li><li><strong>Publicamos</strong> los cambios con su fuente</li></ol>
    {comercio && <p className="aviso-datos"><span>Hemos rellenado los datos actuales de <strong>{comercio.nombre}</strong>. Cambia solo lo que haya que corregir.</span></p>}
    <FormularioSolicitud tipo="comercio" iniciales={iniciales} motivo={clave} ficha={comercio?.slug}/>
  </div>;
}
