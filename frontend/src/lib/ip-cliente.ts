// IP del visitante para los límites de abuso (nunca se guarda). Se lee primero el primer valor de X-Forwarded-For porque
// tanto Vercel como Caddy (sin trusted_proxies) lo sustituyen por la IP real de la conexión; X-Real-IP solo se usa como
// respaldo, ya que Caddy no la fija por defecto y el cliente podría elegirla (hallazgo F2). Devuelve undefined si no es una IP.
export function ipCliente(cabeceras: Headers): string | undefined {
  const ip = cabeceras.get("x-forwarded-for")?.split(",")[0]?.trim() || cabeceras.get("x-real-ip")?.trim();
  return ip && /^[0-9a-fA-F:.]{2,45}$/.test(ip) ? ip : undefined;
}
