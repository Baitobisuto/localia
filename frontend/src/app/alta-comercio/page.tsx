import { FormularioSolicitud } from "@/components/FormularioSolicitud";
import { crearMetadata } from "@/lib/seo";

export const metadata = crearMetadata("Añade tu negocio", "Solicita aparecer en ProxiMolar o actualizar una ficha publicada. Revisaremos tus datos antes de publicar cambios.", "/alta-comercio", false);

const motivos: Record<string, { titulo: string; texto: string }> = {
  correccion: { titulo: "Corregir o completar una ficha", texto: "corrección o ampliación de datos (indica qué dato cambia y dónde podemos comprobarlo)" },
  fotos: { titulo: "Enviar fotografías del negocio", texto: "envío de fotografías propias. Indica cómo podemos recibirlas y confirma que tienes derecho a cederlas para su publicación" },
  propiedad: { titulo: "Solicitar la gestión de una ficha", texto: "gestión de la ficha por su titular. Te pediremos una comprobación antes de aceptar cambios" },
};
type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };

// Presenta el alta como solicitud de revisión y reutiliza el formulario para cambios sobre fichas existentes.
export default async function AltaComercio({ searchParams }: Props) {
  const { ficha, motivo } = await searchParams;
  const valida = typeof ficha === "string" && ficha.length <= 160 && /^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(ficha);
  const peticion = valida && typeof motivo === "string" ? motivos[motivo] : undefined;
  const iniciales: Record<string, string> = peticion ? { observaciones: `Solicitud sobre la ficha publicada "${ficha}": ${peticion.texto}.` } : {};
  return <div className="container section solicitud-pagina"><span className="eyebrow">UN SITIO PARA LO LOCAL</span><h1>{peticion?.titulo ?? "Añade tu negocio"}</h1>
    {peticion
      ? <p>Completa los datos del negocio y revisa la nota de observaciones. Revisaremos la solicitud antes de cambiar la ficha; nada se publica automáticamente.</p>
      : <p>¿Tienes un comercio o trabajas por tu cuenta? Solicita aparecer en ProxiMolar. Revisaremos la información antes de publicar una ficha.</p>}
    <FormularioSolicitud tipo="comercio" iniciales={iniciales}/>
  </div>;
}
