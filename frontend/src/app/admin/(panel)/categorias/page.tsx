import { peticionAdmin } from "@/lib/api-admin";
import type { CategoriaAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { actualizarCategoria, actualizarSubcategoria, crearCategoria, crearSubcategoria, eliminarCategoria, eliminarSubcategoria } from "./acciones";

export const metadata = { title: "Categorías" };

// Campos de una categoría.
function CamposCategoria({ c, prefijo }: { c?: CategoriaAdmin; prefijo: string }) {
  return <div className="admin-rejilla">
    <div className="admin-campo"><label htmlFor={`${prefijo}nombre`}>Nombre</label><input id={`${prefijo}nombre`} name="nombre" defaultValue={c?.nombre} required maxLength={120}/></div>
    <div className="admin-campo"><label htmlFor={`${prefijo}slug`}>Slug</label><input id={`${prefijo}slug`} name="slug" defaultValue={c?.slug} required maxLength={120} pattern="[a-z0-9]+(-[a-z0-9]+)*"/></div>
    <div className="admin-campo"><label htmlFor={`${prefijo}icono`}>Icono</label><input id={`${prefijo}icono`} name="icono" defaultValue={c?.icono ?? ""} maxLength={50} pattern="[a-z-]*"/></div>
    <div className="admin-campo"><label htmlFor={`${prefijo}orden`}>Orden</label><input id={`${prefijo}orden`} name="orden" type="number" min={0} max={10000} defaultValue={c?.orden ?? 0}/></div>
    <div className="admin-campo"><label htmlFor={`${prefijo}descripcion`}>Descripción</label><input id={`${prefijo}descripcion`} name="descripcion" defaultValue={c?.descripcion ?? ""} maxLength={500}/></div>
    <label className="admin-check"><input type="checkbox" name="activo" defaultChecked={c?.activo ?? true}/> Activa</label>
  </div>;
}

// Categorías y subcategorías con sus usos; desactivar una categoría oculta sus negocios de la web.
export default async function Categorias() {
  const categorias = await peticionAdmin<CategoriaAdmin[]>("GET", "/categorias");
  return <>
    <h1>Categorías</h1>
    <p className="admin-aviso">Desactivar una categoría oculta todos sus negocios de la web. Los slugs con negocios no se pueden cambiar.</p>
    {categorias.map(c => <details key={c.id} className="admin-bloque"><summary><strong>{c.nombre}</strong> · {c.comercios} negocios{c.activo ? "" : " · inactiva"}</summary>
      <FormularioAdmin accion={actualizarCategoria.bind(null, c.id)} boton="Guardar categoría"><CamposCategoria c={c} prefijo={`c${c.id}-`}/></FormularioAdmin>
      {c.comercios === 0 && c.subcategorias.length === 0 &&
        <FormularioAdmin accion={eliminarCategoria.bind(null, c.id)} boton="Eliminar categoría" peligro className="admin-acciones" confirmar={`¿Eliminar la categoría ${c.nombre}?`}/>}
      <h3>Subcategorías</h3>
      {c.subcategorias.length === 0 ? <p className="admin-vacio">Sin subcategorías.</p> : c.subcategorias.map(s =>
        <div key={s.id} className="admin-fila-sub">
          <FormularioAdmin accion={actualizarSubcategoria.bind(null, c.id, s.id)} boton="Guardar" className="admin-form admin-form-linea">
            <div className="admin-campo"><label htmlFor={`s${s.id}nombre`}>Nombre ({s.comercios} fichas)</label><input id={`s${s.id}nombre`} name="nombre" defaultValue={s.nombre} required maxLength={120}/></div>
            <div className="admin-campo"><label htmlFor={`s${s.id}orden`}>Orden</label><input id={`s${s.id}orden`} name="orden" type="number" min={0} max={10000} defaultValue={s.orden}/></div>
            <label className="admin-check"><input type="checkbox" name="activo" defaultChecked={s.activo}/> Activa</label>
          </FormularioAdmin>
          {s.comercios === 0 && <FormularioAdmin accion={eliminarSubcategoria.bind(null, c.id, s.id)} boton="Eliminar" peligro className="admin-acciones" confirmar={`¿Eliminar ${s.nombre}?`}/>}
        </div>)}
      <FormularioAdmin accion={crearSubcategoria.bind(null, c.id)} boton="Añadir subcategoría" className="admin-form admin-form-linea">
        <div className="admin-campo"><label htmlFor={`nueva${c.id}`}>Nueva subcategoría</label><input id={`nueva${c.id}`} name="nombre" required maxLength={120}/></div>
        <input type="hidden" name="activo" value="on"/>
      </FormularioAdmin>
    </details>)}
    <h2>Añadir categoría</h2>
    <FormularioAdmin accion={crearCategoria} boton="Crear categoría"><CamposCategoria prefijo="nueva-"/></FormularioAdmin>
  </>;
}
