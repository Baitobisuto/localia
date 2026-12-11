import Link from "next/link";
import { notFound } from "next/navigation";
import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import type { CategoriaAdmin, ComercioAdmin, Franja, MunicipioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { formatearHora, urlImagen, varianteImagen } from "@/lib/enlaces";
import { CamposComercio, CamposFuente } from "../CamposComercio";
import { accionComercio, actualizarComercio, anadirFuente, editarFoto, gestionarFoto, guardarHorarios, revisarFoto, subirFoto } from "../acciones";

export const metadata = { title: "Editar negocio" };
const DIAS = ["Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

// Representa las franjas de un día en el formato editable («09:00-14:00, 17:00-20:00», «cerrado» o vacío).
function textoDia(franjas: Franja[], dia: number): string {
  const delDia = franjas.filter(f => f.diaSemana === dia);
  if (delDia.some(f => f.cerrado)) return "cerrado";
  return delDia.map(f => `${formatearHora(f.horaApertura)}-${formatearHora(f.horaCierre)}`).join(", ");
}

// Edición completa de una ficha: datos, horario, fuentes, fotos y acciones de ciclo de vida.
export default async function EditarComercio({ params, searchParams }: { params: Promise<{ id: string }>; searchParams: Promise<{ creado?: string }> }) {
  const { id: crudo } = await params;
  if (!/^\d{1,12}$/.test(crudo)) notFound();
  const id = Number(crudo);
  const { creado } = await searchParams;
  let c: ComercioAdmin;
  try { c = await peticionAdmin<ComercioAdmin>("GET", `/comercios/${id}`); }
  catch (error) { if (error instanceof ErrorAdmin && error.estado === 404) notFound(); throw error; }
  const [municipios, categorias] = await Promise.all([peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaAdmin[]>("GET", "/categorias")]);
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  const orden = c.imagenes.map(i => i.id);
  const especiales = [...c.horariosEspeciales, ...Array(Math.max(0, 3 - c.horariosEspeciales.length)).fill(undefined)].slice(0, 8);

  return <>
    <p><Link href="/admin/comercios">← Negocios</Link></p>
    <h1>{c.nombre}</h1>
    <p><Link href={`/admin/analitica/comercios/${id}`}>Ver su informe de actividad</Link></p>
    {creado && <p className="admin-ok" role="status">Negocio guardado. Completa ahora el horario, las fuentes y las fotos.</p>}
    <p>{c.eliminadoEn ? <span className="admin-etiqueta admin-etiqueta-alerta">En la papelera</span> :
      <span className={`admin-etiqueta ${c.activo ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{c.activo ? "Publicado" : "No publicado"}</span>}
      {c.demo && <span className="admin-etiqueta admin-etiqueta-alerta">Demo</span>}
      {c.activo && !c.eliminadoEn && <> · <a href={c.rutaPublica} target="_blank" rel="noopener">Ver en la web</a></>}</p>

    {c.eliminadoEn ? <section aria-labelledby="t-papelera"><h2 id="t-papelera">Papelera</h2>
      <p>Este negocio no se publica. Puedes restaurarlo como borrador.</p>
      <FormularioAdmin accion={accionComercio.bind(null, id, "restaurar")} boton="Restaurar como borrador" className="admin-acciones"/>
      <FormularioAdmin accion={accionComercio.bind(null, id, "borrar")} boton="Borrar definitivamente" peligro
        confirmar="El borrado definitivo no se puede deshacer. ¿Continuar?">
        <div className="admin-campo"><label htmlFor="confirmacion">Escribe el slug «{c.slug}» para confirmar</label><input id="confirmacion" name="confirmacion" required autoComplete="off"/></div>
        <p className="admin-nota">Solo se permite si no tiene fuentes registradas o es un dato demo; los negocios reales conservan su trazabilidad.</p>
      </FormularioAdmin>
    </section> : <>
    <section aria-labelledby="t-datos"><h2 id="t-datos">Datos</h2>
      <FormularioAdmin accion={actualizarComercio.bind(null, id)} boton="Guardar datos">
        <CamposComercio c={c} municipios={municipios} categorias={categorias} hoy={hoy}/>
      </FormularioAdmin>
    </section>

    <section aria-labelledby="t-horario"><h2 id="t-horario">Horario</h2>
      <FormularioAdmin accion={guardarHorarios.bind(null, id)} boton="Guardar horario">
        <p className="admin-nota">Formato: <code>09:00-14:00, 17:00-20:00</code>; escribe <code>cerrado</code> si cierra; deja vacío si no se conoce. Medianoche: <code>24:00</code>.</p>
        <div className="admin-rejilla">{DIAS.map((d, i) => <div key={d} className="admin-campo"><label htmlFor={`dia${i + 1}`}>{d}</label>
          <input id={`dia${i + 1}`} name={`dia${i + 1}`} defaultValue={textoDia(c.horarios, i + 1)} maxLength={80}/></div>)}</div>
        <fieldset><legend>Horarios especiales y cierres temporales</legend>
          {especiales.map((e, i) => <div key={i} className="admin-rejilla">
            <div className="admin-campo"><label htmlFor={`especialInicio${i}`}>Desde</label><input type="date" id={`especialInicio${i}`} name={`especialInicio${i}`} defaultValue={e?.fechaInicio ?? ""}/></div>
            <div className="admin-campo"><label htmlFor={`especialFin${i}`}>Hasta</label><input type="date" id={`especialFin${i}`} name={`especialFin${i}`} defaultValue={e?.fechaFin ?? ""}/></div>
            <label className="admin-check"><input type="checkbox" name={`especialCerrado${i}`} defaultChecked={e?.cerrado ?? true}/> Cerrado</label>
            <div className="admin-campo"><label htmlFor={`especialApertura${i}`}>Abre</label><input type="time" id={`especialApertura${i}`} name={`especialApertura${i}`} defaultValue={e?.horaApertura?.slice(0, 5) ?? ""}/></div>
            <div className="admin-campo"><label htmlFor={`especialCierre${i}`}>Cierra</label><input type="time" id={`especialCierre${i}`} name={`especialCierre${i}`} defaultValue={e?.horaCierre?.slice(0, 5) ?? ""}/></div>
            <div className="admin-campo"><label htmlFor={`especialMotivo${i}`}>Motivo</label><input id={`especialMotivo${i}`} name={`especialMotivo${i}`} maxLength={200} defaultValue={e?.motivo ?? ""}/></div>
          </div>)}
          <small>Para borrar un horario especial, vacía su fecha «Desde».</small>
        </fieldset>
      </FormularioAdmin>
    </section>

    <section aria-labelledby="t-fuentes"><h2 id="t-fuentes">Fuentes</h2>
      {c.fuentes.length === 0 ? <p className="admin-aviso">Sin fuentes registradas: no se puede publicar ni marcar como verificado.</p> :
        <ul>{c.fuentes.map(f => <li key={f.id}>{f.tipoFuente} · <a href={f.url} target="_blank" rel="noopener noreferrer">{f.url}</a> · consultada el {f.fechaConsulta}</li>)}</ul>}
      <FormularioAdmin accion={anadirFuente.bind(null, id)} boton="Añadir fuente"><CamposFuente/></FormularioAdmin>
    </section>

    <section aria-labelledby="t-fotos"><h2 id="t-fotos">Fotos</h2>
      {c.subidasPendientes.length > 0 && <><h3>Pendientes de revisión</h3><div className="admin-galeria">{c.subidasPendientes.map(s => <figure key={s.id}>
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src={`/admin/vista-previa/${s.id}`} alt={s.textoAlternativo} width={320} height={Math.round(320 * s.alto / s.ancho)}/>
        <figcaption>{s.estadoPermiso} · {s.autor} · {s.licencia}{s.fuenteUrl && <> · <a href={s.fuenteUrl} target="_blank" rel="noopener noreferrer">fuente</a></>}
          {s.autorizacionPublicacion && <> · Autorización: {s.autorizacionPublicacion}</>}</figcaption>
        <FormularioAdmin accion={revisarFoto.bind(null, id, s.id, "aprobar")} boton="Aprobar" className="admin-acciones"/>
        <FormularioAdmin accion={revisarFoto.bind(null, id, s.id, "portada")} boton="Aprobar como portada" className="admin-acciones"/>
        <FormularioAdmin accion={revisarFoto.bind(null, id, s.id, "rechazar")} boton="Rechazar" peligro className="admin-acciones">
          <label className="visually-hidden" htmlFor={`motivo${s.id}`}>Motivo del rechazo</label><input id={`motivo${s.id}`} name="motivo" required maxLength={300} placeholder="Motivo del rechazo"/>
        </FormularioAdmin>
      </figure>)}</div></>}
      {c.imagenes.length === 0 ? <p className="admin-vacio">Sin fotos publicadas: la web muestra una ilustración de la categoría.</p> :
        <div className="admin-galeria">{c.imagenes.map((i, n) => <figure key={i.id}>
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={varianteImagen(urlImagen(i.url), 640)} alt={i.textoAlternativo} width={320} height={220}/>
          <figcaption>{n === 0 && <strong>Portada · </strong>}{i.estadoPermiso}{i.autor && ` · ${i.autor}`}{i.licencia && ` · ${i.licencia}`}</figcaption>
          {n > 0 && <FormularioAdmin accion={gestionarFoto.bind(null, id, i.id, "portada", orden)} boton="Usar como portada" className="admin-acciones"/>}
          {i.estadoPermiso !== "ILUSTRACION" && <details><summary>Editar descripción y atribución</summary>
            <FormularioAdmin accion={editarFoto.bind(null, id, i.id)} boton="Guardar foto">
              <div className="admin-campo"><label htmlFor={`alt${i.id}`}>Texto alternativo</label><input id={`alt${i.id}`} name="textoAlternativo" defaultValue={i.textoAlternativo} required maxLength={300}/></div>
              <div className="admin-campo"><label htmlFor={`autor${i.id}`}>Autoría</label><input id={`autor${i.id}`} name="autor" defaultValue={i.autor ?? ""} required maxLength={300}/></div>
              <div className="admin-campo"><label htmlFor={`licencia${i.id}`}>Licencia</label><input id={`licencia${i.id}`} name="licencia" defaultValue={i.licencia ?? ""} required maxLength={120}/></div>
              <div className="admin-campo"><label htmlFor={`atribucion${i.id}`}>Requisitos de atribución</label><input id={`atribucion${i.id}`} name="requisitosAtribucion" defaultValue={i.requisitosAtribucion ?? ""} maxLength={500}/></div>
              <div className="admin-campo"><label htmlFor={`captura${i.id}`}>Fecha de captura</label><input type="date" id={`captura${i.id}`} name="fechaCaptura" defaultValue={i.fechaCaptura ?? ""} max={hoy}/></div>
              <label className="admin-check"><input type="checkbox" name="muestraEstablecimiento" defaultChecked={i.muestraEstablecimiento}/> Muestra el propio establecimiento</label>
            </FormularioAdmin></details>}
          <FormularioAdmin accion={gestionarFoto.bind(null, id, i.id, "retirar", orden)} boton="Retirar" peligro className="admin-acciones" confirmar="La foto dejará de publicarse. ¿Continuar?"/>
        </figure>)}</div>}
      <h3>Subir una foto</h3>
      <FormularioAdmin accion={subirFoto.bind(null, id)} boton="Subir foto">
        <p className="admin-nota">Se corrige la orientación, se eliminan los metadatos (incluida la ubicación GPS) y se generan versiones WebP de 1280 y 640 px. La foto queda pendiente hasta que la apruebes.</p>
        <div className="admin-campo"><label htmlFor="foto">Foto (JPG, PNG, WebP o AVIF, máx. 15 MB)</label><input id="foto" name="foto" type="file" accept="image/jpeg,image/png,image/webp,image/avif" required/></div>
        <div className="admin-rejilla">
          <div className="admin-campo"><label htmlFor="textoAlternativo">Texto alternativo</label><input id="textoAlternativo" name="textoAlternativo" required maxLength={300} placeholder="Qué se ve en la foto"/></div>
          <div className="admin-campo"><label htmlFor="estadoPermiso">Permiso</label><select id="estadoPermiso" name="estadoPermiso" defaultValue="AUTORIZADA">
            <option value="PROPIA">Foto propia de ProxiMolar</option><option value="AUTORIZADA">Autorizada por el titular</option><option value="LICENCIA_LIBRE">Licencia libre</option></select></div>
          <div className="admin-campo"><label htmlFor="autor">Autoría</label><input id="autor" name="autor" required maxLength={300}/></div>
          <div className="admin-campo"><label htmlFor="licencia">Licencia o condiciones</label><input id="licencia" name="licencia" required maxLength={120} placeholder="p. ej. Autorización expresa del titular"/></div>
          <div className="admin-campo"><label htmlFor="fuenteUrlFoto">URL de la fuente</label><input id="fuenteUrlFoto" name="fuenteUrl" type="url" maxLength={2000} pattern="https://.+"/></div>
          <div className="admin-campo"><label htmlFor="autorizacionPublicacion">Autorización de publicación</label><input id="autorizacionPublicacion" name="autorizacionPublicacion" maxLength={500} placeholder="Quién autorizó, cuándo y por qué medio"/></div>
          <div className="admin-campo"><label htmlFor="requisitosAtribucion">Requisitos de atribución</label><input id="requisitosAtribucion" name="requisitosAtribucion" maxLength={500}/></div>
          <div className="admin-campo"><label htmlFor="fechaCaptura">Fecha de captura</label><input id="fechaCaptura" name="fechaCaptura" type="date" max={hoy}/></div>
        </div>
        <label className="admin-check"><input type="checkbox" name="muestraEstablecimiento" defaultChecked/> Muestra el propio establecimiento</label>
        <label className="admin-check"><input type="checkbox" name="derechos" required/> Confirmo que existen derechos para publicarla y que no aparecen personas identificables sin consentimiento</label>
      </FormularioAdmin>
    </section>

    {c.redirecciones.length > 0 && <section aria-labelledby="t-redirecciones"><h2 id="t-redirecciones">URLs antiguas que redirigen aquí</h2>
      <ul>{c.redirecciones.map(r => <li key={`${r.municipioSlug}/${r.slugAntiguo}`}>/{r.municipioSlug}/comercios/{r.slugAntiguo} ({r.motivo === "FUSION" ? "fusión" : "cambio de slug"})</li>)}</ul></section>}

    <section className="admin-otras-acciones" aria-labelledby="t-acciones"><h2 id="t-acciones">Otras acciones</h2>
      <FormularioAdmin accion={accionComercio.bind(null, id, "duplicar")} boton="Duplicar como borrador" className="admin-acciones"/>
      <FormularioAdmin accion={accionComercio.bind(null, id, "fusionar")} boton="Fusionar en otro negocio" peligro
        confirmar="Este negocio se moverá a la papelera y su URL redirigirá al de destino. ¿Continuar?">
        <div className="admin-campo"><label htmlFor="destinoId">ID del negocio que se conserva</label><input id="destinoId" name="destinoId" required inputMode="numeric" pattern="[0-9]+"/>
          <small>Se mueven fuentes, fotos y solicitudes; el horario solo si el destino no tiene.</small></div>
      </FormularioAdmin>
      <FormularioAdmin accion={accionComercio.bind(null, id, "papelera")} boton="Enviar a la papelera" peligro className="admin-acciones"
        confirmar="El negocio dejará de publicarse. Podrás restaurarlo desde la papelera. ¿Continuar?"/>
    </section>
    </>}
  </>;
}
