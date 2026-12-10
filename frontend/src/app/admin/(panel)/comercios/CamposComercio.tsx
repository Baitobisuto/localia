import type { CategoriaAdmin, ComercioAdmin, MunicipioAdmin } from "@/lib/tipos-admin";

const TIPOS_FUENTE = [["WEB_OFICIAL", "Web oficial del negocio"], ["AYUNTAMIENTO", "Ayuntamiento"], ["GOOGLE_MAPS", "Google Maps"], ["RED_SOCIAL", "Red social"], ["OTRO", "Otra"]] as const;

// Campo de texto con etiqueta asociada y ayuda opcional.
function Campo({ nombre, etiqueta, valor, tipo = "text", ayuda, ...resto }: { nombre: string; etiqueta: string; valor?: string | number | null; tipo?: string; ayuda?: string } & React.InputHTMLAttributes<HTMLInputElement>) {
  return <div className="admin-campo"><label htmlFor={nombre}>{etiqueta}</label>
    <input id={nombre} name={nombre} type={tipo} defaultValue={valor ?? ""} aria-describedby={ayuda ? `${nombre}-ayuda` : undefined} {...resto}/>
    {ayuda && <small id={`${nombre}-ayuda`}>{ayuda}</small>}</div>;
}

// Bloque para registrar la fuente consultada (tipo, URL y fecha), obligatoria para publicar un negocio real.
export function CamposFuente({ obligatoria }: { obligatoria?: boolean }) {
  return <fieldset><legend>Fuente consultada{obligatoria ? " (necesaria para publicar)" : ""}</legend>
    <div className="admin-rejilla">
      <div className="admin-campo"><label htmlFor="fuenteTipo">Tipo</label><select id="fuenteTipo" name="fuenteTipo" defaultValue="WEB_OFICIAL">
        {TIPOS_FUENTE.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <Campo nombre="fuenteUrl" etiqueta="URL de la fuente" tipo="url" placeholder="https://" maxLength={2000} pattern="https://.+"/>
      <Campo nombre="fuenteFecha" etiqueta="Fecha de consulta" tipo="date"/>
    </div></fieldset>;
}

// Campos editables de una ficha, compartidos por el alta y la edición.
export function CamposComercio({ c, municipios, categorias, hoy }: { c?: Partial<ComercioAdmin>; municipios: MunicipioAdmin[]; categorias: CategoriaAdmin[]; hoy: string }) {
  const subcategorias = categorias.flatMap(cat => cat.subcategorias.filter(s => s.activo).map(s => s.nombre));
  return <>
    <fieldset><legend>Identificación</legend><div className="admin-rejilla">
      <Campo nombre="nombre" etiqueta="Nombre" valor={c?.nombre} required maxLength={160}/>
      <Campo nombre="slug" etiqueta="Slug (URL)" valor={c?.slug} maxLength={160} pattern="[a-z0-9]+(-[a-z0-9]+)*"
        ayuda={c?.id ? "Si lo cambias, la URL antigua redirigirá a la nueva." : "Déjalo vacío para generarlo a partir del nombre."}/>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={c?.municipio?.id} required>
        {municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}{m.activo ? "" : " (inactivo)"}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="categoriaId">Categoría</label><select id="categoriaId" name="categoriaId" defaultValue={c?.categoria?.id} required>
        {categorias.map(cat => <option key={cat.id} value={cat.id}>{cat.nombre}{cat.activo ? "" : " (inactiva)"}</option>)}</select></div>
      <Campo nombre="subcategoria" etiqueta="Subcategoría" valor={c?.subcategoria} maxLength={120} list="lista-subcategorias"/>
      <datalist id="lista-subcategorias">{[...new Set(subcategorias)].map(s => <option key={s} value={s}/>)}</datalist>
    </div>
    <div className="admin-campo"><label htmlFor="descripcion">Descripción</label><textarea id="descripcion" name="descripcion" defaultValue={c?.descripcion ?? ""} maxLength={5000} rows={4}/></div>
    <Campo nombre="servicios" etiqueta="Servicios" valor={c?.servicios} maxLength={500} ayuda="Solo servicios comprobados en la fuente."/>
    </fieldset>
    <fieldset><legend>Contacto y ubicación</legend><div className="admin-rejilla">
      <Campo nombre="direccion" etiqueta="Dirección" valor={c?.direccion} maxLength={300}/>
      <Campo nombre="codigoPostal" etiqueta="Código postal" valor={c?.codigoPostal} pattern="[0-9]{5}" inputMode="numeric"/>
      <Campo nombre="telefono" etiqueta="Teléfono" valor={c?.telefono} tipo="tel" maxLength={30}/>
      <Campo nombre="whatsapp" etiqueta="WhatsApp" valor={c?.whatsapp} tipo="tel" maxLength={30} pattern="\+[0-9]{8,15}" ayuda="Con prefijo: +34600000000"/>
      <Campo nombre="email" etiqueta="Email" valor={c?.email} tipo="email" maxLength={254}/>
      <Campo nombre="web" etiqueta="Web" valor={c?.web} tipo="url" maxLength={2000} pattern="https://.+"/>
      <Campo nombre="instagram" etiqueta="Instagram" valor={c?.instagram} tipo="url" maxLength={2000} pattern="https://.+"/>
      <Campo nombre="facebook" etiqueta="Facebook" valor={c?.facebook} tipo="url" maxLength={2000} pattern="https://.+"/>
      <Campo nombre="googleMapsUrl" etiqueta="Enlace de Google Maps" valor={c?.googleMapsUrl} tipo="url" maxLength={2000} pattern="https://.+"/>
      <Campo nombre="latitud" etiqueta="Latitud" valor={c?.latitud} inputMode="decimal" pattern="-?[0-9]{1,2}([.,][0-9]{1,6})?"/>
      <Campo nombre="longitud" etiqueta="Longitud" valor={c?.longitud} inputMode="decimal" pattern="-?[0-9]{1,3}([.,][0-9]{1,6})?"/>
      <Campo nombre="notaHorario" etiqueta="Nota sobre el horario" valor={c?.notaHorario} maxLength={300}/>
    </div></fieldset>
    <fieldset><legend>Publicación y verificación</legend>
      <label className="admin-check"><input type="checkbox" name="activo" defaultChecked={c?.activo ?? false}/> Publicado en la web</label>
      <label className="admin-check"><input type="checkbox" name="destacado" defaultChecked={c?.destacado ?? false}/> Destacado editorial (no es publicidad pagada)</label>
      <label className="admin-check"><input type="checkbox" name="verificado" defaultChecked={c?.verificado ?? false}/> Datos básicos verificados</label>
      <Campo nombre="fechaVerificacion" etiqueta="Fecha real de verificación" valor={c?.fechaVerificacion} tipo="date" max={hoy}
        ayuda="«Verificado» solo indica que se revisaron los datos básicos con una fuente; no es certificación de calidad ni relación comercial."/>
    </fieldset>
  </>;
}
