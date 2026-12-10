import Link from "next/link";
import { notFound } from "next/navigation";
import { abiertoAhoraIndexable, esGuiaEditorial, obtenerCatalogoLocal } from "@/lib/seo-local";
import { crearMetadata } from "@/lib/seo";
import { detalleApertura, estadoApertura, momentoMadrid } from "@/lib/enlaces";
import { MigasPan } from "@/components/MigasPan";
import { Icono } from "@/components/Icono";
import { TarjetaComercio } from "@/components/TarjetaComercio";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ municipioSlug: string }> };

// Limita la página a municipios con guía editorial y reutiliza el catálogo de la petición.
async function cargar(params: Props["params"]) {
  const { municipioSlug } = await params;
  if (!esGuiaEditorial(municipioSlug)) notFound();
  const catalogo = await obtenerCatalogoLocal(municipioSlug);
  if (!catalogo.municipio) notFound();
  return { ...catalogo, municipio: catalogo.municipio };
}

// Solo se indexa cuando hay horarios publicados suficientes para que el listado sea útil.
export async function generateMetadata({ params }: Props) {
  const { municipio, comercios } = await cargar(params);
  return crearMetadata(`Qué está abierto ahora en ${municipio.nombre}`, `Bares, tiendas y servicios de ${municipio.nombre} abiertos ahora según su horario publicado, y los que abren más tarde hoy.`, `/${municipio.slug}/abierto-ahora`, abiertoAhoraIndexable(comercios));
}

// Clasifica por el horario publicado en hora de Madrid; quien no tiene horario verificado nunca se marca abierto ni cerrado.
export default async function AbiertoAhora({ params }: Props) {
  const { municipio, comercios } = await cargar(params);
  const ahora = new Date();
  const { minuto } = momentoMadrid(ahora);
  const hora = `${String(Math.floor(minuto / 60)).padStart(2, "0")}:${String(minuto % 60).padStart(2, "0")}`;
  const conHorario = comercios.filter(c => c.horarios?.length);
  const abiertos = conHorario.filter(c => estadoApertura(c.horarios ?? [], ahora) === "abierto");
  const masTarde = conHorario.filter(c => estadoApertura(c.horarios ?? [], ahora) === "cerrado" && detalleApertura(c.horarios ?? [], ahora));
  const sinHorario = comercios.length - conHorario.length;
  return <div className="container section directory">
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: municipio.nombre, ruta: `/${municipio.slug}` }, { nombre: "Abierto ahora", ruta: `/${municipio.slug}/abierto-ahora` }]}/>
    <span className="eyebrow">ACTUALIZADO A LAS {hora} · HORA DE MADRID</span>
    <h1>Qué está abierto ahora en {municipio.nombre}</h1>
    <p className="lead">Calculado con el horario que publica cada negocio en su web o fuente oficial. Puede variar en festivos: si vas expresamente, llama antes.</p>
    <p className="aviso-datos"><Icono nombre="clock" size={18}/><span>{conHorario.length} de {comercios.length} negocios tienen horario verificado. Los {sinHorario} restantes no aparecen aquí porque no sabemos su horario, no porque estén cerrados.</span></p>

    <section className="seccion" aria-labelledby="abiertos-titulo"><h2 id="abiertos-titulo">Abiertos ahora ({abiertos.length})</h2>
      {abiertos.length ? <div className="business-grid">{abiertos.map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div>
        : <div className="empty-state"><Icono nombre="clock" size={35}/><h3>Ninguno con horario publicado está abierto ahora</h3><p>Consulta los que abren más tarde o vuelve en otro momento.</p></div>}
    </section>
    {masTarde.length > 0 && <section className="seccion" aria-labelledby="tarde-titulo"><h2 id="tarde-titulo">Abren más tarde hoy ({masTarde.length})</h2>
      <div className="business-grid">{masTarde.map(c => <TarjetaComercio key={c.id} comercio={c} ahora={ahora}/>)}</div></section>}
    <section className="seccion panel-negocios" aria-labelledby="horario-titulo"><div><h2 id="horario-titulo">¿Tu negocio no aparece?</h2>
      <p>Envíanos tu horario y dónde está publicado (web, cartel o red social). Lo revisamos antes de mostrarlo.</p></div>
      <div className="panel-acciones"><Link className="button" href="/alta-comercio?motivo=horario">Enviar mi horario</Link></div></section>
  </div>;
}
