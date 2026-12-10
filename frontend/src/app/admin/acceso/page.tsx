import { FormularioAcceso } from "./FormularioAcceso";

export const metadata = { title: "Acceso" };

// Página de acceso: no hay registro público; las cuentas se crean por CLI en el servidor.
export default async function Acceso({ searchParams }: { searchParams: Promise<{ caducada?: string; salida?: string }> }) {
  const { caducada, salida } = await searchParams;
  return <div className="container admin-acceso">
    <h1>Administración de ProxiMolar</h1>
    {caducada && <p className="admin-aviso" role="status">Tu sesión ha caducado. Vuelve a entrar.</p>}
    {salida && <p className="admin-aviso" role="status">Has cerrado la sesión.</p>}
    <FormularioAcceso/>
    <p className="admin-nota">Acceso restringido. Tras 5 intentos fallidos la cuenta se bloquea 15 minutos.</p>
  </div>;
}
