import Image from "next/image";
import { MedirVista } from "@/components/Medicion";
import Link from "next/link";
import { notFound, permanentRedirect } from "next/navigation";
import { ErrorApi, buscarRedireccionComercio, obtenerComercioPorSlug } from "@/lib/api";
import { crearMetadata, crearSchemaComercio, esComercioIndexable } from "@/lib/seo";
import { obtenerCatalogoLocal } from "@/lib/seo-local";
import { MigasPan } from "./MigasPan";
import { JsonLd } from "./JsonLd";
import { TarjetaComercio } from "./TarjetaComercio";
import { detalleApertura, esFotoHistorica, esFotoReal, estadoApertura, formatearHora, formatearFecha, formatearTelefono, numeroContacto, resumirHorario, rutaComercio, urlComoLlegar, urlImagen, urlPublica } from "@/lib/enlaces";
import { portadaIlustrativa } from "@/lib/imagenes-comercios";
import { sitio } from "@/lib/seo";
import type { ComercioResumen } from "@/lib/types";
import { Icono } from "./Icono";

// Distingue una ficha ausente de un fallo de conexión sin disfrazar errores como 404. Si la URL municipal es antigua
// (slug cambiado o fusión registrados en el panel), redirige de forma permanente a la vigente.
export async function cargarFicha(slug: string, municipio?: string) {
  if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(slug) || slug.length > 160 || (municipio && (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(municipio) || municipio.length > 120))) notFound();
  try { return await obtenerComercioPorSlug(slug, municipio); }
  catch (error) {
    if (!(error instanceof ErrorApi) || error.estado !== 404) throw error;
    const destino = municipio ? await buscarRedireccionComercio(municipio, slug) : undefined;
    if (destino) permanentRedirect(destino);
    notFound();
  }
}

// Comparte canonical municipal, construye título y descripción solo con datos registrados y excluye demos o fichas pobres.
// La tarjeta social usa la primera foto real autorizada; sin ella, la imagen genérica del sitio.
export async function metadataFicha(slug: string, municipio?: string) {
  const c = await cargarFicha(slug, municipio);
  const nombre = c.nombre.includes(c.municipio.nombre) ? c.nombre : `${c.nombre} en ${c.municipio.nombre}`;
  const telefono = numeroContacto(c.telefono) && c.telefono ? formatearTelefono(c.telefono) : undefined;
  const datos = c.horarios.length ? "horario, teléfono y cómo llegar" : telefono ? "teléfono y cómo llegar" : "dirección y cómo llegar";
  const horario = resumirHorario(c.horarios);
  const descripcion = [
    c.descripcion?.trim() || `${c.categoria.nombre} en ${c.municipio.nombre}.`,
    c.direccion ? `Dirección: ${c.direccion}, ${[c.codigoPostal, c.municipio.nombre].filter(Boolean).join(" ")}.` : "",
    horario ? `Horario: ${horario}.` : "",
    telefono ? `Tel. ${telefono}.` : "",
  ].filter(Boolean).join(" ");
  const foto = c.imagenes.find(esFotoReal);
  return crearMetadata(`${nombre}: ${datos}`, descripcion, rutaComercio(c), esComercioIndexable(c), foto && !c.demo ? urlImagen(foto.url) : undefined);
}

// Renderiza una única ficha para ambas rutas, mostrando solo contactos comprobados, accesos útiles y negocios relacionados.
// Las migas de pan solo enlazan páginas indexables: sin guía municipal publicada se omite el nivel del municipio.
export async function FichaComercio({ slug, municipio }: { slug: string; municipio?: string }) {
  const c = await cargarFicha(slug, municipio);
  const telefono = numeroContacto(c.telefono);
  const whatsapp = numeroContacto(c.whatsapp);
  const web = urlPublica(c.web), instagram = urlPublica(c.instagram), facebook = urlPublica(c.facebook ?? undefined), mapa = urlPublica(c.googleMapsUrl);
  const comoLlegar = urlComoLlegar(c);
  const schema = crearSchemaComercio(c);
  // El catálogo solo aporta migas, landing y relacionados: si falla, la ficha (dato principal ya cargado) se sirve sin ellos.
  const catalogo = await obtenerCatalogoLocal(c.municipio.slug).catch(() => ({ municipio: undefined, comercios: [] as ComercioResumen[], landings: [] as { categoria: { slug: string }; ruta: string; titulo: string }[] }));
  const tieneMunicipio = Boolean(catalogo.municipio) && catalogo.comercios.length > 0;
  const rutaMunicipio = tieneMunicipio ? `/${c.municipio.slug}` : `/comercios?municipio=${c.municipio.slug}`;
  const landing = tieneMunicipio ? catalogo.landings.find(l => l.categoria.slug === c.categoria.slug) : undefined;
  const rutaCategoria = landing?.ruta ?? `/comercios?municipio=${c.municipio.slug}&categoria=${c.categoria.slug}`;
  const dias = ["Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];
  const fotos = c.imagenes.filter(esFotoReal);
  const imagenPrincipal = fotos[0];
  const portada = portadaIlustrativa(c);
  const datosOsm = c.fuentes.some(f => f.url.includes("openstreetmap.org"));
  const apertura = estadoApertura(c.horarios);
  const detalle = apertura ? detalleApertura(c.horarios) : null;
  const horario = resumirHorario(c.horarios);
  const nombreVisible = c.nombre.replace(" · Demo", "");
  const otros = tieneMunicipio ? catalogo.comercios.filter(o => o.id !== c.id) : [];
  const relacionados = [...otros.filter(o => o.categoria.slug === c.categoria.slug), ...otros.filter(o => o.categoria.slug !== c.categoria.slug)].slice(0, 3);
  const urlFicha = `${new URL(rutaComercio(c), sitio).href}?o=whatsapp`;
  const solicitud = (motivo: string) => `/alta-comercio?ficha=${encodeURIComponent(c.slug)}&motivo=${motivo}`;
  return <div className="container section detail" data-medir-comercio={c.id}>
    <MedirVista tipo="VISTA_COMERCIO" comercioId={c.id}/>
    {schema && <JsonLd datos={schema}/>}
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, ...(tieneMunicipio ? [{ nombre: c.municipio.nombre, ruta: rutaMunicipio }] : []), ...(landing ? [{ nombre: landing.titulo, ruta: landing.ruta }] : []), { nombre: c.nombre, ruta: rutaComercio(c) }]}/>
    {c.demo && <p className="demo-notice"><span>Negocio ficticio · Demo</span> Esta ficha es un ejemplo de desarrollo, sin datos de contacto reales.</p>}
    <div className="detail-heading"><div><Link className="eyebrow" href={rutaCategoria}>{c.categoria.nombre}</Link><h1>{c.nombre}</h1><p className="inline-location"><Icono nombre="pin" size={18}/>{c.direccion ? `${c.direccion}, ${c.municipio.nombre}` : c.municipio.nombre}</p></div>
      <div className="detail-badges">{apertura && <span className={`pill estado-${apertura}`}><Icono nombre="clock" size={15}/>{apertura === "abierto" ? "Abierto ahora" : "Cerrado ahora"}{detalle && ` · ${detalle}`}</span>}{c.destacado && <span className="pill">✦ Destacado</span>}</div></div>
    {imagenPrincipal
      ? <figure className="ficha-foto"><div className="detail-cover"><Image src={urlImagen(imagenPrincipal.url)} alt={imagenPrincipal.textoAlternativo} width={1280} height={960} priority sizes="(max-width: 900px) 100vw, 1200px"/>
          {esFotoHistorica(imagenPrincipal) && <span className="placeholder-badge">Fotografía histórica · {imagenPrincipal.fechaCaptura?.slice(0, 4)}</span>}</div>
        <figcaption>{esFotoHistorica(imagenPrincipal) && <strong>Foto de archivo: el aspecto actual puede ser distinto. </strong>}{imagenPrincipal.muestraEstablecimiento === false && "Entorno del negocio. "}{imagenPrincipal.autor && <>Foto: {imagenPrincipal.autor}</>}{imagenPrincipal.licencia && <>{" · "}{urlPublica(imagenPrincipal.fuenteUrl) ? <a href={urlPublica(imagenPrincipal.fuenteUrl)} target="_blank" rel="noopener noreferrer license">{imagenPrincipal.licencia}</a> : imagenPrincipal.licencia}</>}
          {" · "}<Link href={solicitud("fotos")}>¿Tienes fotos actuales?</Link></figcaption></figure>
      : portada.clase === "foto"
        ? <figure className="ficha-foto"><div className="detail-cover"><Image src={portada.src} alt={portada.alt} width={1200} height={800} priority sizes="(max-width: 900px) 100vw, 1200px"/>
            <span className="placeholder-badge">Foto ilustrativa</span></div>
          <figcaption>Foto ilustrativa del tipo de negocio, no de {nombreVisible}: {portada.foto.autor ?? "autor desconocido"}{" · "}
            {portada.foto.licenciaUrl ? <a href={portada.foto.licenciaUrl} target="_blank" rel="noopener noreferrer license">{portada.foto.licencia}</a> : portada.foto.licencia}
            {" · "}<a href={portada.foto.fuente} target="_blank" rel="noopener noreferrer">Wikimedia Commons</a>
            {!c.demo && <>{" · "}<Link href={solicitud("fotos")}>Enviar fotos del negocio</Link></>}</figcaption></figure>
        : <div className="detail-cover"><Image src={portada.src} alt="" width={1200} height={800} priority/><span className="placeholder-badge">Ilustración</span></div>}
    {fotos.length > 1 && <div className="gallery">{fotos.slice(1).map((i, n) => <Image key={`${i.url}-${n}`} src={urlImagen(i.url)} alt={i.textoAlternativo} width={400} height={280} loading="lazy"/>)}</div>}
    <div className="detail-columns"><div>
      <section className="detail-section"><span className="eyebrow">CONOCE EL NEGOCIO</span><h2>Un poco sobre {nombreVisible}</h2><p className="description">{c.descripcion ?? "La descripción de este negocio todavía no está disponible."}</p>{c.servicios && <p><strong>Servicios:</strong> {c.servicios}</p>}</section>
      <section className="detail-section"><h2><Icono nombre="pin"/>Dónde encontrarlo</h2>{c.direccion ? <address>{c.direccion}<br/>{c.codigoPostal} {c.municipio.nombre}</address> : <p>Dirección pendiente de confirmar.</p>}
        <div className="detail-links">{comoLlegar && <a data-medir="CLIC_COMO_LLEGAR" href={comoLlegar} target="_blank" rel="noopener noreferrer" className="text-link">Cómo llegar <Icono nombre="arrow" size={18}/></a>}{mapa && <a href={mapa} target="_blank" rel="noopener noreferrer" className="text-link">Ver ubicación en el mapa <Icono nombre="arrow" size={18}/></a>}</div></section>
      {!c.demo && <section className="detail-section" aria-labelledby="preguntas-titulo"><h2 id="preguntas-titulo">Preguntas frecuentes sobre {nombreVisible}</h2>
        <h3>¿Dónde está {nombreVisible}?</h3><p>{c.direccion ? `En ${c.direccion}, ${[c.codigoPostal, c.municipio.nombre].filter(Boolean).join(" ")}.` : "La dirección todavía no está confirmada en el directorio."}</p>
        <h3>¿Cuál es el horario de {nombreVisible}?</h3><p>{horario ? `Según la información publicada, abre ${horario}. Puede variar en festivos: confírmalo con el establecimiento.` : c.horarios.length ? "Consulta el horario semanal publicado en esta ficha y confírmalo con el establecimiento en festivos." : web ? "Todavía no tenemos un horario confirmado. Consúltalo en su sitio web oficial o llamando al establecimiento." : "Todavía no tenemos un horario confirmado. Te recomendamos contactar con el establecimiento antes de ir."}</p>
        {c.telefono && telefono && <><h3>¿Cuál es el teléfono de {nombreVisible}?</h3><p>Puedes llamar al <a data-medir="CLIC_LLAMAR" href={`tel:${telefono}`}>{formatearTelefono(c.telefono)}</a>.</p></>}
      </section>}
      <section className="detail-section verification-info"><h2>Fuentes</h2>
        {c.fuentes.length > 0 ? <ul className="sources">{c.fuentes.map((f, i) => <li key={i}>{urlPublica(f.url) ? <a href={urlPublica(f.url)} target="_blank" rel="noopener noreferrer">{f.tipoFuente.replaceAll("_", " ").toLowerCase()} <Icono nombre="arrow" size={15}/></a> : <span>Fuente registrada</span>}<span>Consultada el {formatearFecha(f.fechaConsulta)}</span></li>)}</ul> : <p>{c.demo ? "Los ejemplos ficticios no tienen fuentes comerciales reales." : "Todavía no hay fuentes públicas registradas."}</p>}
        {datosOsm && <p className="small-note">Parte de los datos procede de <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">© colaboradores de OpenStreetMap</a> (licencia ODbL).</p>}
      </section>
      {!c.demo && <section className="detail-section propietarios" aria-labelledby="propietarios-titulo"><h2 id="propietarios-titulo">¿Es tu negocio?</h2><p>Ayúdanos a mantener la ficha al día. Revisamos cada solicitud antes de publicar cambios.</p>
        <ul><li><Link href={solicitud("correccion")}>Corregir o completar datos</Link></li><li><Link href={solicitud("fotos")}>Enviar fotografías del negocio</Link></li><li><Link href={solicitud("horario")}>Enviar o actualizar el horario</Link></li><li><Link href={solicitud("menu")}>Enviar menú u oferta</Link></li><li><Link href={solicitud("propiedad")}>Solicitar la gestión de esta ficha</Link></li></ul></section>}
    </div><aside className="contact-panel"><h2>Hablamos de tú a tú</h2><p>Contacta directamente con el negocio.</p><div className="contact-actions">
      {telefono && c.telefono && <a className="button" data-medir="CLIC_LLAMAR" href={`tel:${telefono}`}><Icono nombre="phone" size={18}/>Llamar · {formatearTelefono(c.telefono)}</a>}
      {whatsapp && <a className="button button-outline" data-medir="CLIC_WHATSAPP" href={`https://wa.me/${whatsapp.replace("+", "")}`} target="_blank" rel="noopener noreferrer"><Icono nombre="chat" size={18}/>Enviar WhatsApp</a>}
      {comoLlegar && <a className="button button-outline" data-medir="CLIC_COMO_LLEGAR" href={comoLlegar} target="_blank" rel="noopener noreferrer"><Icono nombre="pin" size={18}/>Cómo llegar</a>}
      {web && <a className="contact-link" data-medir="CLIC_WEB" href={web} target="_blank" rel="noopener noreferrer"><Icono nombre="globe" size={18}/>Sitio web <Icono nombre="arrow" size={17}/></a>}
      {instagram && <a className="contact-link" href={instagram} target="_blank" rel="noopener noreferrer"><Icono nombre="instagram" size={18}/>Instagram <Icono nombre="arrow" size={17}/></a>}
      {facebook && <a className="contact-link" href={facebook} target="_blank" rel="noopener noreferrer">Facebook <Icono nombre="arrow" size={17}/></a>}
      {c.email && /^[^\s@?]+@[^\s@?]+\.[^\s@?]+$/.test(c.email) && <a className="contact-link" href={`mailto:${c.email}`}>Correo electrónico <Icono nombre="arrow" size={17}/></a>}
      {!telefono && !whatsapp && !web && !instagram && !facebook && !c.email && <div className="unavailable"><Icono nombre="chat"/><span>Contacto todavía no disponible.</span></div>}
      {!c.demo && <a className="contact-link" data-medir="CLIC_COMPARTIR" href={`https://wa.me/?text=${encodeURIComponent(`${nombreVisible} en ${c.municipio.nombre}: ${urlFicha}`)}`} target="_blank" rel="noopener noreferrer"><Icono nombre="chat" size={18}/>Compartir por WhatsApp <Icono nombre="arrow" size={17}/></a>}
    </div><div className="hours"><h2><Icono nombre="clock" size={20}/>Horario</h2>{c.horariosEspeciales?.length ? <ul className="horarios-especiales" aria-label="Horarios especiales y cierres">{c.horariosEspeciales.map(e => <li key={e.fechaInicio}><strong>{e.fechaInicio === e.fechaFin ? formatearFecha(e.fechaInicio) : `${formatearFecha(e.fechaInicio)} – ${formatearFecha(e.fechaFin)}`}:</strong> {e.cerrado ? "Cerrado" : `${formatearHora(e.horaApertura ?? "")} – ${formatearHora(e.horaCierre ?? "")}`}{e.motivo && ` (${e.motivo})`}</li>)}</ul> : null}{c.horarios.length ? <><dl>{dias.map((dia, indice) => { const franjas = c.horarios.filter(h => h.diaSemana === indice + 1); return <div key={dia}><dt>{dia}</dt><dd>{franjas.length ? franjas.map((h, i) => <span key={i}>{h.cerrado ? "Cerrado" : `${formatearHora(h.horaApertura)} – ${formatearHora(h.horaCierre)}`}</span>) : "No disponible"}</dd></div>; })}</dl>{c.notaHorario && <p className="nota-horario">{c.notaHorario}</p>}<p>Horario según la fuente indicada. Puede variar en festivos.</p></> : <><p className="horario-no-disponible">Horario no disponible.</p>{!c.demo && <Link className="text-link" href={solicitud("horario")}>¿Conoces su horario? Envíanoslo <Icono nombre="arrow" size={16}/></Link>}</>}</div></aside></div>
    {relacionados.length > 0 && <section className="section" aria-labelledby="relacionados-titulo"><h2 id="relacionados-titulo">Más negocios en {c.municipio.nombre}</h2><div className="business-grid">{relacionados.map(o => <TarjetaComercio key={o.id} comercio={o}/>)}</div></section>}
    {!c.demo && (telefono || comoLlegar) && <nav className="acciones-fijas" aria-label="Acciones rápidas">
      {telefono && <a data-medir="CLIC_LLAMAR" href={`tel:${telefono}`}><Icono nombre="phone" size={18}/>Llamar</a>}
      {comoLlegar && <a data-medir="CLIC_COMO_LLEGAR" href={comoLlegar} target="_blank" rel="noopener noreferrer"><Icono nombre="pin" size={18}/>Cómo llegar</a>}
      <a data-medir="CLIC_COMPARTIR" href={`https://wa.me/?text=${encodeURIComponent(`${nombreVisible} en ${c.municipio.nombre}: ${urlFicha}`)}`} target="_blank" rel="noopener noreferrer"><Icono nombre="chat" size={18}/>Compartir</a>
    </nav>}
    <Link className="text-link" href={rutaMunicipio}>Seguir explorando {c.municipio.nombre}<Icono nombre="arrow" size={18}/></Link>
  </div>;
}
