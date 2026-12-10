import { FormularioEvento } from "@/components/FormularioEvento";
import { obtenerMunicipios } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";

export const dynamic = "force-dynamic";
export const metadata = crearMetadata("Propón un evento", "Envía un evento de tu pueblo para la agenda de ProxiMolar. Lo revisamos antes de publicarlo.", "/agenda/enviar", false);

// Formulario público de propuesta de eventos; si la API falla, ofrece una alternativa sin romper la página.
export default async function EnviarEvento() {
  const municipios = await obtenerMunicipios().catch(() => null);
  return <div className="container section solicitud-pagina"><span className="eyebrow">AGENDA</span><h1>Propón un evento</h1>
    <p>¿Organizas algo en tu pueblo? Cuéntanoslo. Revisaremos los datos y, si podemos comprobarlos, lo publicaremos en la agenda citando la fuente. Enviar el formulario no lo publica automáticamente.</p>
    {municipios ? <FormularioEvento municipios={municipios}/> : <p className="solicitud-error" role="alert">No podemos cargar el formulario ahora mismo. Inténtalo de nuevo en unos minutos.</p>}
  </div>;
}
