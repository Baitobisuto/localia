import type { CategoriaEventoAdmin, EventoAdmin, MunicipioAdmin } from "@/lib/tipos-admin";

// Campo de texto con etiqueta asociada y ayuda opcional.
function Campo({ nombre, etiqueta, valor, ayuda, ...resto }: { nombre: string; etiqueta: string; valor?: string | number | null; ayuda?: string } & React.InputHTMLAttributes<HTMLInputElement>) {
  return <div className="admin-campo"><label htmlFor={nombre}>{etiqueta}</label>
    <input id={nombre} name={nombre} defaultValue={valor ?? ""} aria-describedby={ayuda ? `${nombre}-ayuda` : undefined} {...resto}/>
    {ayuda && <small id={`${nombre}-ayuda`}>{ayuda}</small>}</div>;
}

// Campos de un evento compartidos por el alta y la edición. Nada se rellena por defecto: lo que no conste, vacío.
export function CamposEvento({ e, municipios, categorias, hoy }: { e?: EventoAdmin; municipios: MunicipioAdmin[]; categorias: CategoriaEventoAdmin[]; hoy: string }) {
  return <>
    <fieldset><legend>Qué y dónde</legend><div className="admin-rejilla">
      <Campo nombre="titulo" etiqueta="Título" valor={e?.titulo} required maxLength={200}/>
      <Campo nombre="slug" etiqueta="Slug (URL)" valor={e?.slug} maxLength={180} pattern="[a-z0-9]+(-[a-z0-9]+)*" ayuda="Vacío: se genera con el título y el año."/>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={e?.municipio.id} required>
        {municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}{m.activo ? "" : " (inactivo: no se verá)"}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="categoriaId">Categoría</label><select id="categoriaId" name="categoriaId" defaultValue={e?.categoria.id} required>
        {categorias.map(c => <option key={c.id} value={c.id}>{c.nombre}</option>)}</select></div>
      <Campo nombre="lugar" etiqueta="Lugar" valor={e?.lugar} maxLength={200} ayuda="Necesario para los datos estructurados de Google."/>
      <Campo nombre="direccion" etiqueta="Dirección" valor={e?.direccion} maxLength={300}/>
      <Campo nombre="latitud" etiqueta="Latitud" valor={e?.latitud} inputMode="decimal"/>
      <Campo nombre="longitud" etiqueta="Longitud" valor={e?.longitud} inputMode="decimal"/>
    </div>
    <Campo nombre="resumen" etiqueta="Resumen (una frase)" valor={e?.resumen} maxLength={300}/>
    <div className="admin-campo"><label htmlFor="descripcion">Descripción</label><textarea id="descripcion" name="descripcion" rows={5} maxLength={5000} defaultValue={e?.descripcion ?? ""}/>
      <small>Redáctala con tus palabras: no copies textos de terceros sin permiso.</small></div></fieldset>
    <fieldset><legend>Cuándo (hora de Madrid)</legend><div className="admin-rejilla">
      <Campo nombre="fechaInicio" etiqueta="Fecha de inicio" type="date" valor={e?.fechaInicio} required/>
      <Campo nombre="horaInicio" etiqueta="Hora de inicio" type="time" valor={e?.horaInicio?.slice(0, 5)}/>
      <Campo nombre="fechaFin" etiqueta="Fecha de fin" type="date" valor={e?.fechaFin} ayuda="Solo si dura varios días."/>
      <Campo nombre="horaFin" etiqueta="Hora de fin" type="time" valor={e?.horaFin?.slice(0, 5)}/>
    </div></fieldset>
    <fieldset><legend>Precio y enlaces</legend><div className="admin-rejilla">
      <div className="admin-campo"><label htmlFor="gratuito">¿Gratuito?</label><select id="gratuito" name="gratuito" defaultValue={e?.gratuito == null ? "" : e.gratuito ? "si" : "no"}>
        <option value="">No consta</option><option value="si">Sí, según la fuente</option><option value="no">No</option></select></div>
      <Campo nombre="precio" etiqueta="Precio" valor={e?.precio} maxLength={120} placeholder="p. ej. 5 € anticipada, 8 € en taquilla"/>
      <Campo nombre="organizador" etiqueta="Organiza" valor={e?.organizador} maxLength={200}/>
      <Campo nombre="urlInformacion" etiqueta="Web de información" type="url" valor={e?.urlInformacion} maxLength={2000} pattern="https://.+"/>
      <Campo nombre="urlEntradas" etiqueta="Entradas o inscripción" type="url" valor={e?.urlEntradas} maxLength={2000} pattern="https://.+"/>
      <Campo nombre="accesibilidad" etiqueta="Accesibilidad" valor={e?.accesibilidad} maxLength={500}/>
      <Campo nombre="imagenUrl" etiqueta="Imagen (URL https)" type="url" valor={e?.imagenUrl} maxLength={2000} pattern="https://.+" ayuda="Solo con derechos de uso; exige crédito."/>
      <Campo nombre="imagenCredito" etiqueta="Crédito de la imagen" valor={e?.imagenCredito} maxLength={300}/>
    </div>
    <label className="admin-check"><input type="checkbox" name="destacado" defaultChecked={e?.destacado ?? false}/> Destacado editorial (no es publicidad pagada)</label></fieldset>
    <fieldset><legend>Fuente (obligatoria para publicar)</legend><div className="admin-rejilla">
      <Campo nombre="fuenteNombre" etiqueta="Nombre de la fuente" valor={e?.fuenteNombre} maxLength={200} placeholder="p. ej. Ayuntamiento de Bustarviejo"/>
      <Campo nombre="fuenteUrl" etiqueta="URL de la fuente" type="url" valor={e?.fuenteUrl} maxLength={2000} pattern="https://.+"/>
      <Campo nombre="fechaConsulta" etiqueta="Fecha de consulta" type="date" valor={e?.fechaConsulta} max={hoy}/>
    </div></fieldset>
  </>;
}
