import type { MunicipioAdmin } from "@/lib/tipos-admin";

// Campos editables de un municipio; los datos sin fuente se dejan vacíos.
export function CamposMunicipio({ m, hoy }: { m?: MunicipioAdmin; hoy: string }) {
  const campo = (nombre: keyof MunicipioAdmin, etiqueta: string, extra: React.InputHTMLAttributes<HTMLInputElement> = {}, ayuda?: string) =>
    <div className="admin-campo"><label htmlFor={nombre}>{etiqueta}</label><input id={nombre} name={nombre} defaultValue={(m?.[nombre] as string | number | null) ?? ""} {...extra}/>
      {ayuda && <small>{ayuda}</small>}</div>;
  return <>
    <fieldset><legend>Identificación</legend><div className="admin-rejilla">
      {campo("nombre", "Nombre", { required: true, maxLength: 120 })}
      {campo("slug", "Slug (URL)", { required: true, maxLength: 120, pattern: "[a-z0-9]+(-[a-z0-9]+)*" }, m?.comercios ? "No se puede cambiar: tiene negocios." : undefined)}
      {campo("orden", "Orden", { type: "number", min: 0, max: 10000 })}
    </div>
    <label className="admin-check"><input type="checkbox" name="activo" defaultChecked={m?.activo ?? false}/> Visible en la web</label></fieldset>
    <fieldset><legend>Contenido</legend>
      <div className="admin-campo"><label htmlFor="descripcion">Descripción</label><textarea id="descripcion" name="descripcion" rows={4} maxLength={10000} defaultValue={m?.descripcion ?? ""}/></div>
      <div className="admin-campo"><label htmlFor="informacionTuristica">Información turística</label><textarea id="informacionTuristica" name="informacionTuristica" rows={4} maxLength={10000} defaultValue={m?.informacionTuristica ?? ""}/></div>
      <div className="admin-rejilla">
        {campo("webOficial", "Web oficial", { type: "url", maxLength: 2000, pattern: "https://.+" })}
        {campo("instagram", "Instagram", { type: "url", maxLength: 2000, pattern: "https://.+" })}
        {campo("facebook", "Facebook", { type: "url", maxLength: 2000, pattern: "https://.+" })}
        {campo("latitud", "Latitud", { inputMode: "decimal" })}
        {campo("longitud", "Longitud", { inputMode: "decimal" })}
        {campo("imagenUrl", "Imagen (URL https)", { type: "url", maxLength: 2000, pattern: "https://.+" }, "Solo imágenes con derechos de uso.")}
        {campo("imagenCredito", "Crédito de la imagen", { maxLength: 300 })}
      </div></fieldset>
    <fieldset><legend>SEO</legend><div className="admin-rejilla">
      {campo("seoTitulo", "Título SEO", { maxLength: 70 }, "Máximo 70 caracteres.")}
      {campo("seoDescripcion", "Descripción SEO", { maxLength: 170 }, "Máximo 170 caracteres.")}
    </div></fieldset>
    <fieldset><legend>Procedencia de los datos</legend><div className="admin-rejilla">
      {campo("fuenteDatosUrl", "URL de la fuente", { type: "url", maxLength: 2000, pattern: "https://.+" })}
      {campo("fechaConsultaDatos", "Fecha de consulta", { type: "date", max: hoy })}
    </div></fieldset>
  </>;
}
