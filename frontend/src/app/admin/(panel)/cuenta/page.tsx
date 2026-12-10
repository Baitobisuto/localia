import { FormularioContrasena } from "./FormularioContrasena";

export const metadata = { title: "Mi cuenta" };

// Cuenta propia; tras el alta por CLI es obligatorio pasar por aquí antes de usar el panel.
export default async function Cuenta({ searchParams }: { searchParams: Promise<{ obligatorio?: string }> }) {
  const { obligatorio } = await searchParams;
  return <>
    <h1>Mi cuenta</h1>
    {obligatorio && <p className="admin-aviso" role="alert">Antes de continuar, cambia la contraseña temporal que te dio el alta.</p>}
    <FormularioContrasena/>
  </>;
}
