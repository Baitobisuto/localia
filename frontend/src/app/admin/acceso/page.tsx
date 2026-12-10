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
    <p className="admin-nota">Acceso restringido. Tras 5 intentos fallidos desde el mismo origen, el acceso a esa cuenta desde ese origen se bloquea 15 minutos; los demás orígenes no quedan bloqueados.</p>
  </div>;
}
