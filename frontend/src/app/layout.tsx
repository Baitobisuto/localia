import type { Metadata } from "next";
import Link from "next/link";
import { Icono } from "@/components/Icono";
import { Medicion } from "@/components/Medicion";
import { GoogleAnalytics } from "@/components/GoogleAnalytics";
import { sitio, indexable } from "@/lib/seo";
import "./globals.css";

export const metadata: Metadata = {
  metadataBase: sitio,
  title: { default: "ProxiMolar · Lo bueno está cerca", template: "%s | ProxiMolar" },
  description: "Descubre negocios locales en El Molar. Encuentra tiendas, restaurantes y servicios cerca de ti.",
  robots: { index: indexable, follow: true },
  verification: { google: process.env.GOOGLE_SITE_VERIFICATION || undefined },
};

// Analítica sin cookies, desactivada por defecto; solo se activa con un token válido configurado en el entorno.
const tokenAnalitica = /^[a-f0-9]{32}$/.test(process.env.CLOUDFLARE_WEB_ANALYTICS_TOKEN ?? "") ? process.env.CLOUDFLARE_WEB_ANALYTICS_TOKEN : undefined;

// Google Analytics 4: solo con un ID válido, en el despliegue de producción de Vercel y nunca en la instancia del panel.
// Las previsualizaciones (VERCEL_ENV=preview) y el desarrollo quedan excluidos; además solo actúa en el dominio canónico.
const idGoogleAnalytics = /^G-[A-Z0-9]{4,15}$/.test(process.env.NEXT_PUBLIC_GA_MEASUREMENT_ID ?? "") && process.env.VERCEL_ENV === "production"
  && process.env.NODE_ENV === "production" && process.env.ADMIN_HABILITADO !== "true" ? process.env.NEXT_PUBLIC_GA_MEASUREMENT_ID : undefined;

// Mantiene la navegación, el acceso directo al contenido y el pie compartidos.
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="es"><body>
    <a className="skip-link" href="#contenido">Saltar al contenido</a>
    <header className="cabecera"><div className="container cabecera-interior">
      <Link href="/" className="logo" aria-label="ProxiMolar, inicio"><span className="logo-mark"><Icono nombre="store" size={22} /></span>ProxiMolar<span className="logo-dot">.</span></Link>
      <nav className="nav-principal" aria-label="Navegación principal">
        <Link href="/comercios">Explorar</Link><Link href="/agenda">Agenda</Link><Link href="/el-molar/abierto-ahora">Abierto ahora</Link><Link href="/el-molar">Guía de El Molar</Link>
      </nav>
      <Link href="/alta-comercio" className="button cabecera-cta">Añade tu negocio</Link>
      <details className="menu-movil"><summary aria-label="Abrir menú"><Icono nombre="menu" size={22}/><span>Menú</span></summary>
        <nav aria-label="Menú móvil"><Link href="/comercios"><Icono nombre="search" size={18}/>Explorar negocios</Link><Link href="/agenda"><Icono nombre="calendar" size={18}/>Agenda</Link><Link href="/el-molar/abierto-ahora"><Icono nombre="clock" size={18}/>Abierto ahora</Link>
          <Link href="/el-molar"><Icono nombre="pin" size={18}/>Guía de El Molar</Link><Link href="/alta-comercio"><Icono nombre="store" size={18}/>Añade tu negocio</Link></nav>
      </details>
    </div></header>
    <main id="contenido">{children}</main>
    <footer className="pie"><div className="container pie-columnas">
      <div className="pie-marca"><span className="logo">ProxiMolar<span className="logo-dot">.</span></span><p>La guía local de comercios y servicios de El Molar (Madrid). Datos con fuente pública y fecha de consulta.</p></div>
      <nav aria-labelledby="pie-explora"><h2 id="pie-explora">Explora</h2><ul><li><Link href="/comercios">Todos los negocios</Link></li><li><Link href="/el-molar/abierto-ahora">Abierto ahora</Link></li><li><Link href="/agenda">Agenda de eventos</Link></li><li><Link href="/el-molar">Guía de El Molar</Link></li></ul></nav>
      <nav aria-labelledby="pie-categorias"><h2 id="pie-categorias">Categorías</h2><ul><li><Link href="/el-molar/restauracion">Restaurantes y bares</Link></li><li><Link href="/el-molar/motor">Talleres y motor</Link></li><li><Link href="/el-molar/hogar-y-reparaciones">Hogar y reparaciones</Link></li><li><Link href="/el-molar/salud">Salud</Link></li></ul></nav>
      <nav aria-labelledby="pie-negocios"><h2 id="pie-negocios">Para negocios</h2><ul><li><Link href="/alta-comercio">Añade tu negocio</Link></li><li><Link href="/alta-comercio?motivo=fotos">Envía fotos de tu negocio</Link></li><li><Link href="/publicidad">Anúnciate</Link></li><li><Link href="/privacidad">Privacidad</Link></li>{idGoogleAnalytics && <li><Link href="/privacidad#cookies">Preferencias de cookies</Link></li>}</ul></nav>
    </div><div className="container pie-legal"><span>© {new Date().getFullYear()} ProxiMolar</span><span>Fuentes: directorio municipal de El Molar, webs oficiales de cada negocio y © colaboradores de OpenStreetMap (ODbL).</span></div></footer>
    <Medicion/>
    {idGoogleAnalytics && <GoogleAnalytics id={idGoogleAnalytics} dominio={sitio.hostname}/>}
    {tokenAnalitica && <script defer src="https://static.cloudflareinsights.com/beacon.min.js" data-cf-beacon={JSON.stringify({ token: tokenAnalitica })}/>}
  </body></html>;
}
