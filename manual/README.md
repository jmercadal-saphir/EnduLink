# Manual de usuario de EnduLink

PDF ilustrado con capturas reales de la app, hechas en el **emulador de Android por adb**.

## Estructura

```
manual/
  build-pdf.mjs          manual.md + manual.json → pdf/<salida>.pdf (portada, índice, cabecera con logo, figuras numeradas, avisos)
  captura/
    android.mjs          adb: abrir la app, tocar por texto o coordenadas, escribir, deslizar, GPS simulado, foto con recuadros rojos
                         node android.mjs  → vuelca lo que hay en pantalla (textos, botones clicables y coordenadas)
    hoja.mjs             hoja de contactos de varias capturas, para revisarlas de un vistazo
    ver-pdf.mjs          fotos de las páginas del PDF, para revisarlo sin visor
    datos/*.gpx          tracks de ejemplo (Bardenas Reales, generados con BRouter sobre OpenStreetMap)
  usuario/               MANUAL COMPLETO
    manual.json          título, área, para quién, versión, nombre del PDF
    manual.md            texto del manual
    pasos.mjs            guion de capturas (rehace todas o las que se nombren)
    shots/NN-nombre.png  capturas 1080×2400 (no se suben a git: se regeneran con pasos.mjs)
  basico/                GUÍA RÁPIDA (5-10 páginas como máximo); usa las capturas de usuario/shots
    manual.json, manual.md
  pdf/                   los PDF; nunca se sobrescribe uno publicado (build-pdf añade fecha y hora si el nombre existe)
```

Con cada versión nueva de la app se hacen **los dos** (`node build-pdf.mjs usuario basico`), con la versión en el nombre del PDF, y lo nuevo se marca escribiendo `[NOVEDAD]` en el texto (sale como etiqueta naranja). Antes, comprobar que la app de verdad ha cambiado (commits y versión instalada en el emulador).

## Preparación (una vez)

1. Android SDK con `cmdline-tools`, `emulator`, `platform-tools` y la imagen `system-images;android-34;google_apis;x86_64`.
2. Emulador: `avdmanager create avd -n EnduLink_Pixel -k "system-images;android-34;google_apis;x86_64" -d pixel_7`.
3. Emulador en español (para que los diálogos de Android salgan en español):
   `adb root` y `adb shell "setprop persist.sys.locale es-ES; setprop ctl.restart zygote"`. Después, **`adb unroot`**: el GPS simulado de red solo funciona con adb sin root.
4. `cd manual\captura` y `npm install`.

## Cada vez

1. Arranca el emulador: `emulator -avd EnduLink_Pixel`.
2. Compila e instala la app: `.\gradlew :androidApp:installDebug`.
3. Copia los GPX de ejemplo: `adb push manual/captura/datos/bardenas.gpx /sdcard/Download/` (y `bardena-negra.gpx`).
4. `node manual\usuario\pasos.mjs [paso ...]`. Empieza con la app **borrada** (`pm clear`), pone la barra de estado en modo demo (10:00, batería llena), el reloj del emulador a las 11:00 (si no, el modo noche oscurece el mapa) y el GPS en Arguedas. El paso `65-luz` cambia la hora para captar la luz restante y el modo noche. **Mira cada PNG antes de usarlo** (`node captura\hoja.mjs salida.png shots\*.png`).
5. `node manual\build-pdf.mjs usuario`. El PDF sale en `manual\pdf\`.
6. Revisa el PDF: `node manual\captura\ver-pdf.mjs <pdf> <carpeta> <nº páginas>`.

## Convenciones

- **Texto**: segunda persona, frases cortas, nombres tal como salen en la app, sin código ni nombres internos. `#` = capítulo (página nueva). Avisos con `> [!NOTE]`, `[!TIP]`, `[!IMPORTANT]`, `[!WARNING]`.
- **Capturas verticales**: el PDF las pone estrechas y centradas; dos seguidas van una al lado de la otra.
- **Resaltado**: `foto(nombre, { resaltar: [...] })` recuadra en rojo textos (si el texto está dentro de un botón, recuadra el botón) o rectángulos `{x1,y1,x2,y2}`.
- **Botones sin texto**: casi todos los iconos de la app no tienen descripción de accesibilidad, así que se pulsan por coordenadas (ver `BTN` y `columna()` en `pasos.mjs`).
- **Datos**: nada personal. Piloto «Piloto», moto ficticia del simulador (`Tools/moto_falsa_wifi.py`, SSID DIRECT-HJ-5G-RIEJU307), GPS en las Bardenas Reales.

## Qué no se hace al capturar

- **No se envía ningún reporte** desde «Reportar Bug o Mejora» (crearía una incidencia real en GitHub): solo se abre.
- **No se descargan zonas offline** (miles de teselas a servidores públicos): se enseña la pantalla.
- El **grupo** se crea en una sala aleatoria de los brokers MQTT públicos y se sale al terminar.
- **Sin moto real** no se puede capturar el estado «Enviando mapa a la moto» ni el vídeo del TFT. Se podría con `Tools/moto_falsa_wifi.py` (Python) y `adb forward tcp:10920-10922`; en este equipo no hay Python.
- Tampoco hay capturas de compañeros en el mapa (necesitaría `Tools/companero_falso_grupo.py`, también en Python).
