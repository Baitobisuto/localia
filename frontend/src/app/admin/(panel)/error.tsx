"use client";

import Link from "next/link";

// Error al cargar una sección del panel (backend caído o respuesta inesperada), sin detalles internos. La sesión caducada
// no llega aquí: api-admin redirige al acceso antes.
export default function ErrorPanel({ retry }: { retry: () => void }) {
  return <div className="admin-error-pagina" role="alert">
    <h1>No se ha podido cargar esta sección</h1>
    <p>El servidor no ha respondido como se esperaba. Inténtalo de nuevo en unos instantes; si persiste, revisa que el backend esté en marcha.</p>
    <p className="admin-acciones"><button type="button" className="button button-pequeno" onClick={() => retry()}>Reintentar</button>
      <Link className="button button-outline button-pequeno" href="/admin">Ir al inicio del panel</Link></p>
  </div>;
}
