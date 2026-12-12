// Configura SOLO los flujos de ProxiMolar en n8n mediante su API pública (sin reiniciar n8n, sin variables de entorno
// y sin tocar otros flujos como los de IAZUM). Se ejecuta con el node de la imagen local de n8n en un contenedor
// temporal con la red del host, contra la URL de la API pública del host:
//   docker run --rm -i --pull=never --network host --entrypoint node <imagen n8n> -e "$(cat …)" http://127.0.0.1:5678/api/v1 < entrada.json
// La entrada (stdin, nunca argumentos) es JSON: { apiKey, modo, nombres?, flujos?, credenciales?, activar? }.
//   comprobar  → valida la clave y que cada nombre de ProxiMolar existe como mucho una vez; devuelve los flujos actuales.
//   configurar → crea credenciales nativas httpHeaderAuth, crea o actualiza por nombre cada flujo y activa los indicados.
//   restaurar  → vuelve a poner el contenido y el estado activo guardados por «comprobar»; desactiva los creados después.
//   actualizar → sustituye el contenido de flujos de ProxiMolar YA existentes conservando sus credenciales actuales (las
//                del nodo del mismo nombre) y su estado activo; no crea credenciales ni flujos.
// Imprime una sola línea JSON con el resultado; nunca imprime la clave ni los tokens.
const AJUSTES = ['saveExecutionProgress', 'saveManualExecutions', 'saveDataErrorExecution', 'saveDataSuccessExecution',
  'executionTimeout', 'timezone', 'executionOrder'];
const PREFIJO = 'ProxiMolar · '; // solo se leen o escriben flujos con este prefijo: nunca los de IAZUM ni otros
const propio = nombre => {
  if (typeof nombre !== 'string' || !nombre.startsWith(PREFIJO)) throw new Error(`flujo ajeno a ProxiMolar rechazado: «${nombre}»`);
};

// Lee toda la entrada estándar como JSON.
async function leerEntrada() {
  let texto = '';
  for await (const trozo of process.stdin) texto += trozo;
  return JSON.parse(texto);
}

(async () => {
  const d = await leerEntrada();
  // Base de la API pública: primer argumento (la misma URL que responde con curl en el host), sin barra final.
  const base = (process.argv[1] || 'http://127.0.0.1:5678/api/v1').replace(/\/+$/, '');

  // Llamada a la API pública de n8n; cualquier respuesta no 2xx es un error con su código (sin datos sensibles).
  const api = async (metodo, camino, cuerpo) => {
    const r = await fetch(base + camino, {
      method: metodo,
      headers: { 'X-N8N-API-KEY': d.apiKey, 'Content-Type': 'application/json', accept: 'application/json' },
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
    });
    const texto = await r.text();
    if (!r.ok) throw new Error(`${metodo} ${camino.split('?')[0]} -> HTTP ${r.status}: ${texto.slice(0, 160)}`);
    return texto ? JSON.parse(texto) : {};
  };

  // Todos los flujos (solo id, nombre y estado) recorriendo la paginación.
  const listar = async () => {
    let todos = [], cursor;
    do {
      const r = await api('GET', '/workflows?limit=100' + (cursor ? '&cursor=' + encodeURIComponent(cursor) : ''));
      todos = todos.concat((r.data || []).map(w => ({ id: w.id, name: w.name, active: w.active })));
      cursor = r.nextCursor;
    } while (cursor);
    return todos;
  };
  const unico = (todos, nombre) => {
    const hallados = todos.filter(w => w.name === nombre);
    if (hallados.length > 1) throw new Error(`hay ${hallados.length} flujos llamados «${nombre}»: deja solo uno`);
    return hallados[0] || null;
  };
  // Cuerpo aceptado por la API: nombre, nodos, conexiones y solo los ajustes admitidos.
  const cuerpo = w => ({
    name: w.name, nodes: w.nodes, connections: w.connections || {},
    settings: Object.fromEntries(Object.entries(w.settings || {}).filter(([k]) => AJUSTES.includes(k))),
  });
  const fijarActivo = async (id, activo) => api('POST', `/workflows/${id}/${activo ? 'activate' : 'deactivate'}`);

  const todos = await listar();

  if (d.modo === 'comprobar') {
    const actuales = [];
    for (const nombre of d.nombres) {
      propio(nombre);
      const w = unico(todos, nombre);
      actuales.push(w ? await api('GET', '/workflows/' + w.id) : { name: nombre, ausente: true });
    }
    console.log(JSON.stringify({ ok: true, flujos: actuales }));
    return;
  }

  if (d.modo === 'restaurar') {
    const hecho = [];
    for (const antes of d.flujos) {
      propio(antes.name);
      const ahora = unico(todos, antes.name);
      if (!ahora) continue;
      if (!antes.ausente && String(ahora.id) !== String(antes.id)) throw new Error(`«${antes.name}» ya no es el flujo ${antes.id}: no se restaura`);
      if (antes.ausente) { // no existía antes del despliegue: se desactiva, no se borra
        if (ahora.active) await fijarActivo(ahora.id, false);
        hecho.push({ name: antes.name, accion: 'desactivado' });
        continue;
      }
      if (ahora.active) await fijarActivo(ahora.id, false);
      await api('PUT', '/workflows/' + ahora.id, cuerpo(antes));
      if (antes.active) await fijarActivo(ahora.id, true);
      hecho.push({ name: antes.name, accion: 'restaurado', active: !!antes.active });
    }
    console.log(JSON.stringify({ ok: true, flujos: hecho }));
    return;
  }

  if (d.modo === 'actualizar') {
    // Primero se valida todo (nombres, flujos existentes y credenciales de cada nodo HTTP) y después se escribe.
    const planes = [];
    for (const w of d.flujos) {
      propio(w.name);
      const previo = unico(todos, w.name);
      if (!previo) throw new Error(`«${w.name}» no existe en n8n: usa el despliegue completo para crearlo`);
      const actual = await api('GET', '/workflows/' + previo.id);
      const credencialesDe = Object.fromEntries((actual.nodes || []).filter(n => n.credentials).map(n => [n.name, n.credentials]));
      const nodos = w.nodes.map(n => {
        const copia = { ...n };
        delete copia.credentials;
        if (n.credentials && n.credentials.httpHeaderAuth) {
          const c = credencialesDe[n.name];
          if (!c || !c.httpHeaderAuth) throw new Error(`«${w.name}»: el nodo «${n.name}» no tiene credencial en n8n que conservar`);
          copia.credentials = { httpHeaderAuth: c.httpHeaderAuth };
        }
        return copia;
      });
      if (JSON.stringify(nodos).includes('$env')) throw new Error(`«${w.name}» todavía usa $env`);
      planes.push({ w, previo, nodos });
    }
    const resultado = [];
    for (const { w, previo, nodos } of planes) {
      if (previo.active) await fijarActivo(previo.id, false);
      try {
        await api('PUT', '/workflows/' + previo.id, cuerpo({ ...w, nodes: nodos }));
      } finally {
        if (previo.active) await fijarActivo(previo.id, true); // sigue activo tanto si se guardó como si no
      }
      const final = await api('GET', '/workflows/' + previo.id);
      if (previo.active && !final.active) throw new Error(`«${w.name}» no ha quedado activo`);
      resultado.push({ name: w.name, id: final.id, active: final.active });
    }
    console.log(JSON.stringify({ ok: true, flujos: resultado }));
    return;
  }

  if (d.modo !== 'configurar') throw new Error('modo desconocido');
  for (const w of d.flujos) propio(w.name); // antes de crear nada en n8n
  const credenciales = {};
  for (const [clave, c] of Object.entries(d.credenciales)) {
    const r = await api('POST', '/credentials', { name: c.nombre, type: 'httpHeaderAuth', data: { name: 'Authorization', value: 'Bearer ' + c.token } });
    credenciales[clave] = { id: String(r.id), name: r.name };
  }
  const resultado = [];
  for (const w of d.flujos) {
    // Credenciales nativas: INFORMES para los informes y EJECUTAR para la ingesta. Cualquier otra referencia (p. ej. el
    // SMTP de marcador del nodo de email desactivado) se quita: ni se enlazan credenciales ajenas ni inexistentes.
    const nodos = w.nodes.map(n => {
      const c = n.credentials || {};
      const nuevas = {};
      for (const [tipo, ref] of Object.entries(c)) {
        if (tipo === 'httpHeaderAuth') nuevas[tipo] = String(ref.id).includes('INFORMES') ? credenciales.informes : credenciales.ejecutar;
      }
      const copia = { ...n };
      if (Object.keys(nuevas).length) copia.credentials = nuevas; else delete copia.credentials;
      return copia;
    });
    if (JSON.stringify(nodos).includes('$env')) throw new Error(`«${w.name}» todavía usa $env`);
    const previo = unico(todos, w.name);
    // Un flujo activo se desactiva antes de actualizarlo y se vuelve a activar después: así n8n registra la versión
    // nueva (con versionado, un PUT sobre un flujo activo puede seguir ejecutando la anterior).
    const activar = d.activar.includes(w.name) || (previo && previo.active);
    if (previo && previo.active) await fijarActivo(previo.id, false);
    let guardado;
    try {
      guardado = previo ? await api('PUT', '/workflows/' + previo.id, cuerpo({ ...w, nodes: nodos }))
                        : await api('POST', '/workflows', cuerpo({ ...w, nodes: nodos }));
    } catch (e) {
      if (previo && previo.active) await fijarActivo(previo.id, true).catch(() => {}); // sigue como estaba
      throw e;
    }
    if (activar) await fijarActivo(guardado.id, true);
    const final = await api('GET', '/workflows/' + guardado.id);
    if (activar && !final.active) throw new Error(`«${w.name}» no ha quedado activo`);
    if (JSON.stringify(final.nodes).includes('$env')) throw new Error(`«${w.name}» sigue con $env tras guardarlo`);
    resultado.push({ name: w.name, id: final.id, active: final.active, creado: !previo });
  }
  console.log(JSON.stringify({ ok: true, credenciales: Object.fromEntries(Object.entries(credenciales).map(([k, v]) => [k, v.id])), flujos: resultado }));
})().catch(e => { console.log(JSON.stringify({ ok: false, error: String(e.message || e) })); process.exit(1); });
