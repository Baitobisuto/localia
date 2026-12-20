import Link from "next/link";
import { crearMetadata } from "@/lib/seo";
import { BotonToken } from "@/components/carreras/FormularioRecordatorios";

export function generateMetadata() {
  return crearMetadata("Confirmar avisos de carrera", "Confirma que quieres recibir los avisos por email que pediste.", "/carreras/recordatorios/confirmar", false);
}

// Página del enlace del correo: no actúa al abrirse, solo al pulsar el botón (POST).
export default async function Pagina({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
  const token = (await searchParams).token;
  return <div className="container cr-contenido cr-token">
    <h1>Confirmar avisos de carrera</h1>
    <p>Confirma que quieres recibir los avisos por email que pediste.</p>
    {typeof token === "string" ? <BotonToken accion="confirmar" token={token} texto="Confirmar mis avisos"/> : <p role="alert">Falta el código del enlace. Ábrelo desde el correo.</p>}
    <p><Link href="/carreras">Volver a carreras</Link></p>
  </div>;
}
