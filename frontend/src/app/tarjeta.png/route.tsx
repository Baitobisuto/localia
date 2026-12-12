import { ImageResponse } from "next/og";
export const dynamic = "force-static";

// Tarjeta social genérica (/tarjeta.png), propia y sin imágenes ni fuentes remotas.
export function GET() {
  return new ImageResponse(<div style={{ display: "flex", width: "100%", height: "100%", background: "#f8f6ef", color: "#244a3c", padding: "70px", flexDirection: "column", justifyContent: "space-between" }}><span style={{ fontSize: 46 }}>ProxiMolar.</span><span style={{ fontSize: 84, lineHeight: 1.05 }}>Planes, eventos y comercios</span><span style={{ fontSize: 30 }}>Los pueblos del norte de Madrid y la Sierra Norte</span></div>, { width: 1200, height: 630 });
}
