// Herramientas para capturar EnduLink en el emulador de Android.
// Todo va por adb: tocar por texto (árbol de uiautomator), escribir, GPS simulado y fotos con resaltado.
//
//   import { app } from '../captura/android.mjs';
//   const a = app(import.meta.url);          // shots/ junto al pasos.mjs que lo llama
//   await a.abrir();                          // arranca EnduLink limpio
//   await a.tocar('Tracks');                  // por texto o content-desc (string o RegExp)
//   await a.foto('03-tracks', { resaltar: ['Tracks'] });
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';
import path from 'node:path';

const SDK = process.env.ANDROID_SDK_ROOT || path.join(process.env.LOCALAPPDATA, 'Android', 'Sdk');
const ADB = path.join(SDK, 'platform-tools', 'adb.exe');
export const PAQUETE = process.env.ENDULINK_PAQUETE || 'com.laitadev.endulink';
const EDGE = path.join(process.env['ProgramFiles(x86)'], 'Microsoft', 'Edge', 'Application', 'msedge.exe');
const ROJO = '#E3263A';

export const espera = ms => new Promise(r => setTimeout(r, ms));

export function adb(args, { binario = false, silencio = false } = {}) {
  try {
    const out = execFileSync(ADB, args, { maxBuffer: 64 * 1024 * 1024, encoding: binario ? 'buffer' : 'utf8', stdio: ['ignore', 'pipe', 'pipe'] });
    return out;
  } catch (e) {
    if (silencio) return binario ? Buffer.alloc(0) : '';
    throw new Error(`adb ${args.join(' ')}: ${e.stderr?.toString() || e.message}`);
  }
}
export const shell = (cmd, o) => adb(['shell', cmd], o);

// ---------- Árbol de la interfaz ----------
const ent = s => s.replace(/&#(\d+);/g, (_, n) => String.fromCodePoint(+n)).replace(/&quot;/g, '"').replace(/&apos;/g, "'").replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');

export function arbol() {
  // uiautomator falla a veces («could not get idle state») mientras el mapa se anima: se reintenta
  let xml = '';
  for (let i = 0; i < 5 && !xml.includes('<node'); i++) {
    shell('rm -f /data/local/tmp/ui.xml', { silencio: true });
    shell('uiautomator dump /data/local/tmp/ui.xml', { silencio: true });
    xml = shell('cat /data/local/tmp/ui.xml', { silencio: true });
  }
  const nodos = [];
  for (const m of xml.matchAll(/<node ([^>]*?)\/?>/g)) {
    const at = {};
    for (const a of m[1].matchAll(/([\w-]+)="([^"]*)"/g)) at[a[1]] = ent(a[2]);
    const b = at.bounds?.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
    if (!b) continue;
    const [x1, y1, x2, y2] = b.slice(1).map(Number);
    nodos.push({ texto: at.text || '', desc: at['content-desc'] || '', id: at['resource-id'] || '', clase: at.class || '',
      clicable: at.clickable === 'true', marcado: at.checked === 'true', x1, y1, x2, y2, cx: (x1 + x2) >> 1, cy: (y1 + y2) >> 1 });
  }
  return nodos;
}

const casa = (n, q) => {
  const t = [n.texto, n.desc];
  return q instanceof RegExp ? t.some(s => q.test(s)) : t.some(s => s === q) ;
};

// Busca un nodo por texto exacto, RegExp o {x1,y1,x2,y2}. n = índice si hay varios (0 = primero, -1 = último).
export function buscar(q, { n = 0, nodos = arbol(), contiene = false } = {}) {
  if (typeof q === 'object' && !(q instanceof RegExp) && 'x1' in q) return { cx: (q.x1 + q.x2) >> 1, cy: (q.y1 + q.y2) >> 1, ...q };
  let lista = nodos.filter(x => casa(x, q) && x.x2 > x.x1 && x.y2 > x.y1);
  if (!lista.length && contiene && typeof q === 'string') lista = nodos.filter(x => (x.texto + ' ' + x.desc).includes(q));
  if (!lista.length) return null;
  return lista.at(n);
}

export async function esperar(q, { ms = 15000, ...o } = {}) {
  const fin = Date.now() + ms;
  for (;;) {
    const r = buscar(q, o);
    if (r) return r;
    if (Date.now() > fin) throw new Error(`No aparece en pantalla: ${q}`);
    await espera(700);
  }
}

// ---------- Acciones ----------
export async function tocar(q, { pausa = 1200, ...o } = {}) {
  let x, y;
  if (Array.isArray(q)) [x, y] = q;
  else { const n = await esperar(q, o); x = n.cx; y = n.cy; }
  shell(`input tap ${x} ${y}`);
  await espera(pausa);
}
export async function pulsacionLarga(q, { ms = 900, pausa = 1200, ...o } = {}) {
  let x, y;
  if (Array.isArray(q)) [x, y] = q; else { const n = await esperar(q, o); x = n.cx; y = n.cy; }
  shell(`input swipe ${x} ${y} ${x} ${y} ${ms}`);
  await espera(pausa);
}
export async function deslizar(x1, y1, x2, y2, { ms = 400, pausa = 900 } = {}) {
  shell(`input swipe ${x1} ${y1} ${x2} ${y2} ${ms}`); await espera(pausa);
}
// Texto con espacios y acentos: input text no admite acentos, así que se usa el portapapeles de ADB Keyboard si existe;
// si no, se teclea sin acentos.
export async function escribir(texto, { pausa = 800 } = {}) {
  const limpio = texto.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/ /g, '%s').replace(/([&|<>;()$`\\"'*?])/g, '\\$1');
  shell(`input text ${limpio}`); await espera(pausa);
}
export async function tecla(k, { pausa = 900 } = {}) { shell(`input keyevent ${k}`); await espera(pausa); }
// Vacía el campo de texto con el foco (fin de línea + borrar n veces)
export async function vaciarCampo(n = 60) { shell('input keyevent KEYCODE_MOVE_END'); shell('input keyevent ' + 'KEYCODE_DEL '.repeat(n)); await espera(500); }
export const atras = o => tecla('KEYCODE_BACK', o);
export const ocultarTeclado = async () => { if (/mInputShown=true/.test(shell('dumpsys input_method', { silencio: true }))) await atras(); };

// ---------- GPS simulado ----------
// velocidad en km/h (el emulador la recibe en nudos)
// Se simulan los dos proveedores: GPS (emu geo fix) y red (proveedor de prueba). Sin navegar ni grabar,
// EnduLink va en bajo consumo y solo escucha el de red; el emulador no lo simula por sí solo.
export function gps(lat, lon, { alt = 800, velocidad = 0 } = {}) {
  const nudos = (velocidad / 1.852).toFixed(1);
  adb(['emu', 'geo', 'fix', String(lon), String(lat), String(alt), '8', nudos], { silencio: true });
  shell(`cmd location providers set-test-provider-location network --location ${lat},${lon} --accuracy 8`, { silencio: true });
}
// Cambio brusco de posición: la app descarta saltos de más de 160 m (filtro anti-teletransporte) hasta recibir
// 3 lecturas seguidas a menos de 90 m entre sí. Android no entrega lecturas que no se mueven (minUpdateDistance
// 3 m en GPS, 25 m en red), así que se mandan 6 que se acercan al destino de 30 en 30 m y acaban en él.
export async function saltar(lat, lon, opciones = {}) {
  // Acepta saltar(...punto) con [lat, lon, ele] (la altitud llega como número) o saltar(lat, lon, { alt })
  const alt = typeof opciones === 'number' ? opciones : (opciones.alt ?? 800);
  for (let i = 5; i >= 0; i--) { gps(lat + i * 0.00027, lon, { alt }); await espera(1700); }
}
// Proveedor de red de prueba (adb sin root: adb unroot). Una vez por arranque del emulador; repetirlo no hace daño.
export function prepararUbicacion() {
  shell('appops set com.android.shell android:mock_location allow', { silencio: true });
  shell('cmd location providers add-test-provider network', { silencio: true });
  shell('cmd location providers set-test-provider-enabled network true', { silencio: true });
}
// Recorre una lista de [lat, lon] dando un punto cada `cada` ms
// velocidad: km/h fija o 'auto' (la que sale de la distancia entre puntos y `cada`, para que la media cuadre)
export async function recorrer(puntos, { velocidad = 30, cada = 1000, alt = 800 } = {}) {
  for (let i = 0; i < puntos.length; i++) {
    const [lat, lon, a] = puntos[i];
    let v = velocidad;
    if (velocidad === 'auto') v = i ? distancia(puntos[i - 1], puntos[i]) / (cada / 1000) * 3.6 : 0;
    gps(lat, lon, { alt: a ?? alt, velocidad: v });
    await espera(cada);
  }
}
export function distancia([la1, lo1], [la2, lo2]) {
  const R = 6371000, r = Math.PI / 180;
  const dla = (la2 - la1) * r, dlo = (lo2 - lo1) * r;
  const h = Math.sin(dla / 2) ** 2 + Math.cos(la1 * r) * Math.cos(la2 * r) * Math.sin(dlo / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(h));
}

// ---------- App ----------
export async function abrir({ limpia = false, pausa = 5000 } = {}) {
  if (limpia) shell(`pm clear ${PAQUETE}`, { silencio: true });
  prepararUbicacion();
  for (const p of ['ACCESS_FINE_LOCATION', 'ACCESS_COARSE_LOCATION', 'CAMERA', 'POST_NOTIFICATIONS'])
    shell(`pm grant ${PAQUETE} android.permission.${p}`, { silencio: true });
  shell(`am force-stop ${PAQUETE}`);
  shell(`monkey -p ${PAQUETE} -c android.intent.category.LAUNCHER 1`, { silencio: true });
  // Tras borrar los datos la pantalla de carga dura bastante: se espera al mapa, a un permiso o a Novedades
  const fin = Date.now() + 40000;
  for (;;) {
    const n = arbol();
    if (['Buscar pueblo, dirección...', 'Permitir', 'Novedades'].some(t => buscar(t, { nodos: n }))) break;
    if (Date.now() > fin) throw new Error('La app no ha arrancado');
    await espera(1000);
  }
  await espera(pausa);
}

// Hora del emulador (la app calcula luz, ocaso y modo noche con ella). iso: '2026-11-29T11:00:00+01:00'
export function hora(iso) {
  shell('settings put global auto_time 0', { silencio: true });
  shell(`cmd alarm set-time ${new Date(iso).getTime()}`, { silencio: true });
}

// Barra de estado limpia (modo demo de Android): hora fija 10:00, batería llena, cobertura y Wi-Fi completos
export function barraLimpia(on = true) {
  const b = c => shell(`am broadcast -a com.android.systemui.demo -e command ${c}`, { silencio: true });
  shell('settings put global sysui_demo_allowed 1', { silencio: true });
  if (!on) { b('exit'); return; }
  b('enter');
  b('clock -e hhmm 1000');
  b('battery -e level 100 -e plugged false');
  b('network -e wifi show -e level 4 -e fully true');
  b('network -e mobile show -e datatype 4g -e level 4 -e fully true');
  b('notifications -e visible false');
}

// ---------- Fotos ----------
// Recuadros rojos sobre la captura. resaltar: lista de textos/RegExp/nodos/{x1,y1,x2,y2}.
let navegador;
async function edge() {
  if (!navegador) {
    const { chromium } = await import('playwright-core');
    navegador = await chromium.launch({ executablePath: EDGE, headless: true });
  }
  return navegador;
}
export async function cerrar() { if (navegador) await navegador.close(); navegador = null; }

async function pintar(png, cajas, recorte) {
  const ancho = png.readUInt32BE(16), alto = png.readUInt32BE(20);
  const r = recorte ?? { x1: 0, y1: 0, x2: ancho, y2: alto };
  const W = r.x2 - r.x1, H = r.y2 - r.y1;
  const marco = cajas.map(c => {
    const pad = c.pad ?? 10;
    return `<div style="position:absolute;left:${c.x1 - r.x1 - pad}px;top:${c.y1 - r.y1 - pad}px;width:${c.x2 - c.x1 + 2 * pad}px;height:${c.y2 - c.y1 + 2 * pad}px;border:7px solid ${ROJO};border-radius:${c.redondo ? '50%' : '16px'};box-sizing:border-box"></div>`;
  }).join('');
  const html = `<html><body style="margin:0;width:${W}px;height:${H}px;overflow:hidden;position:relative">
<img src="data:image/png;base64,${png.toString('base64')}" style="position:absolute;left:${-r.x1}px;top:${-r.y1}px;width:${ancho}px;height:${alto}px">${marco}</body></html>`;
  const b = await edge();
  const p = await b.newPage({ viewport: { width: W, height: H } });
  await p.setContent(html);
  const out = await p.screenshot({ type: 'png' });
  await p.close();
  return out;
}

export function app(urlPasos) {
  const dir = path.join(path.dirname(fileURLToPath(urlPasos)), 'shots');
  mkdirSync(dir, { recursive: true });
  return {
    dir,
    // Captura de pantalla. resaltar: elementos a recuadrar; recorte: {x1,y1,x2,y2} para enseñar solo una parte;
    // redondo: recuadros circulares (botones redondos); pausa antes de capturar (mapas cargando).
    async foto(nombre, { resaltar = [], recorte, redondo = false, pausa = 1500, n = 0 } = {}) {
      await espera(pausa);
      const nodos = resaltar.length ? arbol() : [];
      const cajas = resaltar.map(q => {
        let nodo = buscar(q, { nodos, n, contiene: true });
        if (!nodo) throw new Error(`No encuentro para resaltar: ${q}`);
        // Un texto dentro de un botón: se recuadra el botón entero (el clicable más pequeño que lo contiene)
        if (!('x1' in Object(q)) && !nodo.clicable) {
          const caja = nodos.filter(c => c.clicable && c.x1 <= nodo.x1 && c.y1 <= nodo.y1 && c.x2 >= nodo.x2 && c.y2 >= nodo.y2
            && (c.x2 - c.x1) * (c.y2 - c.y1) < 1080 * 2400 / 5).sort((p, s) => (p.x2 - p.x1) * (p.y2 - p.y1) - (s.x2 - s.x1) * (s.y2 - s.y1))[0];
          if (caja) nodo = caja;
        }
        return { ...nodo, redondo: q.redondo ?? redondo, pad: q.pad ?? (nodo.clicable ? 6 : 10) };
      });
      let png = adb(['exec-out', 'screencap', '-p'], { binario: true });
      if (cajas.length || recorte) png = await pintar(png, cajas, recorte);
      const ruta = path.join(dir, nombre + '.png');
      writeFileSync(ruta, png);
      console.log('foto', path.relative(process.cwd(), ruta));
      return ruta;
    },
  };
}

// Ejecuta solo los pasos pedidos en la línea de comandos (o todos): node pasos.mjs [nombre ...]
export async function ejecutar(pasos) {
  const pedidos = process.argv.slice(2);
  try {
    for (const [nombre, fn] of Object.entries(pasos)) {
      if (pedidos.length && !pedidos.some(p => nombre.startsWith(p))) continue;
      console.log('==', nombre);
      await fn();
    }
  } finally { await cerrar(); }
}

// Volcar lo que hay en pantalla (para escribir los guiones): node android.mjs
if (process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1])) {
  for (const n of arbol()) if (n.texto || n.desc || n.clicable)
    console.log(`[${n.cx},${n.cy}] ${n.clicable ? '*' : ' '} ${n.texto || ''}${n.desc ? ` {${n.desc}}` : ''}  (${n.x1},${n.y1})-(${n.x2},${n.y2})`);
}
