# Configurar los reportes y registros en tu propia cuenta

Desde la versión 0.5.0 la app puede recopilar información para mejorarla. Esta guía explica cómo hacer que
todo llegue a **tu** GitHub y a **tu** cuenta de Google en lugar de a los del autor original.

Mientras no hagas estos pasos, la app sigue funcionando igual: los reportes de fallos van al script del
autor original y el resumen de uso y los cierres no se envían a ningún sitio.

## Qué hay

| Qué | Dónde se configura | Por defecto |
|---|---|---|
| Registro de ruta (capa 1) | Ajustes → Registros y diagnóstico → Exportar registro | Activado, **solo en el móvil**. Tú decides si lo compartes |
| Resumen anónimo de uso (capa 2) | Ajustes → Registros y diagnóstico | Desactivado |
| Cierres inesperados (capa 3) | Ajustes → Registros y diagnóstico | Desactivado |
| Reportes de fallos e ideas | Botón de reporte de la app | Script del autor original |

## 1. Reportes de fallos → tus issues de GitHub

1. Crea un token en GitHub: *Settings → Developer settings → Fine-grained tokens*, solo para tu repositorio
   `EnduLink`, con permiso **Contents: Read and write** (o **Actions: Write**).
2. Abre <https://script.google.com> → *Nuevo proyecto* y pega el contenido de
   [`scripts/google-apps-script-bug-relay.js`](../scripts/google-apps-script-bug-relay.js).
3. *Configuración del proyecto* (engranaje) → *Propiedades del script* → añade:
   - `GITHUB_TOKEN`: el token del paso 1
   - `GITHUB_REPO`: `tu-usuario/EnduLink` (tu repositorio en GitHub)
   - `NOTIFY_EMAIL`: el email donde quieres recibir los avisos (queda solo en el script, no en el código)
4. *Implementar → Nueva implementación → Aplicación web*. Ejecutar como **Yo**; acceso **Cualquier usuario**.
5. Copia la URL que termina en `/exec` y pégala en la app: **Ajustes → Registros y diagnóstico → Destino de
   los reportes de fallos**. Si quieres que sea la opción por defecto para todos, cámbiala también en
   `BugReportManager.DEFAULT_RELAY_WEBHOOK_URL`.
6. (Opcional) En tu repositorio de GitHub, *Settings → Secrets and variables → Actions*, añade
   `BUG_RELAY_WEBHOOK_URL` con esa misma URL (para el correo de vuelta tras el análisis) y `GEMINI_API_KEY`
   si quieres usar Gemini como respaldo del análisis automático.

## 2. Resumen de uso y cierres → tu hoja de Google

1. Crea una hoja de cálculo vacía en Google Drive → *Extensiones → Apps Script*.
2. Pega el contenido de [`scripts/google-apps-script-telemetry.js`](../scripts/google-apps-script-telemetry.js) y guarda.
3. *Implementar → Nueva implementación → Aplicación web*. Ejecutar como **Yo**; acceso **Cualquier usuario**.
4. Copia la URL `/exec` y pégala en la app: **Ajustes → Registros y diagnóstico → Dirección de destino**.
5. Activa *Enviar resumen anónimo de uso* y/o *Enviar cierres inesperados*.

Cada ruta terminada añade una fila en la pestaña **Uso**; cada cierre inesperado, una fila en **Cierres**.

## Qué se envía (y qué no)

- **Resumen de uso:** versión y plataforma, hora de inicio redondeada, minutos, km, región redondeada a
  ~10 km, si el TFT conectó y cuánto tardó, cortes del TFT, batería al empezar y al acabar, fallos al calcular
  rutas o descargar mapas, y funciones usadas. Con un identificador aleatorio de instalación.
- **Nunca:** posición exacta, recorrido GPS, nombre, teléfono ni contactos.
- El **registro de ruta** no sale del móvil salvo que lo exportes tú.
