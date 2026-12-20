"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { DISCIPLINAS, DISTANCIAS, PERIODOS, RADIOS_KM, TEMATICAS, normalizarTexto, urlBusqueda, type Busqueda, type OpcionLugar } from "@/lib/carreras";
import { CLAVE_PREFERENCIAS } from "@/lib/carreras-locales";
import { Icono } from "../Icono";

type Preferencias = Pick<Busqueda, "lugar" | "radio" | "disciplina" | "distancia">;

// Buscador de carreras: formulario GET que funciona sin JavaScript (lugar, radio, fecha, disciplina y distancia; el resto
// en «Más filtros»). Con JavaScript añade el filtro de lugares sin tildes, la ubicación del dispositivo (solo si se pide,
// redondeada a ~1 km y nunca guardada) y la última búsqueda recordada en este navegador, que se puede olvidar.
export function BuscadorCarreras({ opciones, valores, compacto = false }: { opciones: OpcionLugar[]; valores: Busqueda; compacto?: boolean }) {
  const [filtro, setFiltro] = useState("");
  const [lugar, setLugar] = useState(valores.lugar ?? "");
  const [punto, setPunto] = useState(valores.lat !== undefined && valores.lon !== undefined ? { lat: valores.lat, lon: valores.lon } : undefined);
  const [radio, setRadio] = useState(valores.radio ? String(valores.radio) : "");
  const [estadoUbicacion, setEstadoUbicacion] = useState("");
  const [recordada, setRecordada] = useState<Preferencias>();
  const vacio = !valores.lugar && !valores.disciplina && !valores.distancia && !valores.cuando && valores.lat === undefined;

  useEffect(() => {
    if (!vacio) return;
    try {
      const p = JSON.parse(localStorage.getItem(CLAVE_PREFERENCIAS) ?? "null") as Preferencias | null;
      // eslint-disable-next-line react-hooks/set-state-in-effect -- lectura única del almacenamiento local tras hidratar.
      if (p && (p.lugar || p.disciplina || p.distancia)) setRecordada(p);
    } catch { /* sin almacenamiento */ }
  }, [vacio]);

  const visibles = useMemo(() => {
    const t = normalizarTexto(filtro);
    const lista = t ? opciones.filter(o => o.busqueda.includes(t)) : opciones;
    return lista.slice(0, t ? 50 : lista.length);
  }, [filtro, opciones]);
  const elegido = opciones.find(o => o.valor === lugar);
  const conPunto = Boolean(punto) || (lugar.startsWith("m:") && elegido?.tieneCoordenadas);

  // Guarda solo el ámbito y los filtros principales (sin coordenadas) para la próxima visita.
  const recordar = (e: React.FormEvent<HTMLFormElement>) => {
    const datos = new FormData(e.currentTarget);
    const p: Preferencias = { lugar: String(datos.get("lugar") ?? "") || undefined, radio: Number(datos.get("radio")) || undefined,
      disciplina: String(datos.get("disciplina") ?? "") || undefined, distancia: String(datos.get("distancia") ?? "") || undefined };
    try { localStorage.setItem(CLAVE_PREFERENCIAS, JSON.stringify(p)); } catch { /* sin almacenamiento */ }
  };
  const olvidar = () => { try { localStorage.removeItem(CLAVE_PREFERENCIAS); } catch { /* nada */ } setRecordada(undefined); };
  const usarUbicacion = () => {
    if (!("geolocation" in navigator)) { setEstadoUbicacion("Tu navegador no permite usar la ubicación. Elige un lugar de la lista."); return; }
    setEstadoUbicacion("Buscando tu ubicación…");
    navigator.geolocation.getCurrentPosition(p => {
      setPunto({ lat: Math.round(p.coords.latitude * 100) / 100, lon: Math.round(p.coords.longitude * 100) / 100 });
      setLugar("");
      if (!radio) setRadio("50");
      setEstadoUbicacion("Ubicación aproximada lista (no se guarda).");
    }, () => setEstadoUbicacion("No se ha podido obtener la ubicación. Elige un lugar de la lista."), { maximumAge: 600000, timeout: 10000 });
  };

  return <form className={`cr-buscador${compacto ? " cr-buscador-compacto" : ""}`} action="/carreras/buscar" method="get" onSubmit={recordar} role="search" aria-label="Buscar carreras">
    {recordada && <p className="cr-recordada">Tu última búsqueda: {[opciones.find(o => o.valor === recordada.lugar)?.nombre, recordada.radio && `${recordada.radio} km`,
      DISCIPLINAS.find(d => d.slug === recordada.disciplina)?.nombre, DISTANCIAS.find(d => d.slug === recordada.distancia)?.nombre].filter(Boolean).join(" · ")}
      {" "}<Link href={urlBusqueda({ ...recordada, pagina: 1 })}>Repetir</Link>{" "}<button type="button" className="text-link" onClick={olvidar}>Olvidar</button></p>}
    <div className="cr-campos">
      <div className="cr-campo cr-campo-lugar">
        <label htmlFor="cr-filtro-lugar">Dónde</label>
        <input id="cr-filtro-lugar" name="q" type="search" maxLength={80} placeholder="Pueblo, provincia o comunidad" value={filtro} autoComplete="off"
          onChange={e => { setFiltro(e.target.value); const t = normalizarTexto(e.target.value); const primero = t && opciones.find(o => o.busqueda.includes(t)); setLugar(primero ? primero.valor : ""); if (primero || t) setPunto(undefined); }}
          aria-describedby="cr-ayuda-lugar"/>
        <select name="lugar" aria-label="Lugar" value={lugar} onChange={e => { setLugar(e.target.value); setPunto(undefined); }}>
          <option value="">Toda España</option>
          {elegido && !visibles.includes(elegido) && <option value={elegido.valor}>{elegido.nombre} ({elegido.contexto})</option>}
          {visibles.map(o => <option key={o.valor} value={o.valor}>{o.valor.startsWith("m:") ? "· " : ""}{o.nombre} ({o.contexto}){o.proximas ? ` · ${o.proximas}` : ""}</option>)}
        </select>
        <p id="cr-ayuda-lugar" className="cr-ayuda">Escribe sin preocuparte por las tildes; vale cualquier pueblo de España. <button type="button" className="text-link" onClick={usarUbicacion}><Icono nombre="compass" size={14}/>Usar mi ubicación</button>
          <span role="status">{estadoUbicacion && ` ${estadoUbicacion}`}</span></p>
        {punto && <><input type="hidden" name="lat" value={punto.lat}/><input type="hidden" name="lon" value={punto.lon}/></>}
      </div>
      <div className="cr-campo">
        <label htmlFor="cr-radio">Alrededor</label>
        <select id="cr-radio" name="radio" value={radio} onChange={e => setRadio(e.target.value)} aria-describedby="cr-ayuda-radio">
          <option value="">Solo en el lugar elegido</option>
          {RADIOS_KM.map(r => <option key={r} value={r}>A {r} km o menos</option>)}
        </select>
        <p id="cr-ayuda-radio" className="cr-ayuda">{conPunto ? "Distancia en línea recta, no por carretera." : "Para buscar alrededor, elige un pueblo o usa tu ubicación."}</p>
      </div>
      <div className="cr-campo">
        <label htmlFor="cr-cuando">Cuándo</label>
        <select id="cr-cuando" name="cuando" defaultValue={valores.cuando ?? ""}>
          <option value="">Todas las fechas</option>
          {PERIODOS.map(p => <option key={p.slug} value={p.slug}>{p.nombre}</option>)}
        </select>
      </div>
      <div className="cr-campo">
        <label htmlFor="cr-disciplina">Tipo</label>
        <select id="cr-disciplina" name="disciplina" defaultValue={valores.disciplina ?? ""}>
          <option value="">Todas</option>
          {DISCIPLINAS.map(d => <option key={d.slug} value={d.slug}>{d.nombre}</option>)}
        </select>
      </div>
      <div className="cr-campo">
        <label htmlFor="cr-distancia">Distancia</label>
        <select id="cr-distancia" name="distancia" defaultValue={valores.distancia ?? ""}>
          <option value="">Cualquiera</option>
          {DISTANCIAS.map(d => <option key={d.slug} value={d.slug}>{d.nombre}</option>)}
        </select>
      </div>
    </div>
    <details className="cr-mas" open={Boolean(valores.tematica || valores.abierta || valores.desde || valores.hasta || valores.orden)}>
      <summary>Más filtros</summary>
      <div className="cr-campos">
        <div className="cr-campo"><label htmlFor="cr-tematica">Temática</label>
          <select id="cr-tematica" name="tematica" defaultValue={valores.tematica ?? ""}><option value="">Cualquiera</option>
            {TEMATICAS.map(t => <option key={t.slug} value={t.slug}>{t.nombre}</option>)}</select></div>
        <div className="cr-campo"><label htmlFor="cr-desde">Desde</label><input id="cr-desde" type="date" name="desde" defaultValue={valores.desde}/></div>
        <div className="cr-campo"><label htmlFor="cr-hasta">Hasta</label><input id="cr-hasta" type="date" name="hasta" defaultValue={valores.hasta}/></div>
        <div className="cr-campo"><label htmlFor="cr-orden">Ordenar</label>
          <select id="cr-orden" name="orden" defaultValue={valores.orden ?? ""}><option value="">Por fecha</option><option value="distancia">Por cercanía (con radio)</option></select></div>
        <label className="cr-check"><input type="checkbox" name="abierta" value="1" defaultChecked={valores.abierta}/> Solo con inscripción abierta confirmada</label>
      </div>
    </details>
    <div className="cr-enviar"><button className="button" type="submit"><Icono nombre="search" size={17}/>Buscar carreras</button>
      {!vacio && <Link className="text-link" href="/carreras">Quitar filtros</Link>}</div>
  </form>;
}
