// Gráfico de barras diario de una sola serie, en SVG sin dependencias, con un único eje y la cifra de cada día al pasar el
// ratón (<title>). Siempre acompañado de la tabla del informe, que es la vista accesible equivalente.
export function GraficoBarras({ titulo, dias, valor }: { titulo: string; dias: { fecha: string }[]; valor: (i: number) => number }) {
  const ancho = 640, alto = 160, izq = 36, abajo = 22, arriba = 8;
  const valores = dias.map((_, i) => valor(i));
  const maximo = Math.max(1, ...valores);
  const paso = (ancho - izq) / Math.max(1, dias.length);
  const barra = Math.max(1, Math.min(18, paso - 2));
  const y = (v: number) => alto - abajo - (v / maximo) * (alto - abajo - arriba);
  const total = valores.reduce((a, b) => a + b, 0);
  return <figure className="informe-grafico">
    <figcaption>{titulo} por día <span className="admin-nota">(total {total}; máximo diario {Math.max(0, ...valores)})</span></figcaption>
    <svg viewBox={`0 0 ${ancho} ${alto}`} role="img" aria-label={`${titulo} por día, del ${dias[0]?.fecha} al ${dias.at(-1)?.fecha}. Total ${total}. Detalle en la tabla de evolución.`}>
      <line x1={izq} x2={ancho} y1={y(0)} y2={y(0)} className="informe-eje"/>
      <line x1={izq} x2={ancho} y1={y(maximo)} y2={y(maximo)} className="informe-rejilla"/>
      <text x={izq - 6} y={y(maximo) + 4} textAnchor="end" className="informe-etiqueta">{maximo}</text>
      <text x={izq - 6} y={y(0) + 4} textAnchor="end" className="informe-etiqueta">0</text>
      {valores.map((v, i) => <g key={dias[i].fecha}>
        <title>{`${dias[i].fecha}: ${v}`}</title>
        <rect x={izq + i * paso} y={arriba} width={paso} height={alto - abajo - arriba} fill="transparent"/>
        {v > 0 && <rect x={izq + i * paso + (paso - barra) / 2} y={y(v)} width={barra} height={y(0) - y(v)} rx={Math.min(4, barra / 2)} className="informe-barra"/>}
      </g>)}
      <text x={izq} y={alto - 6} className="informe-etiqueta">{dias[0]?.fecha}</text>
      <text x={ancho} y={alto - 6} textAnchor="end" className="informe-etiqueta">{dias.at(-1)?.fecha}</text>
    </svg>
  </figure>;
}
