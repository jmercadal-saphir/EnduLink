// Guion de capturas del manual de usuario de EnduLink (emulador Android, Pixel 7, 1080×2400).
// Uso: node pasos.mjs [paso ...]   (sin argumentos, todos; con argumentos, los pasos cuyo nombre empiece así)
// Antes: emulador arrancado (emulator -avd EnduLink_Pixel), APK instalado y los GPX de captura/datos en /sdcard/Download.
import * as a from '../captura/android.mjs';

const { foto } = a.app(import.meta.url);
const { tocar, espera, arbol, buscar, esperar, atras, gps } = a;

// Salida del track Bardenas Reales vuelta (Arguedas) y un punto unos 800 m al norte, fuera del track
const INICIO = [42.17840, -1.59719];
const FUERA = [42.18900, -1.60600];
// Puntos del track para simular la marcha (se leen del GPX)
import { readFileSync } from 'node:fs';
const PUNTOS = [...readFileSync(new URL('../captura/datos/bardenas.gpx', import.meta.url), 'utf8')
  .matchAll(/lon="([-\d.]+)" lat="([-\d.]+)"><ele>([-\d.]+)/g)].map(m => [+m[2], +m[1], +m[3]]);

// Coordenadas de los botones solo-icono (no tienen texto en el árbol de la interfaz)
const BTN = {
  mira: [647, 207], capas: [767, 207], offline: [883, 207], ajustes: [1004, 207],
};
// Columna derecha: se recoloca según haya track o no; se busca por posición (x ≈ 1004)
const columna = () => arbol().filter(n => n.clicable && n.cx > 960 && n.cy > 600 && n.cy < 2150).sort((p, q) => p.cy - q.cy);
const r = (x1, y1, x2, y2, extra = {}) => ({ x1, y1, x2, y2, ...extra });
// Columna (0.5.0, ya sin botón de centrar): brújula, +, −, [ajustar a la ruta si hay track o ruta], pin rápido, bug
async function ajustar() { const c = columna(); if (c.length >= 6) await tocar([c[3].cx, c[3].cy], { pausa: 2500 }); }
async function pinRapido() { const c = columna(); await tocar([c.at(-2).cx, c.at(-2).cy], { pausa: 1500 }); }
// Desplaza Ajustes hasta que el título quede arriba
async function alTitulo(t) {
  // Si no está a la vista, primero al principio de la pantalla y desde ahí hacia abajo
  if (!buscar(t)) for (let i = 0; i < 15; i++) await a.deslizar(540, 600, 540, 2100, { ms: 200, pausa: 300 });
  let antes = null;
  for (let i = 0; i < 40; i++) {
    const n = buscar(t);
    if (n && n.cy > 280 && n.cy < 900) return n;
    // Al final de la pantalla el título ya no sube más: se da por bueno
    if (n && antes !== null && Math.abs(n.cy - antes) < 20 && n.cy > 280) return n;
    antes = n ? n.cy : null;
    // Deslizamientos lentos: los rápidos cogen inercia y se pasan del título
    if (n && n.cy <= 280) await a.deslizar(540, 1100, 540, 1450, { ms: 900, pausa: 900 });
    else if (n) await a.deslizar(540, Math.min(n.cy, 2100), 540, Math.min(n.cy, 2100) - (n.cy - 500), { ms: 900, pausa: 900 });
    else await a.deslizar(540, 1800, 540, 1100, { ms: 900, pausa: 900 });
  }
  throw new Error('No llego a ' + t);
}
const HORA = d => `2026-11-29T${d}:00+01:00`;

// Los paneles tapan la barra inferior: cuando se ve REC no queda ninguno abierto (Atrás de más deseleccionaría el track)
async function cerrarPaneles() { for (let i = 0; i < 5 && !buscar('REC'); i++) await atras({ pausa: 900 }); }

async function importar(nombre) {
  if (!buscar('Tracks GPX')) await tocar('Tracks');
  await tocar('Importar GPX', { pausa: 2500 });
  if (!buscar(nombre)) { await tocar({ x1: 0, y1: 136, x2: 147, y2: 262 }); await tocar(/^(Descargas|Downloads)$/); }
  await tocar(nombre, { pausa: 4000 });
}

await a.ejecutar({
  async preparar() {
    a.barraLimpia();
    a.hora(HORA('11:00')); // de día: sin modo noche en las capturas
    // Android olvida la red de la moto de prueba, para que vuelva a salir «¿Guardar esta red?»
    for (const l of a.shell('cmd wifi list-networks', { silencio: true }).split('\n'))
      if (/RIEJU307/.test(l)) a.shell(`cmd wifi forget-network ${l.trim().split(/\s+/)[0]}`, { silencio: true });
    gps(...INICIO, { alt: 288 });
    // App sin datos: si al arrancar ya hay un track, se vuelve a borrar
    for (let i = 0; i < 3; i++) {
      await a.abrir({ limpia: true, pausa: 4000 });
      if (!buscar(/^Track: /) && !buscar('Iniciar ruta')) break;
      console.log('la app no ha arrancado limpia, se repite');
    }
    // 0.5.0: permiso de llamadas (avisos de llamada en el TFT) y pantalla de Novedades la primera vez
    if (buscar('Permitir')) {
      await foto('02-permiso-llamadas', { resaltar: ['Permitir'] });
      await tocar('Permitir', { pausa: 3000 });
    }
    if (buscar('Novedades')) {
      await foto('03-novedades');
      await a.deslizar(540, 1950, 540, 700, { pausa: 1200 });
      await a.deslizar(540, 1950, 540, 700, { pausa: 1200 });
      await foto('03b-novedades');
      await tocar('← Volver', { pausa: 2000 });
    }
    await a.saltar(...INICIO, { alt: 288 });
  },

  // ---------- 1. Antes de empezar ----------
  async '01-pantalla-principal'() {
    await foto('01-pantalla-principal', {
      pausa: 3000,
      resaltar: [r(30, 150, 1062, 265), r(945, 870, 1063, 1440), r(30, 2195, 1050, 2318), buscar(/°/) ?? r(900, 270, 1070, 350)],
    });
  },
  // Botón Centrar (0.5.0): aparece al mover el mapa con el dedo
  async '02-centrar'() {
    await a.deslizar(540, 1400, 300, 900, { pausa: 2000 });
    await foto('02c-boton-centrar', { resaltar: [/Centrar/] });
    await tocar(/Centrar/, { pausa: 2000 });
  },

  // ---------- 3. Tracks GPX ----------
  async '04-tracks-vacio'() {
    await tocar('Tracks');
    await foto('04-tracks-vacio', { resaltar: ['Importar GPX'] });
  },
  async '05-importar'() {
    await tocar('Importar GPX', { pausa: 2500 });
    if (!buscar('bardena-negra.gpx')) { await tocar({ x1: 0, y1: 136, x2: 147, y2: 262 }); await tocar(/^(Descargas|Downloads)$/, { pausa: 2000 }); }
    await foto('05-selector-archivos', { resaltar: ['bardenas.gpx'] });
    await tocar('bardenas.gpx', { pausa: 4000 });
    await importar('bardena-negra.gpx');
    await foto('06-tracks-lista');
  },
  async '07-track'() {
    if (!buscar('Tracks GPX')) await tocar('Tracks');
    await tocar('Bardenas Reales vuelta', { pausa: 3000 });
    await foto('07-track-seleccionado', { resaltar: [r(30, 2025, 1050, 2163), 'Iniciar ruta'] });
  },
  async '08-ficha'() {
    await tocar('Track: Bardenas Reales vuelta', { pausa: 2000 });
    ver();
    await foto('08-ficha-track');
  },
  async '09-editar'() {
    await tocar('Editar', { pausa: 1500 });
    ver();
    await foto('09-editar-track');
    await tocar('Cancelar');
  },
  async '10-perfil'() {
    if (!buscar('Perfil')) await tocar('Track: Bardenas Reales vuelta', { pausa: 2000 });
    await tocar('Perfil', { pausa: 2500 });
    ver();
    await foto('10-perfil-altitud');
    await tocar([620, 2150], { pausa: 2500 });
    ver();
    await foto('11-perfil-punto');
    await tocar('Cerrar');
  },
  async '12-compartir'() {
    await tocar('Track: Bardenas Reales vuelta', { pausa: 2000 });
    await tocar('Compartir', { pausa: 3000 });
    ver();
    await foto('12-compartir-gpx');
    await atras({ pausa: 1500 });
  },

  // ---------- 4. Navegar ----------
  async '13-enlace'() {
    await cerrarPaneles();
    if (buscar('Parar')) await tocar('Parar', { pausa: 2000 });
    // El diálogo solo sale si la app ya tiene la posición lejos del inicio; si no, se reintenta
    for (let i = 0; i < 4; i++) {
      await a.saltar(...FUERA, { alt: 300 });
      await espera(4000);
      await tocar('Track: Bardenas Reales vuelta', { pausa: 2000 });
      await tocar('Seguir track', { pausa: 2500 });
      if (buscar('No estás en el track')) break;
      console.log('sin diálogo de enlace, se reintenta');
      await cerrarPaneles();
    }
    ver();
    await foto('13-dialogo-enlace');
    await tocar(/Enlace al punto más cercano/, { pausa: 6000 });
    ver();
    await foto('14-navegando-enlace', { pausa: 3000, resaltar: [r(20, 290, 1060, 490)] });
    await tocar('Parar', { pausa: 2000 });
  },
  async '15-navegando'() {
    await cerrarPaneles();
    if (buscar('Parar')) await tocar('Parar', { pausa: 2000 });
    const tramo = PUNTOS.slice(300, 330);
    await a.saltar(...tramo[0]);
    if (!buscar('Iniciar ruta') && !buscar('Parar')) { await tocar('Tracks'); await tocar('Bardenas Reales vuelta', { pausa: 3000 }); }
    if (!buscar('No estás en el track') && !buscar('Parar')) await tocar('Iniciar ruta', { pausa: 2500 });
    if (buscar('No estás en el track')) await tocar('Iniciar ruta sin enlace', { pausa: 2500 });
    // Ordenador de viaje a cero, para que la media y la máxima salgan de esta marcha
    const vel = buscar('VEL');
    if (vel) {
      await tocar([540, vel.cy], { pausa: 2000 });
      if (buscar('Reiniciar parcial')) { await tocar('Reiniciar parcial', { pausa: 800 }); await tocar(/Reiniciar|Confirmar|Pulsa/, { pausa: 1500 }).catch(() => {}); }
      await cerrarPaneles();
    }
    // Marcha coherente: unos 40 m cada 4 s (≈ 36 km/h), con la velocidad que sale de la distancia
    await a.recorrer(tramo.slice(1), { velocidad: 'auto', cada: 4000 });
    ver();
    await foto('15-navegando', { pausa: 2500 });
    // Salirse del track: unos 150 m al oeste del último punto
    const [la, lo, al] = tramo.at(-1);
    const fuera = [1, 2, 3, 4].map(i => [la + 0.0002 * i, lo - 0.0005 * i, al]);
    await a.recorrer([tramo.at(-1), ...fuera], { velocidad: 'auto', cada: 4000 });
    ver();
    await foto('16-fuera-de-track', { pausa: 2000 });
    // Tiempo y viaje (0.5.0): tocando la barra de datos de arriba, con el ordenador de viaje ya con kilómetros
    const barra = buscar('VEL');
    await tocar([540, barra ? barra.cy : 330], { pausa: 2500 });
    ver();
    await foto('16b-tiempo-viaje');
    await cerrarPaneles();
    if (buscar('Parar')) await tocar('Parar', { pausa: 2000 });
  },

  // ---------- 5. Buscar sitios y crear rutas ----------
  async '17-buscar'() {
    await cerrarPaneles();
    if (buscar('Parar')) await tocar('Parar', { pausa: 2000 });
    if (buscar('✕ Quitar')) await tocar('✕ Quitar', { pausa: 2000 });
    await a.saltar(...INICIO, { alt: 288 });
    await tocar('Buscar pueblo, dirección...', { pausa: 2000 });
    ver();
    await foto('17-buscador');
    await a.escribir('Castildetierra', { pausa: 5000 });
    await a.ocultarTeclado();
    await tocar('Trail Fácil', { pausa: 1500 });
    ver();
    await foto('18-resultados', { resaltar: ['Trail Fácil', 'Barranco de Las Cortinas'] });
  },
  async '19-destino'() {
    await tocar('Barranco de Las Cortinas', { pausa: 8000 });
    await ajustar();
    ver();
    await foto('19-destino', { pausa: 2000 });
  },
  async '20-chincheta'() {
    if (buscar('✕')) await tocar([652, 208], { pausa: 1500 }); // quita el destino
    await a.pulsacionLarga([430, 1000], { pausa: 4000 });
    ver();
    await foto('20-chincheta');
  },
  async '21-generador'() {
    await cerrarPaneles();
    if (buscar('Guardar')) await tocar([300, 650], { pausa: 1500 }); // toque en vacío: cierra la chincheta
    await tocar('Tracks'); await tocar('Generar Ruta', { pausa: 2000 });
    ver();
    await foto('21-generador-a-b');
    await tocar('Circular (Loop)', { pausa: 1500 });
    ver();
    await foto('22-generador-loop');
    await tocar('50 km'); await tocar('Trail / Pistas');
    await a.deslizar(540, 1900, 540, 900);
    ver();
    await tocar(/^Generar Loop/, { pausa: 12000 });
    await ajustar();
    ver();
    await foto('23-loop-generado', { pausa: 2000 });
    await tocar([652, 208], { pausa: 1500 }); // quita el destino
  },

  // ---------- 6. Grabar (REC) ----------
  async '24-rec'() {
    await cerrarPaneles();
    if (buscar('✕ Quitar')) await tocar('✕ Quitar', { pausa: 1500 });
    if (buscar('Guardar en Tracks')) await tocar([652, 208], { pausa: 1500 });
    const tramo = PUNTOS.slice(600, 640);
    await a.saltar(...tramo[0]);
    await tocar('REC', { pausa: 1500 });
    await a.recorrer(tramo, { velocidad: 32, cada: 700 });
    ver();
    await foto('24-rec-en-vivo', { resaltar: ['REC EN VIVO'] });
    await tocar('REC', { pausa: 2000 });
    ver();
    await foto('25-fin-grabacion');
    await tocar('Guardar en Mis Rutas', { pausa: 2500 });
    ver();
  },

  // ---------- 7. Waypoints ----------
  async '26-pin'() {
    await cerrarPaneles();
    if (buscar('✕ Quitar')) await tocar('✕ Quitar', { pausa: 1500 });
    await pinRapido();
    ver();
    await foto('26-pin-rapido');
    await tocar('Fuente / Agua', { pausa: 2000 });
  },
  async '27-waypoint'() {
    await cerrarPaneles();
    await a.pulsacionLarga([600, 800], { pausa: 4000 });
    await tocar('Guardar', { pausa: 1500 });
    await foto('27a-guardar-waypoint-tipos');
    const fila = buscar('TIPO DE WAYPOINT').cy + 100;
    for (let i = 0; i < 4 && !buscar(/^Mirador/); i++) await a.deslizar(850, fila, 300, fila);
    await tocar(/^Mirador/);
    await tocar([540, buscar('NOMBRE DEL PUNTO').cy + 121], { pausa: 1200 });
    await a.vaciarCampo();
    await a.escribir('Mirador de Castildetierra');
    await a.ocultarTeclado();
    ver();
    await foto('27-guardar-waypoint', { resaltar: [/^Mirador$/] });
    await tocar('✓ Guardar Waypoint', { pausa: 2000 });
  },
  async '28-lista'() {
    await cerrarPaneles();
    if (buscar('Guardar')) await tocar([300, 650], { pausa: 1500 });
    await pinRapido();
    await tocar('Ver y administrar todos los Waypoints', { pausa: 2000 });
    ver();
    await foto('28-mis-waypoints');
    await tocar('Ver', { n: -1, pausa: 3000 });   // el último: Mirador de Castildetierra; centra el mapa en él
    await tocar([540, 1163], { pausa: 2500 });    // toque sobre el marcador: abre su ficha
    ver();
    await foto('29-ficha-waypoint');
    await cerrarPaneles();
  },

  // ---------- 8. Mapas offline ----------
  async '34-offline'() {
    await cerrarPaneles();
    await tocar(BTN.offline, { pausa: 2000 });
    ver();
    await foto('34-offline-zonas');
    await tocar('Zonas Trail', { contiene: true, pausa: 1500 });
    ver();
    await foto('35-offline-zonas-trail');
    await tocar('Descargados', { contiene: true, pausa: 1500 });
    ver();
    await foto('36-offline-descargados');
    await tocar('← Volver', { pausa: 1500 });
  },

  // ---------- 9. Pantalla de la moto ----------
  async '37-moto'() {
    await cerrarPaneles();
    await tocar('Moto', { pausa: 2500 });
    ver();
    await foto('37-moto');
  },
  async '38-moto-ajustes'() {
    if (!buscar('Enviar a Pantalla de Moto')) await tocar('Moto', { pausa: 2500 });
    await a.deslizar(540, 1900, 540, 900, { pausa: 1500 });
    const az = buscar('Auto-Zoom dinámico por velocidad');
    if (!buscar('CONFIGURACIÓN VELOCIDAD Y ZOOM')) await tocar([960, az.cy + 20], { pausa: 1500 });
    ver();
    await foto('38-moto-autozoom');
    await a.deslizar(540, 1900, 540, 700, { pausa: 1500 });
    ver();
    await foto('39-moto-tft');
  },
  // QR de prueba de Tools/moto_falsa_wifi.py (moto ficticia, no es de nadie)
  async '40-moto-qr'() {
    // Escáner de cámara (en el emulador sale la cámara virtual): se abre y se cierra
    await tocar('Escanear QR Wi-Fi de la pantalla', { pausa: 4000 });
    ver();
    await foto('40a-moto-escaner', { pausa: 2000 });
    await tocar('Cerrar', { pausa: 1500 });
    await tocar('Introducir o pegar texto del QR manualmente', { pausa: 1500 });
    await tocar('http://www.carbit.com.cn/... o HJ-064441', { contiene: true, pausa: 1000 });
    await a.escribir('http://www.carbit.com.cn/down6/index.html?modelid=37512&sn=SIM0000001&action=9&ssid=DIRECT-HJ-5G-RIEJU307&pwd=12345678&auth=WPA-PSK&name=RIEJU307');
    await a.ocultarTeclado();
    ver();
    await foto('40-moto-qr-manual');
    await tocar('Guardar QR', { pausa: 4000 });
    // Avisos de Android: permitir sugerencias de red y guardar la red de la moto (solo la primera vez)
    if (buscar('Permitir')) {
      await foto('41-moto-sugerencia-wifi', { resaltar: ['Permitir'] });
      await tocar('Permitir', { pausa: 3000 });
    }
    if (buscar('¿Guardar esta red?')) {
      await foto('42-moto-guardar-red', { resaltar: ['Guardar'] });
      await tocar('Guardar', { pausa: 3000 });
    }
    ver();
    await foto('43-moto-wifi-guardada');
  },
  async '44-moto-conectar'() {
    for (let i = 0; i < 4; i++) await a.deslizar(540, 700, 540, 1900, { pausa: 800 });
    // Al guardar el QR la app ya se pone a buscar la pantalla sola
    if (buscar('Conectar y enviar mapa')) await tocar('Conectar y enviar mapa', { pausa: 4000 });
    ver();
    await foto('44-moto-buscando', { resaltar: ['Buscando pantalla Wi-Fi...'] });
    // Llamada entrante simulada (0.5.0: aviso de llamada en el TFT); se cuelga enseguida
    a.adb(['emu', 'gsm', 'call', '600000000'], { silencio: true });
    await espera(5000);
    await foto('44b-moto-llamada');
    a.adb(['emu', 'gsm', 'cancel', '600000000'], { silencio: true });
    await espera(3000);
    for (let i = 0; i < 3 && !buscar('Enviar a Pantalla de Moto'); i++) await atras({ pausa: 1000 });
    await tocar('Registro', { pausa: 2000 });
    ver();
    await foto('45-moto-registro');
    await tocar('Cerrar', { n: -1, pausa: 1500 });
    await tocar('Detener envío a la moto', { contiene: true, pausa: 2000 });
  },

  // ---------- 10. Grupo en ruta ----------
  async '46-grupo'() {
    await cerrarPaneles();
    await tocar('Grupo', { pausa: 2500 });
    ver();
    await tocar('Tu nombre o mote (ej: Óscar)', { contiene: true, pausa: 1000 });
    await a.vaciarCampo();
    await a.escribir('Piloto');
    await a.ocultarTeclado();
    await tocar('Guardar', { pausa: 1500 });
    ver();
    await foto('46-grupo-sin-grupo');
  },
  async '47-grupo-crear'() {
    await tocar('Crear grupo nuevo', { pausa: 5000 });
    ver();
    await foto('47-grupo-creado');
    await tocar('Ver QR', { pausa: 2000 });
    ver();
    await foto('48-grupo-qr');
    await tocar('Ocultar QR', { pausa: 1000 });
    await a.deslizar(540, 1900, 540, 800, { pausa: 1500 });
    ver();
    await foto('49-grupo-tft-bateria');
    await a.deslizar(540, 1900, 540, 700, { pausa: 1500 });
    ver();
    await foto('50-grupo-salir', { resaltar: ['Salir del grupo'] });
    await tocar('Salir del grupo', { pausa: 2500 });
    await cerrarPaneles();
  },

  // ---------- 11. Ajustes, reportes y actualizaciones ----------
  async '51-ajustes'() {
    await cerrarPaneles();
    await tocar(BTN.ajustes, { pausa: 2500 });
    ver();
    await foto('51-ajustes');
    // Cada tarjeta, desplazada hasta su título
    for (const [titulo, nombre] of [
      ['MAPA Y NAVEGACIÓN GPX', '52-ajustes-mapa'],
      ['BOTONES EN PANTALLA (HUD)', '53-ajustes-botones'],
      ['Pantalla Moto', '54-ajustes-botones-2'],
      ['NOVEDADES', '57-ajustes-novedades-tiempo'],
      ['RUTA Y NAVEGACIÓN · NUEVO', '58-ajustes-ruta'],
      ['LLAMADAS Y BATERÍA EN EL TFT · NUEVO', '59-ajustes-llamadas'],
    ]) { await alTitulo(titulo); ver(); await foto(nombre); }
  },
  // Avisos por voz y detección de caída: se activan para enseñar sus opciones y se vuelven a desactivar
  async '60-voz'() {
    const t = await alTitulo('AVISOS POR VOZ · NUEVO');
    const fila = buscar('Avisos por voz');
    await tocar([960, fila.cy + 20], { pausa: 2000 });
    // Activarla arranca el motor de voz: tarda unos segundos en desplegar las opciones
    for (let i = 0; i < 10 && !buscar('Avisos que quieres oír'); i++) await espera(1000);
    await alTitulo('AVISOS POR VOZ · NUEVO');
    ver();
    await foto('60-ajustes-voz');
    await a.deslizar(540, 1900, 540, 900, { pausa: 1200 });
    ver();
    await foto('60b-ajustes-voz');
    await alTitulo('AVISOS POR VOZ · NUEVO');
    const fila2 = buscar('Avisos por voz');
    await tocar([960, fila2.cy + 20], { pausa: 1500 });
  },
  async '61-caida'() {
    await alTitulo('DETECCIÓN DE CAÍDA · NUEVO');
    const fila = buscar('Detección de caída');
    await tocar([960, fila.cy + 20], { pausa: 2000 });
    await alTitulo('DETECCIÓN DE CAÍDA · NUEVO');
    ver();
    await foto('61-ajustes-caida');
    await a.deslizar(540, 1900, 540, 900, { pausa: 1200 });
    ver();
    await foto('61b-ajustes-caida');
    // Probar la alarma (no envía nada): pantalla roja y ESTOY BIEN
    for (let i = 0; i < 6 && !buscar(/Probar la alarma/); i++) await a.deslizar(540, 1900, 540, 1200, { pausa: 900 });
    if (buscar(/Probar la alarma/)) {
      await tocar(/Probar la alarma/, { pausa: 3000 });
      ver();
      await foto('62-caida-alarma');
      if (buscar(/ESTOY BIEN/)) await tocar(/ESTOY BIEN/, { pausa: 2000 });
    }
    await alTitulo('DETECCIÓN DE CAÍDA · NUEVO');
    const fila2 = buscar('Detección de caída');
    await tocar([960, fila2.cy + 20], { pausa: 1500 });
  },
  async '63-manillar'() {
    for (const [titulo, nombre] of [
      ['BOTONES DEL MANILLAR · NUEVO', '63-ajustes-manillar'],
      ['REGISTROS Y DIAGNÓSTICO · NUEVO', '64-ajustes-registros'],
    ]) {
      try { await alTitulo(titulo); ver(); await foto(nombre); } catch (e) { console.log('SIN CAPTURA', nombre, e.message); }
    }
    // Actualizaciones está al final: no puede subir más, se baja del todo
    for (let i = 0; i < 6; i++) await a.deslizar(540, 2000, 540, 500, { ms: 200, pausa: 400 });
    await foto('55-ajustes-version', { pausa: 1500 });
  },
  // Reportar bug: solo se abre y se cierra, NUNCA se envía (crearía una incidencia real en GitHub)
  async '56-bug'() {
    if (!buscar('← Volver')) { await cerrarPaneles(); await tocar(BTN.ajustes, { pausa: 2500 }); }
    await alTitulo('SOPORTE Y REPORTES');
    const fila = buscar('Reportar bug o sugerir mejora');
    await tocar([915, fila.cy + 60], { pausa: 2500 });
    ver();
    await foto('56-reportar-bug');
    await cerrarPaneles();
  },

  // ---------- 2. El mapa ----------
  async '30-capas'() {
    await cerrarPaneles();
    await a.saltar(...INICIO, { alt: 288 });
    await tocar(BTN.capas, { pausa: 1500 });
    ver();
    await foto('30-capas');
    await tocar('IGN Topográfico', { pausa: 5000 });
    await cerrarPaneles();
    await foto('31-capa-ign', { pausa: 4000 });
    await tocar(BTN.capas, { pausa: 1500 });
    await tocar('Satélite Híbrido (HD)', { pausa: 5000 });
    await cerrarPaneles();
    await foto('32-capa-satelite', { pausa: 4000 });
    await tocar(BTN.capas, { pausa: 1500 });
    await tocar('Trail OSM (CyclOSM)', { pausa: 5000 });
    await cerrarPaneles();
    await foto('33-capa-trail', { pausa: 4000 });
    await tocar(BTN.capas, { pausa: 1500 });
    await tocar('Carreteras (Vial HD)', { pausa: 3000 });
    await cerrarPaneles();
  },

  // ---------- Luz y modo noche (0.5.0): se cambia la hora del emulador (ocaso en Arguedas el 29/11: 17:36) ----------
  async '65-luz'() {
    await cerrarPaneles();
    a.hora('2026-11-29T16:35:45+01:00'); // cruza «1 h antes del ocaso» a los pocos segundos
    for (let i = 0; i < 25; i++) { if (buscar(/Queda .* de luz/)) break; await espera(1000); }
    ver();
    if (buscar(/Queda .* de luz/)) await foto('65a-aviso-luz', { pausa: 300, resaltar: [/Queda .* de luz/] });
    a.hora(HORA('16:45'));
    await espera(8000);
    await foto('65-luz-restante', { resaltar: [/☀️/] });
    a.hora(HORA('18:05'));
    await espera(10000);
    await foto('66-modo-noche', { pausa: 3000 });
    a.hora(HORA('11:00'));
    await espera(5000);
  },
});

function ver() { if (process.env.VER) { for (const n of arbol()) if (n.texto || n.clicable) console.log(n.cx, n.cy, n.clicable ? '*' : ' ', n.texto); console.log('-----'); } }
