import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { Pagina, SolicitudComercioAdmin, SolicitudPublicidadAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { revisarSolicitud } from "./acciones";

export const metadata = { title: "Solicitudes" };
const ESTADOS = [["PENDIENTE", "Pendiente"], ["EN_REVISION", "En revisión"], ["APROBADA", "Aprobada"], ["RECHAZADA", "Rechazada"], ["ARCHIVADA", "Archivada"]] as const;
const MOTIVOS = [["alta", "Alta de negocio"], ["correccion", "Corrección"], ["fotos", "Fotos"], ["propiedad", "Gestión por el titular"], ["horario", "Horario"], ["menu", "Menú u oferta"]] as const;
const fecha = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });
type Filtros = { tipo?: string; estado?: string; motivo?: string; pagina?: string };

// Formulario de cambio de estado con nota interna.
function Revision({ tipo, id, estado, nota }: { tipo: "comercio" | "publicidad"; id: number; estado: string; nota: string | null }) {
  return <FormularioAdmin accion={revisarSolicitud.bind(null, tipo, id)} boton="Guardar revisión">
    <div className="admin-rejilla">
      <div className="admin-campo"><label htmlFor={`estado${tipo}${id}`}>Estado</label><select id={`estado${tipo}${id}`} name="estado" defaultValue={estado}>
        {ESTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor={`nota${tipo}${id}`}>Nota interna</label><textarea id={`nota${tipo}${id}`} name="notaInterna" rows={2} maxLength={2000} defaultValue={nota ?? ""}/></div>
    </div></FormularioAdmin>;
}

// Bandeja de moderación: los datos de contacto solo son visibles aquí, con sesión de administración.
export default async function Solicitudes({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const tipo = p.tipo === "publicidad" ? "publicidad" : "comercio";
  const estado = ESTADOS.some(([v]) => v === p.estado) ? p.estado! : p.estado === "" ? "" : "PENDIENTE";
  const motivo = MOTIVOS.some(([v]) => v === p.motivo) ? p.motivo! : "";
  const q = new URLSearchParams({ estado, pagina: String(leerPagina(p.pagina)), tamano: "20", ...(tipo === "comercio" ? { motivo } : {}) });
  const datos = tipo === "comercio"
    ? await peticionAdmin<Pagina<SolicitudComercioAdmin>>("GET", `/solicitudes/comercio?${q}`)
    : await peticionAdmin<Pagina<SolicitudPublicidadAdmin>>("GET", `/solicitudes/publicidad?${q}`);
  return <>
    <h1>Solicitudes</h1>
    <nav className="admin-acciones" aria-label="Tipo de solicitud">
      <Link className={`button button-pequeno${tipo === "comercio" ? "" : " button-outline"}`} aria-current={tipo === "comercio" ? "page" : undefined} href="/admin/solicitudes?tipo=comercio">Negocios</Link>
      <Link className={`button button-pequeno${tipo === "publicidad" ? "" : " button-outline"}`} aria-current={tipo === "publicidad" ? "page" : undefined} href="/admin/solicitudes?tipo=publicidad">Publicidad</Link>
    </nav>
    <form className="admin-filtros">
      <input type="hidden" name="tipo" value={tipo}/>
      <div className="admin-campo"><label htmlFor="estado">Estado</label><select id="estado" name="estado" defaultValue={estado}>
        <option value="">Todos</option>{ESTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      {tipo === "comercio" && <div className="admin-campo"><label htmlFor="motivo">Motivo</label><select id="motivo" name="motivo" defaultValue={motivo}>
        <option value="">Todos</option>{MOTIVOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>}
      <button className="button button-pequeno">Filtrar</button>
    </form>
    <p className="admin-recuento">{datos.total} solicitudes.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">No hay solicitudes con estos filtros.</p> : datos.elementos.map(s =>
      <details key={s.id} className="admin-bloque"><summary><strong>{s.nombreNegocio}</strong> · {fecha.format(new Date(s.creadaEn))} · {ESTADOS.find(([v]) => v === s.estado)?.[1] ?? s.estado}
        {"motivo" in s && ` · ${MOTIVOS.find(([v]) => v === (s.motivo ?? "alta"))?.[1]}`}</summary>
        <dl className="admin-datos">
          <dt>Contacto</dt><dd>{s.personaContacto} · <a href={`mailto:${s.email}`}>{s.email}</a>{s.telefono && ` · ${s.telefono}`}</dd>
          {"categoria" in s ? <>
            <dt>Categoría</dt><dd>{s.categoria}</dd><dt>Dirección</dt><dd>{s.direccion}</dd><dt>Descripción</dt><dd>{s.descripcion}</dd>
            {s.web && <><dt>Web</dt><dd>{s.web}</dd></>}{s.instagram && <><dt>Instagram</dt><dd>{s.instagram}</dd></>}
            {s.observaciones && <><dt>Observaciones</dt><dd className="admin-texto-largo">{s.observaciones}</dd></>}
            {s.fichaSlug && <><dt>Ficha</dt><dd><Link href={`/admin/comercios?buscar=${encodeURIComponent(s.fichaSlug)}&estado=TODOS`}>{s.fichaSlug}</Link></dd></>}
          </> : <><dt>Interés</dt><dd>{s.tipoInteres}</dd><dt>Mensaje</dt><dd className="admin-texto-largo">{s.mensaje}</dd></>}
          {s.revisadaPor && <><dt>Última revisión</dt><dd>{s.revisadaPor}{s.revisadaEn && `, ${fecha.format(new Date(s.revisadaEn))}`}</dd></>}
        </dl>
        {"categoria" in s && (s.comercioId ? <p><Link href={`/admin/comercios/${s.comercioId}`}>Ver la ficha vinculada</Link></p> :
          !s.motivo && <p><Link className="button button-outline" href={`/admin/comercios/nuevo?solicitud=${s.id}`}>Crear ficha a partir de esta solicitud</Link></p>)}
        <Revision tipo={tipo} id={s.id} estado={s.estado} nota={s.notaInterna}/>
      </details>)}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/solicitudes" parametros={{ tipo, estado, motivo: motivo || undefined }}/>
  </>;
}
