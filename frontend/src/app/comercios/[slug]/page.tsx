import { permanentRedirect } from "next/navigation";
import { cargarFicha } from "@/components/FichaComercio";
import { rutaComercio } from "@/lib/enlaces";
type Props = { params: Promise<{ slug: string }> };

// Redirige (308) los enlaces cortos sin municipio a la ruta canónica para no servir contenido duplicado.
export default async function Comercio({ params }: Props) {
  permanentRedirect(rutaComercio(await cargarFicha((await params).slug)));
}
