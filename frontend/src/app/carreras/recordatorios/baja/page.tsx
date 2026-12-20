import Link from "next/link";
import { crearMetadata } from "@/lib/seo";
import { BotonToken } from "@/components/carreras/FormularioRecordatorios";

export function generateMetadata() {
  return crearMetadata("Darse de baja de los avisos", "Deja de recibir los avisos de esta carrera y borramos tu email de la suscripción.", "/carreras/recordatorios/baja", false);
}

// Página del enlace del correo: no actúa al abrirse, solo al pulsar el botón (POST).
export default async function Pagina({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
  const token = (await searchParams).token;
  return <div className="container cr-contenido cr-token">
    <h1>Darse de baja de los avisos</h1>
    <p>Deja de recibir los avisos de esta carrera y borramos tu email de la suscripción.</p>
    {typeof token === "string" ? <BotonToken accion="baja" token={token} texto="Darme de baja"/> : <p role="alert">Falta el código del enlace. Ábrelo desde el correo.</p>}
    <p><Link href="/carreras">Volver a carreras</Link></p>
  </div>;
}
