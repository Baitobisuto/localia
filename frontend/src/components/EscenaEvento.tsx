import type { ReactNode } from "react";

// Escenas ilustradas propias (SVG generado, sin red ni licencias de terceros) para planes sin imagen propia y para los
// pueblos. Son ilustraciones, nunca fotografías: se muestran como imagen decorativa y no representan el evento concreto.
// Se sirven como ficheros estáticos de /public/escenas (generados con `npm run escenas`) para no engordar el HTML.

export const TIPOS_ESCENA = ["sierra", "fiesta", "musica", "escenario", "cine", "mercado", "mesa", "galeria", "infantil", "deporte", "pueblo", "letras"] as const;
export const PALETAS_ESCENA = 3;
export const VARIACIONES_ESCENA = 4;

export type TipoEscena = typeof TIPOS_ESCENA[number];

const ESCENA_CATEGORIA: Record<string, [TipoEscena, number?]> = {
  fiestas: ["fiesta"], juventud: ["fiesta"], musica: ["musica"], "teatro-y-danza": ["escenario"], cine: ["cine"],
  exposiciones: ["galeria"], talleres: ["galeria", 0], infantil: ["infantil"], deporte: ["deporte"], naturaleza: ["sierra"],
  gastronomia: ["mesa"], "mercados-y-ferias": ["mercado"], patrimonio: ["pueblo", 1], tradiciones: ["pueblo", 2],
  "literatura-y-charlas": ["letras"], mayores: ["letras", 0], otros: ["sierra"],
};

// Escena (y variante fija, si la categoría la pide) que corresponde a una categoría de la agenda; sierra por defecto.
export function escenaCategoria(slug: string): { tipo: TipoEscena; variante?: number } {
  const [tipo, variante] = ESCENA_CATEGORIA[slug] ?? ["sierra"];
  return { tipo, variante };
}

// Semilla estable a partir de un texto (FNV-1a), para que cada pueblo tenga siempre la misma escena.
export function semillaTexto(texto: string): number {
  let h = 2166136261;
  for (const c of texto) { h ^= c.charCodeAt(0); h = Math.imul(h, 16777619); }
  return h >>> 0;
}

// Generador pseudoaleatorio determinista (mulberry32): el mismo plan produce siempre la misma composición.
function aleatorio(semilla: number) {
  let a = (semilla >>> 0) || 1;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

type Ctx = { id: string; p: string[]; r: () => number };
const n = (v: number) => Math.round(v * 10) / 10;

// Cielo o pared en degradado vertical.
function fondo({ id, p }: Ctx, a = p[0], b = p[1]) {
  return <><defs><linearGradient id={`${id}f`} x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor={a}/><stop offset="1" stopColor={b}/></linearGradient></defs>
    <rect width="480" height="300" fill={`url(#${id}f)`}/></>;
}

// Cresta montañosa generada: base y amplitud en píxeles, con un punto cada «paso».
function cresta(r: () => number, base: number, amplitud: number, paso = 60) {
  let d = `M0 ${n(base - r() * amplitud)}`;
  for (let x = paso / 2; x <= 480 + paso; x += paso / 2) d += ` L${n(x)} ${n(base - r() * amplitud)}`;
  return `${d} V300 H0Z`;
}

// Punto de una curva cuadrática (guirnaldas y cables de luces).
function cuadratica(t: number, p0: number[], p1: number[], p2: number[]) {
  const u = 1 - t;
  return [u * u * p0[0] + 2 * u * t * p1[0] + t * t * p2[0], u * u * p0[1] + 2 * u * t * p1[1] + t * t * p2[1]];
}

// Puntos de luz desenfocados.
function bokeh({ r }: Ctx, color: string, cantidad: number, alto = 300) {
  return Array.from({ length: cantidad }, (_, i) => <circle key={`b${i}`} cx={n(r() * 480)} cy={n(r() * alto)} r={n(4 + r() * 22)} fill={color} opacity={n(.08 + r() * .22)}/>);
}

const ESCENAS: Record<TipoEscena, { paletas: string[][]; pintar: (c: Ctx) => ReactNode }> = {
  sierra: {
    paletas: [["#f6d7a7", "#f2b48a", "#b5b9a0", "#7b9277", "#3f5f48", "#fff3d6", "#2a4535"],
      ["#cfe3ea", "#eef3e6", "#a9c1b8", "#6e9284", "#3d6553", "#fffbe8", "#284838"],
      ["#3b4a6b", "#d08566", "#6d6585", "#4a4866", "#2a2c44", "#ffd3a1", "#1d1f33"]],
    pintar: c => { const { p, r } = c; const sol = 90 + r() * 300; return <>{fondo(c)}
      <circle cx={n(sol)} cy="92" r="46" fill={p[5]} opacity=".35"/><circle cx={n(sol)} cy="92" r="30" fill={p[5]}/>
      <path d={cresta(r, 175, 70)} fill={p[2]}/><path d={cresta(r, 215, 55, 80)} fill={p[3]}/><path d={cresta(r, 262, 28, 120)} fill={p[4]}/>
      {Array.from({ length: 9 }, (_, i) => { const x = 10 + r() * 460, y = 262 + r() * 34, h = 22 + r() * 26;
        return <path key={i} d={`M${n(x)} ${n(y - h)} L${n(x - h / 3)} ${n(y)} H${n(x + h / 3)}Z`} fill={p[6]}/>; })}</>; },
  },
  fiesta: {
    paletas: [["#2b1b4a", "#8a2d62"], ["#0f3b4a", "#1f6f6b"], ["#4a1426", "#b23a3a"]],
    pintar: c => { const { r } = c; const colores = ["#ffcf5a", "#ff7a59", "#4fd1c5", "#f7f3e8", "#ff5f8f"];
      const guirnalda = (p0: number[], p1: number[], p2: number[], cant: number, t: number, k: string) => <g key={k}>
        <path d={`M${p0[0]} ${p0[1]} Q${p1[0]} ${p1[1]} ${p2[0]} ${p2[1]}`} stroke="#f7f3e8" strokeOpacity=".6" strokeWidth="1.5" fill="none"/>
        {Array.from({ length: cant }, (_, i) => { const [x, y] = cuadratica((i + .5) / cant, p0, p1, p2);
          return <path key={i} d={`M${n(x - t)} ${n(y)} H${n(x + t)} L${n(x)} ${n(y + t * 2.3)}Z`} fill={colores[(i + k.length) % colores.length]}/>; })}</g>;
      return <>{fondo(c)}{bokeh(c, "#ffd98a", 14)}
        {guirnalda([-10, 22], [240, 140], [490, 18], 13, 12, "a")}{guirnalda([-10, 110], [250, 200], [490, 96], 11, 9, "bb")}
        {Array.from({ length: 34 }, (_, i) => <rect key={`c${i}`} x={n(r() * 480)} y={n(130 + r() * 170)} width="7" height="3.5" rx="1"
          fill={colores[i % colores.length]} transform={`rotate(${Math.round(r() * 180)} ${n(r() * 480)} ${n(150 + r() * 150)})`} opacity=".85"/>)}</>; },
  },
  musica: {
    paletas: [["#120f2e", "#3b1d5e", "#ff5fa2", "#7c5cff"], ["#0d1b2a", "#1b4965", "#5fd3ff", "#ffd166"], ["#161616", "#5a1f1f", "#ff8a3d", "#ffd166"]],
    pintar: c => { const { id, p, r } = c; return <>{fondo(c)}
      <defs><linearGradient id={`${id}e`} x1="0" y1="1" x2="0" y2="0"><stop offset="0" stopColor={p[2]}/><stop offset="1" stopColor={p[3]}/></linearGradient></defs>
      {[90, 240, 390].map((x, i) => <path key={i} d={`M${x} -10 L${n(x - 120 + r() * 40)} 300 H${n(x + 80 + r() * 40)}Z`} fill={i === 1 ? p[3] : p[2]} opacity=".14"/>)}
      {bokeh(c, p[3], 10, 180)}
      {Array.from({ length: 24 }, (_, i) => { const h = 18 + Math.abs(Math.sin(i * .7 + r() * 2)) * 110;
        return <rect key={i} x={6 + i * 20} y={n(262 - h)} width="13" height={n(h)} rx="3" fill={`url(#${id}e)`} opacity=".9"/>; })}
      <rect y="250" width="480" height="50" fill="#000" opacity=".35"/>
      {Array.from({ length: 12 }, (_, i) => { const x = n(-10 + i * 44 + r() * 12), y = n(236 + r() * 18), brazo = r() > .7;
        return <g key={`p${i}`} fill="#07060c"><circle cx={x} cy={y} r="16"/><path d={`M${n(x - 28)} 300 Q${n(x - 28)} ${n(y + 18)} ${x} ${n(y + 18)} Q${n(x + 28)} ${n(y + 18)} ${n(x + 28)} 300Z`}/>
          {brazo && <path d={`M${n(x + 14)} ${n(y + 22)} L${n(x + 30)} ${n(y - 34)}`} stroke="#07060c" strokeWidth="10" strokeLinecap="round"/>}</g>; })}</>; },
  },
  escenario: {
    paletas: [["#2a1015", "#7d1d2b", "#b8323f", "#e7b75f"], ["#111a2e", "#1f3a6b", "#3a5da8", "#e7c36f"], ["#10231c", "#1f4d3a", "#2f7556", "#e7c36f"]],
    pintar: c => { const { id, p } = c; const telon = (k: string, espejo: boolean) => <g key={k} transform={espejo ? "translate(480 0) scale(-1 1)" : undefined}>
        <path d="M0 0 H165 C128 90 118 200 150 300 H0Z" fill={`url(#${id}t)`}/>
        {[40, 80, 118].map(x => <path key={x} d={`M${x} 0 C${x - 18} 110 ${x - 24} 210 ${x - 6} 300`} stroke="#000" strokeOpacity=".22" strokeWidth="9" fill="none"/>)}
        <path d="M150 300 C118 200 128 90 165 0" stroke={p[3]} strokeOpacity=".5" strokeWidth="2" fill="none"/></g>;
      return <>{fondo(c, p[0], "#0b0607")}
        <defs><linearGradient id={`${id}t`} x1="0" y1="0" x2="1" y2="0"><stop offset="0" stopColor={p[1]}/><stop offset=".6" stopColor={p[2]}/><stop offset="1" stopColor={p[1]}/></linearGradient>
          <radialGradient id={`${id}l`}><stop offset="0" stopColor="#fff3d1" stopOpacity=".55"/><stop offset="1" stopColor="#fff3d1" stopOpacity="0"/></radialGradient></defs>
        <path d="M240 0 L150 270 H330Z" fill="#fff3d1" opacity=".1"/><ellipse cx="240" cy="268" rx="130" ry="26" fill={`url(#${id}l)`}/>
        <rect y="268" width="480" height="32" fill="#000" opacity=".4"/>{telon("i", false)}{telon("d", true)}
        <rect width="480" height="30" fill={p[1]}/>{Array.from({ length: 14 }, (_, i) => <circle key={i} cx={i * 36 + 12} cy="30" r="18" fill={p[1]}/>)}
        <rect y="8" width="480" height="3" fill={p[3]} opacity=".7"/></>; },
  },
  cine: {
    paletas: [["#101219", "#2b2f3c", "#ffe8b0", "#ffb347"], ["#0e1420", "#223049", "#bfe3ff", "#6fb3ff"], ["#160f14", "#3a2531", "#ffd1dc", "#ff7aa2"]],
    pintar: c => { const { id, p } = c; return <>{fondo(c)}
      <defs><linearGradient id={`${id}p`} x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor={p[2]}/><stop offset="1" stopColor={p[3]}/></linearGradient></defs>
      <rect x="90" y="30" width="300" height="150" rx="8" fill={p[3]} opacity=".18"/><rect x="110" y="44" width="260" height="124" rx="4" fill={`url(#${id}p)`}/>
      <path d="M240 300 L130 168 H350Z" fill={p[2]} opacity=".08"/>
      <g transform="rotate(-14 60 60)"><rect x="-40" y="30" width="230" height="44" fill="#0b0b0f"/>
        {Array.from({ length: 11 }, (_, i) => <g key={i}><rect x={-34 + i * 21} y="34" width="10" height="7" rx="1.5" fill={p[2]} opacity=".7"/><rect x={-34 + i * 21} y="63" width="10" height="7" rx="1.5" fill={p[2]} opacity=".7"/></g>)}</g>
      {[218, 252].map((y, f) => Array.from({ length: 12 }, (_, i) => <rect key={`${f}-${i}`} x={-6 + i * 42 + f * 21} y={y} width="36" height="60" rx="14" fill="#07080b" opacity={f ? 1 : .85}/>))}</>; },
  },
  mercado: {
    paletas: [["#fde8c8", "#f7c59f", "#c8553d", "#2f6f73", "#e0a33a", "#7a5134", "#e9d8bd"],
      ["#dbeee5", "#f5f0e1", "#2f6f73", "#d1495b", "#edae49", "#6b4a33", "#e3dccb"],
      ["#40355f", "#e48a6a", "#d1495b", "#3a7d6e", "#f0b847", "#3d2a24", "#5b4148"]],
    pintar: c => { const { p, r } = c; const frutas = ["#e4572e", "#f3a712", "#76b041", "#ffc914", "#a8201a"];
      const puesto = (x: number, color: string, k: number) => <g key={k}>
        <rect x={x + 8} y="120" width="5" height="150" fill={p[5]}/><rect x={x + 137} y="120" width="5" height="150" fill={p[5]}/>
        {Array.from({ length: 6 }, (_, i) => <rect key={i} x={x + i * 25} y="96" width="25" height="34" fill={i % 2 ? "#fff7ea" : color}/>)}
        {Array.from({ length: 6 }, (_, i) => <circle key={`o${i}`} cx={x + 12.5 + i * 25} cy="130" r="12.5" fill={i % 2 ? "#fff7ea" : color}/>)}
        <rect x={x - 2} y="214" width="154" height="56" rx="4" fill={p[5]}/>
        {Array.from({ length: 9 }, (_, i) => <circle key={`f${i}`} cx={n(x + 12 + i * 16 + r() * 4)} cy={n(206 + r() * 6)} r={n(7 + r() * 3)} fill={frutas[Math.floor(r() * frutas.length)]}/>)}</g>;
      return <>{fondo(c)}<rect y="262" width="480" height="38" fill={p[6]}/>
        <path d="M-10 40 Q240 95 490 36" stroke="#3b2b22" strokeOpacity=".5" fill="none"/>
        {Array.from({ length: 14 }, (_, i) => { const [x, y] = cuadratica((i + .5) / 14, [-10, 40], [240, 95], [490, 36]);
          return <g key={i}><circle cx={n(x)} cy={n(y + 6)} r="9" fill="#ffe39a" opacity=".3"/><circle cx={n(x)} cy={n(y + 6)} r="4" fill="#ffe39a"/></g>; })}
        {puesto(-30, p[2], 0)}{puesto(165, p[3], 1)}{puesto(360, p[4], 2)}</>; },
  },
  mesa: {
    paletas: [["#f3e3cf", "#c8553d"], ["#e3ecdf", "#3d6b4f"], ["#e5e8f2", "#3e5c9a"]],
    pintar: c => { const { id, p, r } = c; const comida = ["#d9643a", "#e8b64c", "#7aa95c", "#a63d40", "#f1d39b"];
      const plato = (x: number, y: number, rad: number, k: number) => <g key={k}><circle cx={x + 4} cy={y + 6} r={rad} fill="#000" opacity=".12"/>
        <circle cx={x} cy={y} r={rad} fill="#fffdf8"/><circle cx={x} cy={y} r={rad * .74} fill="none" stroke="#e8e1d2" strokeWidth="2"/>
        {Array.from({ length: 5 }, (_, i) => <circle key={i} cx={n(x + (r() - .5) * rad * .8)} cy={n(y + (r() - .5) * rad * .8)} r={n(rad * (.14 + r() * .16))} fill={comida[Math.floor(r() * comida.length)]}/>)}</g>;
      return <><defs><pattern id={`${id}m`} width="40" height="40" patternUnits="userSpaceOnUse"><rect width="40" height="40" fill={p[0]}/>
        <rect width="20" height="40" fill={p[1]} opacity=".16"/><rect width="40" height="20" fill={p[1]} opacity=".16"/></pattern></defs>
        <rect width="480" height="300" fill={`url(#${id}m)`}/>
        {plato(130, 150, 78, 0)}{plato(330, 110, 60, 1)}{plato(360, 245, 46, 2)}
        <circle cx="250" cy="250" r="26" fill="#fff" opacity=".55"/><circle cx="250" cy="250" r="18" fill="#a63d40" opacity=".55"/>
        <g fill="#b9b2a2"><rect x="226" y="70" width="7" height="86" rx="3.5"/>{[0, 1, 2, 3].map(i => <rect key={i} x={219 + i * 6} y="34" width="3" height="34" rx="1.5"/>)}
          <path d="M219 62 h21 v6 a10 10 0 0 1 -10 10 a10 10 0 0 1 -11 -10Z"/>
          <path d="M252 34 q14 10 10 64 v58 a3.5 3.5 0 0 1 -7 0 v-56 h-3Z"/></g></>; },
  },
  galeria: {
    paletas: [["#efe9df", "#e2d8c8", "#b89f80", "#2e2a25"], ["#e6ede8", "#d3ddd6", "#9aa89c", "#263330"], ["#2e3440", "#3b4252", "#20242c", "#d8c08a"]],
    pintar: c => { const { p, r } = c; const arte = ["#d9643a", "#2f6f73", "#e8b64c", "#3b3f6b", "#c8a2c8", "#7aa95c"];
      const cuadro = (x: number, y: number, w: number, h: number, k: number) => { const a = arte[Math.floor(r() * arte.length)], b = arte[Math.floor(r() * arte.length)];
        return <g key={k}><path d={`M${x + w / 2} 0 L${x - 10} ${y + h + 30} H${x + w + 10}Z`} fill="#fff8e1" opacity=".13"/>
          <rect x={x - 6} y={y - 6} width={w + 12} height={h + 12} fill={p[3]}/><rect x={x} y={y} width={w} height={h} fill="#f8f4ec"/>
          {k % 2 ? <><circle cx={x + w * .55} cy={y + h * .42} r={Math.min(w, h) * .28} fill={a}/><rect x={x} y={y + h * .7} width={w} height={h * .3} fill={b}/></>
            : <>{[0, 1, 2].map(i => <rect key={i} x={x + w * (.12 + i * .28)} y={y + h * .15} width={w * .2} height={h * .7} fill={i === 1 ? a : b} opacity={i === 2 ? .6 : 1}/>)}</>}</g>; };
      return <>{fondo(c)}<rect y="238" width="480" height="62" fill={p[2]}/>
        {cuadro(40, 70, 110, 140, 0)}{cuadro(195, 50, 120, 90, 1)}{cuadro(205, 160, 100, 56, 2)}{cuadro(350, 76, 92, 124, 3)}
        <rect x="170" y="252" width="160" height="14" rx="4" fill={p[3]}/><rect x="182" y="266" width="8" height="20" fill={p[3]}/><rect x="310" y="266" width="8" height="20" fill={p[3]}/></>; },
  },
  infantil: {
    paletas: [["#bfe6ff", "#eaf7ff", "#8fd18b", "#5fb36a"], ["#ffd6e0", "#fff1d6", "#b9d98a", "#86b85f"], ["#d7f0e1", "#f6fbe9", "#9ccf9a", "#6aa87a"]],
    pintar: c => { const { p, r } = c; const globos = ["#ff6b6b", "#ffd93d", "#4fb0ff", "#b07cff", "#ff9f43"];
      const nube = (x: number, y: number, k: number) => <g key={k} fill="#fff" opacity=".95"><circle cx={x} cy={y} r="18"/><circle cx={x + 20} cy={y - 8} r="22"/><circle cx={x + 42} cy={y} r="17"/><rect x={x} y={y} width="42" height="17"/></g>;
      return <>{fondo(c)}<circle cx="400" cy="60" r="30" fill="#ffd93d"/>{nube(40, 70, 0)}{nube(250, 46, 1)}
        <ellipse cx="120" cy="320" rx="260" ry="110" fill={p[2]}/><ellipse cx="420" cy="330" rx="240" ry="110" fill={p[3]}/>
        {Array.from({ length: 5 }, (_, i) => { const x = 150 + i * 42 + r() * 14, y = 110 + r() * 50, col = globos[i];
          return <g key={i}><path d={`M${n(x)} ${n(y + 30)} Q${n(x - 10)} ${n(y + 80)} ${n(258)} 232`} stroke="#5b5b5b" strokeOpacity=".6" fill="none"/>
            <ellipse cx={n(x)} cy={n(y)} rx="22" ry="28" fill={col}/><ellipse cx={n(x - 7)} cy={n(y - 10)} rx="5" ry="8" fill="#fff" opacity=".4"/></g>; })}
        <path d="M70 140 L95 110 L120 140 L95 175Z" fill="#ff6b6b"/><path d="M95 175 Q80 200 100 220 T90 262" stroke="#ff6b6b" fill="none" strokeWidth="2"/></>; },
  },
  deporte: {
    paletas: [["#cde7f0", "#f2f6ea", "#9db5a6", "#6aa06a", "#c4593b"], ["#f7d7b5", "#f3efe2", "#b7a993", "#7aa361", "#b84f35"], ["#2d3c5a", "#e08a5b", "#55557a", "#3f6b4f", "#a8462f"]],
    pintar: c => { const { p, r } = c; const meta = 200 + r() * 80; return <>{fondo(c)}<circle cx={n(80 + r() * 320)} cy="66" r="26" fill="#fff6d8" opacity=".9"/>
      <path d={cresta(r, 150, 55)} fill={p[2]}/><path d={cresta(r, 205, 40, 100)} fill={p[3]} opacity=".85"/>
      <path d="M0 230 Q140 200 260 228 T480 222 V300 H0Z" fill={p[3]}/>
      <path d={`M${n(meta - 6)} 206 C${n(meta - 40)} 236 180 250 120 300 H230 C260 262 ${n(meta + 10)} 236 ${n(meta + 6)} 206Z`} fill={p[4]}/>
      <path d={`M${n(meta)} 208 C${n(meta - 16)} 240 210 258 175 300`} stroke="#fff" strokeWidth="2.5" strokeDasharray="10 9" fill="none" opacity=".85"/>
      {Array.from({ length: 7 }, (_, i) => { const x = r() < .5 ? 10 + r() * 140 : 300 + r() * 170, y = 236 + r() * 50, h = 20 + r() * 22;
        return <path key={i} d={`M${n(x)} ${n(y - h)} L${n(x - h / 3)} ${n(y)} H${n(x + h / 3)}Z`} fill="#24402f" opacity=".9"/>; })}</>; },
  },
  pueblo: {
    paletas: [["#24304f", "#c27a64", "#4b4766", "#1f2235", "#ffd27d", "#191b2b"], ["#d8e9ef", "#f6efe1", "#a8b8a2", "#8c7a64", "#f3e2c2", "#6d8a5f"],
      ["#0f1a30", "#2c3e66", "#26355a", "#101828", "#ffcf6b", "#0c1322"]],
    pintar: c => { const { p, r } = c; const noche = p[0] !== "#d8e9ef", estrella = p[0] === "#0f1a30"; const casas: ReactNode[] = []; let x = -10;
      while (x < 490) { const w = 34 + r() * 40, h = 40 + r() * 46, base = 250, k = casas.length;
        if (k === 4) { casas.push(<g key="t"><rect x={n(x)} y="108" width="34" height="142" fill={p[3]}/><path d={`M${n(x - 4)} 110 L${n(x + 17)} 74 L${n(x + 38)} 110Z`} fill={p[3]}/>
          <path d={`M${n(x + 10)} 140 v-10 a7 7 0 0 1 14 0 v10z`} fill={noche ? p[4] : "#f6efe1"} opacity=".85"/></g>); x += 34; continue; }
        casas.push(<g key={k}><rect x={n(x)} y={n(base - h)} width={n(w)} height={n(h)} fill={p[3]}/><path d={`M${n(x - 4)} ${n(base - h)} L${n(x + w / 2)} ${n(base - h - 18)} L${n(x + w + 4)} ${n(base - h)}Z`} fill={p[3]}/>
          {r() > .35 && <rect x={n(x + w * .3)} y={n(base - h + 12)} width="8" height="10" fill={p[4]} opacity={noche ? 1 : .7}/>}
          {r() > .5 && <rect x={n(x + w * .62)} y={n(base - h + 26)} width="8" height="10" fill={p[4]} opacity={noche ? 1 : .7}/>}</g>);
        x += w + r() * 6; }
      return <>{fondo(c)}
        {noche && Array.from({ length: 26 }, (_, i) => <circle key={`e${i}`} cx={n(r() * 480)} cy={n(r() * 150)} r={n(.6 + r() * 1.4)} fill="#fff" opacity={n(.4 + r() * .6)}/>)}
        {estrella ? <g transform="translate(372 56)"><circle r="26" fill="#ffe8a6" opacity=".18"/><path d="M0 -20 L5 -5 L20 0 L5 5 L0 20 L-5 5 L-20 0 L-5 -5Z" fill="#ffe8a6"/></g>
          : noche ? <g><circle cx="380" cy="66" r="22" fill="#ffe8c2"/><circle cx="390" cy="60" r="20" fill={p[0]} opacity=".9"/></g>
          : <circle cx="380" cy="70" r="28" fill="#fff6d8"/>}
        <path d={cresta(r, 200, 50, 90)} fill={p[2]}/>{casas}<rect y="250" width="480" height="50" fill={p[5]}/></>; },
  },
  letras: {
    paletas: [["#f1e6d6", "#e6d3ba", "#2e2a25", "#fff2c9"], ["#e3ebe4", "#cfdcd2", "#263330", "#fff5d6"], ["#28303a", "#3a4552", "#11151a", "#ffd98a"]],
    pintar: c => { const { p, r } = c; const lomos = ["#2f6f73", "#c8553d", "#e0a33a", "#3b3f6b", "#7a9e7e", "#a63d40"]; let y = 262; const pila: ReactNode[] = [];
      for (let i = 0; i < 6; i++) { const h = 14 + r() * 10, w = 150 + r() * 50, x = 70 + (r() - .5) * 24; y -= h;
        pila.push(<g key={i}><rect x={n(x)} y={n(y)} width={n(w)} height={n(h)} rx="2" fill={lomos[i % lomos.length]}/><rect x={n(x + 10)} y={n(y + h / 2 - 1)} width={n(w * .4)} height="2" fill="#fff" opacity=".45"/></g>); }
      return <>{fondo(c)}<path d="M380 50 L300 262 H470Z" fill={p[3]} opacity=".22"/>
        <rect y="262" width="480" height="38" fill={p[2]} opacity=".85"/>{pila}
        {Array.from({ length: 5 }, (_, i) => <rect key={`v${i}`} x={260 + i * 20} y={n(150 + r() * 30)} width="17" height="112" rx="2" fill={lomos[(i + 2) % lomos.length]}/>)}
        <path d="M430 262 V120 Q430 70 380 64" stroke={p[2]} strokeWidth="5" fill="none"/><path d="M350 40 H410 L395 66 H365Z" fill={p[2]}/>
        <rect x="16" y="214" width="36" height="48" rx="6" fill="#c8553d"/>
        {[-30, 0, 28].map((a, i) => <ellipse key={a} cx="34" cy={196 - i * 4} rx="9" ry="24" fill="#5f8f5a" transform={`rotate(${a} 34 214)`}/>)}</>; },
  },
};

// Semilla de cada una de las variaciones pregeneradas.
export function semillaVariacion(variacion: number): number {
  return 1000 + variacion * 7919;
}

// SVG completo de una escena (paleta y variación concretas). Lo usa el generador de /public/escenas.
export function EscenaSvg({ tipo, paleta, variacion }: { tipo: TipoEscena; paleta: number; variacion: number }) {
  const escena = ESCENAS[tipo];
  const id = "e";
  return <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 480 300" width="480" height="300" preserveAspectRatio="xMidYMid slice">
    {escena.pintar({ id, p: escena.paletas[paleta % escena.paletas.length], r: aleatorio(semillaVariacion(variacion)) })}
    <defs><radialGradient id={`${id}v`} cx=".5" cy=".45" r=".75"><stop offset=".55" stopColor="#000" stopOpacity="0"/><stop offset="1" stopColor="#000" stopOpacity=".28"/></radialGradient></defs>
    <rect width="480" height="300" fill={`url(#${id}v)`}/>
  </svg>;
}

// Ruta del fichero estático de la escena que corresponde a una semilla (id del plan, categoría o pueblo).
export function rutaEscena(tipo: TipoEscena, semilla: number, variante?: number): string {
  const s = semilla >>> 0;
  return `/escenas/${tipo}-${(variante ?? (s >>> 3)) % PALETAS_ESCENA}-${s % VARIACIONES_ESCENA}.svg`;
}

// Escena ilustrada como imagen decorativa (texto alternativo vacío): diferida salvo que se pida prioridad.
export function EscenaEvento({ tipo, semilla, variante, className, prioridad = false }:
  { tipo: TipoEscena; semilla: number; variante?: number; className?: string; prioridad?: boolean }) {
  // eslint-disable-next-line @next/next/no-img-element -- SVG estático propio; no necesita optimización de imagen.
  return <img className={["escena", className].filter(Boolean).join(" ")} src={rutaEscena(tipo, semilla, variante)} alt="" width={480} height={300}
    loading={prioridad ? "eager" : "lazy"} decoding="async" fetchPriority={prioridad ? "high" : undefined}/>;
}
