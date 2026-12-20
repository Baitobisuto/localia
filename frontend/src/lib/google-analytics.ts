// Activación de Google Analytics 4 según el entorno del build/servidor, válida en Vercel y en Docker/`next start`.
type Entorno = Record<string, string | undefined>;

// Devuelve el ID de medición solo si es válido, el build es de producción y no es la instancia del panel. En Vercel exige
// además VERCEL_ENV=production (previews y development quedan fuera); fuera de Vercel basta NODE_ENV=production.
// El componente sigue limitando la carga al dominio canónico, a rutas no excluidas y al consentimiento expreso.
export function idGoogleAnalytics(env: Entorno): string | undefined {
  const id = env.NEXT_PUBLIC_GA_MEASUREMENT_ID ?? "";
  if (!/^G-[A-Z0-9]{4,15}$/.test(id)) return undefined;
  if (env.NODE_ENV !== "production" || env.ADMIN_HABILITADO === "true") return undefined;
  if (env.VERCEL_ENV && env.VERCEL_ENV !== "production") return undefined;
  return id;
}
