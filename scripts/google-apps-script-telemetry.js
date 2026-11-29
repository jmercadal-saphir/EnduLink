/**
 * Receptor gratuito (Google Apps Script + Hoja de cálculo) de los datos OPCIONALES de EnduLink:
 * - Resumen anónimo de uso al acabar cada ruta (mode = "usage_summary") -> pestaña "Uso"
 * - Cierres inesperados de la app (mode = "crash")                        -> pestaña "Cierres"
 *
 * Solo llega algo si el usuario lo activa en Ajustes -> Registros y diagnóstico y pega la dirección
 * de este script. No incluye la posición exacta (región redondeada a ~10 km) ni el recorrido GPS.
 *
 * CONFIGURACIÓN (guía completa en docs/configurar-reportes-y-registros.md):
 * 1. Crea una Hoja de cálculo de Google vacía. Menú Extensiones -> Apps Script.
 * 2. Pega este código y guarda.
 * 3. Implementar -> Nueva implementación -> Tipo "Aplicación web":
 *      - Ejecutar como: "Yo"
 *      - Quién tiene acceso: "Cualquier usuario"
 * 4. Copia la URL https://script.google.com/macros/s/.../exec y pégala en la app:
 *      Ajustes -> Registros y diagnóstico -> "Dirección de destino (script de Google)".
 */

var USAGE_HEADERS = [
  'Recibido', 'Instalación', 'Versión', 'Plataforma', 'Inicio', 'Minutos', 'Km', 'Región',
  'TFT conectado', 'Segundos hasta conectar', 'Cortes TFT', 'Batería inicio %', 'Batería fin %',
  'Fallos de ruta', 'Fallos descarga offline', 'Funciones usadas'
];
var CRASH_HEADERS = ['Recibido', 'Instalación', 'Versión', 'Plataforma', 'Detalle'];

function sheetFor(name, headers) {
  var book = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = book.getSheetByName(name) || book.insertSheet(name);
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(headers);
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function doPost(e) {
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    var d = JSON.parse(raw);
    var now = new Date();

    if (d.mode === 'usage_summary') {
      sheetFor('Uso', USAGE_HEADERS).appendRow([
        now, d.installId || '', d.appVersion || '', d.platform || '', d.startedAt || '',
        d.durationMin || 0, d.km || 0, d.region || '', d.tftConnected ? 'sí' : 'no',
        d.tftSecondsToConnect == null ? '' : d.tftSecondsToConnect, d.tftDisconnects || 0,
        d.batteryStartPct, d.batteryEndPct, d.routeCalcFailures || 0, d.offlineDownloadFailures || 0,
        (d.featuresUsed || []).join(', ')
      ]);
      return json({ ok: true, mode: 'usage_summary' });
    }

    if (d.mode === 'crash') {
      sheetFor('Cierres', CRASH_HEADERS).appendRow([
        now, d.installId || '', d.appVersion || '', d.platform || '', String(d.crashLog || '').slice(0, 45000)
      ]);
      return json({ ok: true, mode: 'crash' });
    }

    return json({ ok: false, error: 'modo desconocido' });
  } catch (err) {
    return json({ ok: false, error: String(err) });
  }
}

function json(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
