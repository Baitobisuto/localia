import Link from "next/link";
import { fotoPueblo } from "@/lib/fotos-pueblos";
import { EscenaEvento, semillaTexto } from "./EscenaEvento";
import { FotoLocal } from "./FotoLocal";

// Tarjeta de pueblo: foto real del pueblo (o, si no la hay, una escena ilustrada propia), nombre y planes próximos
// reales. Enlaza a su agenda; si tiene guía publicada, también a sus comercios y servicios.
export function TarjetaPueblo({ slug, nombre, proximos, guia = false }: { slug: string; nombre: string; proximos: number; guia?: boolean }) {
  const semilla = semillaTexto(slug);
  const foto = fotoPueblo(slug);
  return <article className="tarjeta-pueblo">
    {foto ? <FotoLocal className="tarjeta-pueblo-escena" foto={foto} tamanos="(max-width: 700px) 62vw, 260px"/>
      : <EscenaEvento className="tarjeta-pueblo-escena" tipo={semilla % 3 === 0 ? "sierra" : "pueblo"} variante={semilla % 2} semilla={semilla}/>}
    <div className="tarjeta-pueblo-texto">
      <h3><Link href={`/${slug}/agenda`}>{nombre}</Link></h3>
      <p>{proximos === 0 ? "Sin planes publicados ahora" : proximos === 1 ? "1 plan próximo" : `${proximos} planes próximos`}</p>
    </div>
    {guia && <Link className="tarjeta-pueblo-guia" href={`/${slug}`} aria-label={`Comercios y servicios de ${nombre}`}>Comercios y servicios</Link>}
  </article>;
}
