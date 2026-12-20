import { crearMetadata } from "@/lib/seo";
import { PreferenciaMedicion } from "@/components/PreferenciaMedicion";
import { PreferenciaCookies } from "@/components/GoogleAnalytics";

export const metadata = crearMetadata("Privacidad y cookies", "Información sobre los datos de las solicitudes, la medición propia de uso y las cookies opcionales de estadística.", "/privacidad", false);
const gaConfigurado = /^G-[A-Z0-9]{4,15}$/.test(process.env.NEXT_PUBLIC_GA_MEASUREMENT_ID ?? "");

// Explica el tratamiento de datos de las solicitudes, la medición propia y la política de cookies (con sus controles).
export default function Privacidad() {
  return (
    <article className="container section solicitud-pagina">
      <h1>Privacidad y cookies</h1>
      <p>Versión: 10 de diciembre de 2026 (revisión 2: cookies opcionales de estadística).</p>

      <p>
        <strong>Responsable del tratamiento:</strong> ProxiMolar, proyecto gestionado por Oscar Fernandez.
      </p>

      <h2>Finalidad y datos</h2>
      <p>
        Recogemos los datos del negocio, de la persona de contacto y el contenido de la solicitud
        para revisar el alta o la propuesta de publicidad y contactar contigo.
        Si propones un evento, guardamos sus datos y tu nombre y email para comprobarlo y, si hace falta, preguntarte;
        tu nombre y email nunca se publican con el evento.
        Los campos opcionales no son necesarios para enviar la solicitud.
        No incluyas datos sensibles ni información personal de terceros.
      </p>

      <h2>Consentimiento</h2>
      <p>
        El tratamiento de esta solicitud se basa en el consentimiento que otorgas al marcar la casilla
        y enviarla. Guardamos la fecha y la versión de la información aceptada.
        No destinaremos estos datos a newsletters ni marketing automático.
        Enviar una solicitud no publica el negocio, un anuncio ni un evento: todo se revisa antes.
      </p>

      <h2>Acceso y conservación</h2>
      <p>
        Las solicitudes se almacenan para su revisión y no son públicas.
        Se conservarán durante el tiempo necesario para gestionar la solicitud
        y, posteriormente, durante el plazo necesario para atender posibles responsabilidades legales.
      </p>

      <h2 id="recordatorios">Avisos de carreras por email</h2>
      <p>
        Si pides avisos sobre una carrera, guardamos tu email, la carrera, los avisos elegidos y el texto de consentimiento
        aceptado. No se envía nada hasta que confirmas con el enlace del primer correo; si no lo confirmas en 48 horas, la
        petición se borra. Cada aviso incluye un enlace de baja: al usarlo borramos tu email de esa suscripción. Los avisos
        solo repiten datos publicados en la ficha y nunca incluyen publicidad.
      </p>

      <h2>Medición propia de uso</h2>
      <p>
        Contamos de forma agregada las visitas a páginas, fichas y eventos y los clics en «Llamar», «WhatsApp», «Cómo llegar»,
        web e inscripción. Solo guardamos contadores por día: no usamos cookies ni guardamos tu IP, tu navegador, las páginas
        que visitas ni lo que escribes en el buscador (solo la categoría o el municipio elegidos). La IP solo se usa en memoria
        para frenar abusos y para que una misma conexión no cuente varias veces el mismo clic en un día (como una huella cifrada
        con una clave aleatoria que se descarta cada día); nunca se guarda. Los contadores se borran a los 25 meses. Si tu navegador envía la señal
        «Global Privacy Control» o «Do Not Track», no medimos nada.
      </p>
      <PreferenciaMedicion/>

      <h2 id="cookies">Política de cookies</h2>
      <p>
        La web pública no usa cookies propias. Las únicas cookies posibles son las <strong>opcionales de estadística</strong> de
        Google Analytics 4{gaConfigurado ? "" : " (hoy no están activadas en este sitio)"}, y solo se instalan si las aceptas expresamente.
        Mientras no decidas, o si las rechazas, no se carga ningún script de Google.
      </p>
      <div className="overflow-x-auto"><table className="tabla-cookies">
        <thead><tr><th scope="col">Cookie</th><th scope="col">Titular</th><th scope="col">Finalidad</th><th scope="col">Duración</th></tr></thead>
        <tbody>
          <tr><td>_ga</td><td>Google Ireland Ltd.</td><td>Distinguir navegadores de forma estadística</td><td>Hasta 2 años</td></tr>
          <tr><td>_ga_&lt;ID&gt;</td><td>Google Ireland Ltd.</td><td>Mantener el estado de la sesión estadística</td><td>Hasta 2 años</td></tr>
        </tbody>
      </table></div>
      <p>
        Base jurídica: tu consentimiento (art. 22.2 LSSI y art. 6.1.a RGPD). La web pide a Google que no use las señales de Google
        ni la personalización de anuncios, deniega el almacenamiento y los datos para anuncios y no envía el texto de las búsquedas
        ni otros parámetros de la dirección (solo el canal <code>?o=</code> y la campaña <code>?c=</code>). Antes de activar la
        medición, la propiedad de Google Analytics se configura con una conservación de datos de 2 meses y sin señales de Google. Google puede tratar datos fuera del Espacio Económico Europeo con las garantías del Marco de
        Privacidad de Datos UE-EE. UU. El panel de administración nunca se mide. Si tu navegador envía Global Privacy Control o
        Do Not Track, o has elegido «No medir», Google Analytics no se carga.
      </p>
      <p>Puedes aceptar, rechazar o retirar tu consentimiento en cualquier momento; al retirarlo se borran las cookies <code>_ga</code>.
        Tu elección se guarda solo en este navegador y, pasados 24 meses, te la volveremos a pedir.</p>
      {gaConfigurado && <PreferenciaCookies/>}

      {process.env.CLOUDFLARE_WEB_ANALYTICS_TOKEN && <>
        <h2>Estadísticas de visitas</h2>
        <p>
          Usamos Cloudflare Web Analytics para contar visitas de forma agregada. No instala cookies
          ni crea perfiles de visitantes; solo mide páginas vistas y rendimiento.
        </p>
      </>}

      <h2>Tus derechos</h2>
      <p>
        Puedes solicitar acceso, rectificación, supresión, limitación y portabilidad,
        y ejercer oposición cuando proceda. También puedes retirar tu consentimiento
        sin afectar a la licitud del tratamiento anterior.
      </p>

      <p>
        Para ejercer estos derechos puedes contactar en{" "}
        <a className="text-link" href="mailto:privacidad@proximolar.es">
          privacidad@proximolar.es
        </a>.
      </p>

      <p>
        Puedes presentar una reclamación ante la{" "}
        <a className="text-link" href="https://www.aepd.es">
          Agencia Española de Protección de Datos
        </a>.
      </p>
    </article>
  );
}
