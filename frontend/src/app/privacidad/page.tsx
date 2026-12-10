import { crearMetadata } from "@/lib/seo";
import { PreferenciaMedicion } from "@/components/PreferenciaMedicion";

export const metadata = crearMetadata("Privacidad de las solicitudes", "Información sobre los datos recogidos para gestionar solicitudes de alta, publicidad y propuestas de eventos.", "/privacidad", false);

// Explica el tratamiento de datos asociado a las solicitudes de alta, publicidad y propuestas de eventos.
export default function Privacidad() {
  return (
    <article className="container section solicitud-pagina">
      <h1>Privacidad de las solicitudes</h1>
      <p>Versión: 10 de diciembre de 2026.</p>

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
