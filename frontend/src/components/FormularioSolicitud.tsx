"use client";

import Link from "next/link";
import { useActionState } from "react";
import { enviarSolicitud } from "@/app/solicitudes/actions";
import { camposComunes, camposComercio, interesesPublicidad, type MotivoSolicitud, type TipoSolicitud } from "@/lib/solicitudes";

// Comparte campos y estados accesibles de ambos formularios, admite valores iniciales y mantiene los datos si el envío falla.
// Con el motivo «fotos» pide un enlace de descarga, la autoría y la confirmación expresa de derechos.
export function FormularioSolicitud({ tipo, iniciales = {}, motivo, ficha }: { tipo: TipoSolicitud; iniciales?: Record<string, string>; motivo?: MotivoSolicitud; ficha?: string }) {
  const [estado, accion, pendiente] = useActionState(enviarSolicitud.bind(null, tipo), { exito: false, mensaje: "" });
  if (estado.exito) return <div className="solicitud-confirmacion" role="status"><h2>Gracias por tu solicitud</h2><p>{estado.mensaje}</p><Link className="button" href="/comercios">Explorar negocios</Link></div>;
  return <form action={accion} className="solicitud-form" aria-busy={pendiente}>
    <p>Los campos indicados como opcionales pueden dejarse vacíos. No incluyas datos sensibles.</p>
    <fieldset disabled={pendiente}>
      <legend className="sr-only">Datos de la solicitud</legend>
      {camposComunes.map(c => <div className="solicitud-campo" key={c.nombre}>
        <label htmlFor={c.nombre}>{c.etiqueta}</label>
        <input id={c.nombre} name={c.nombre} type={c.tipo} maxLength={c.limite} autoComplete={c.autocomplete} required defaultValue={iniciales[c.nombre]}
          minLength={c.tipo === "tel" ? 7 : undefined}/>
      </div>)}
      {tipo === "comercio" ? camposComercio.map(c => <div className="solicitud-campo" key={c.nombre}>
        <label htmlFor={c.nombre}>{c.etiqueta}{c.opcional ? " (opcional)" : ""}</label>
        {c.tipo === "textarea" ? <textarea id={c.nombre} name={c.nombre} rows={4} maxLength={c.limite} required={!c.opcional} defaultValue={iniciales[c.nombre]}/>
          : <input id={c.nombre} name={c.nombre} type={c.tipo} maxLength={c.limite} required={!c.opcional}
            pattern={c.tipo === "url" ? "https://.*" : undefined} defaultValue={iniciales[c.nombre]}/>}
      </div>) : <>
        <div className="solicitud-campo"><label htmlFor="tipoInteres">¿Qué te interesa?</label><select id="tipoInteres" name="tipoInteres" defaultValue="" required>
          <option value="" disabled>Selecciona una opción</option>{interesesPublicidad.map(([valor, titulo]) => <option key={valor} value={valor}>{titulo}</option>)}
        </select></div>
        <div className="solicitud-campo"><label htmlFor="mensaje">Cuéntanos tu propuesta</label><textarea id="mensaje" name="mensaje" rows={5} maxLength={2000} required/></div>
      </>}
      {motivo && <input type="hidden" name="motivo" value={motivo}/>}
      {ficha && <input type="hidden" name="fichaSlug" value={ficha}/>}
      {motivo === "fotos" && <fieldset className="solicitud-fotos"><legend>Tus fotos</legend>
        <ul className="requisitos"><li>Fachada, interior, productos o equipo (con su permiso).</li><li>Fotos propias o con permiso del fotógrafo; sin marcas de agua ni fotos de Google Maps o de otras webs.</li><li>Horizontales y de buena luz si es posible; el tamaño original es mejor.</li></ul>
        <div className="solicitud-campo"><label htmlFor="enlaceFotos">Enlace para descargarlas (Google Drive, WeTransfer, Dropbox…)</label><input id="enlaceFotos" name="enlaceFotos" type="url" maxLength={500} required pattern="https://.*" placeholder="https://"/></div>
        <div className="solicitud-campo"><label htmlFor="autorFotos">¿Quién hizo las fotos? (se citará como autoría)</label><input id="autorFotos" name="autorFotos" type="text" maxLength={120} required/></div>
        <div className="solicitud-privacidad"><input id="derechosFotos" name="derechosFotos" type="checkbox" required/><label htmlFor="derechosFotos">Confirmo que el negocio o yo tenemos los derechos de estas fotos y autorizo a ProxiMolar a publicarlas en la ficha del negocio citando la autoría. Puedo pedir su retirada en cualquier momento.</label></div>
        <div className="solicitud-privacidad"><input id="sinPersonas" name="sinPersonas" type="checkbox" required/><label htmlFor="sinPersonas">Las fotos no muestran personas identificables sin su consentimiento ni datos personales (matrículas, documentos).</label></div>
      </fieldset>}
      <div className="solicitud-trampa" aria-hidden="true"><label htmlFor="sitioWeb">Deja este campo vacío</label><input id="sitioWeb" name="sitioWeb" type="text" tabIndex={-1} autoComplete="off"/></div>
      <div className="solicitud-privacidad"><input id="consentimientoPrivacidad" name="consentimientoPrivacidad" type="checkbox" required/>
        <label htmlFor="consentimientoPrivacidad">Consiento el tratamiento de mis datos para gestionar esta solicitud y contactar conmigo, según la <Link href="/privacidad" target="_blank" rel="noopener noreferrer">política de privacidad (se abre en otra pestaña)</Link>. No se utilizarán para marketing automático.</label>
      </div>
      <button className="button" type="submit" disabled={pendiente}>{pendiente ? "Enviando…" : "Enviar solicitud"}</button>
    </fieldset>
    <div aria-live="polite" aria-atomic="true">{pendiente && <p>Enviando solicitud…</p>}{estado.mensaje && <p className="solicitud-error" role="alert">{estado.mensaje}</p>}</div>
  </form>;
}

