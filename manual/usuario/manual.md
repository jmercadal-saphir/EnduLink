# Novedades de la versión 0.5.0

Todo lo nuevo de esta versión va marcado en el manual con la etiqueta [NOVEDAD]. En resumen:

| Novedad | Qué hace | Dónde se explica |
|---|---|---|
| **Temperatura actual** | La temperatura donde estás, arriba a la derecha del mapa y en el TFT junto a la hora. | *Tiempo, luz y viaje* |
| **Luz que queda y modo noche** | Aviso antes del ocaso, indicador del tiempo de luz y el mapa que se oscurece poco a poco al anochecer. | *Tiempo, luz y viaje* |
| **Aviso de lluvia** | Te avisa si va a llover en los próximos minutos. | *Tiempo, luz y viaje* |
| **Tiempo y viaje** | Hoja con el tiempo, el orto, el ocaso y el **ordenador de viaje** (km parcial, media, máxima, desnivel). | *Tiempo, luz y viaje* |
| **Barra de progreso de la ruta** | Kilómetros hechos, porcentaje y tu posición en el track, arriba y en el TFT. | *Navegar un track* |
| **Pendiente que viene** | «⛰ Rampa 18 % en 200 m» antes de llegar a ella. | *Navegar un track* |
| **Botón Centrar** | El botón redondo de la mira desaparece: al mover el mapa sale **➤ Centrar**. Al navegar se recentra solo. | *El mapa* |
| **Llamadas y batería en el TFT** | Llamada entrante, perdida y en curso, y batería baja del móvil, en el cuadro de la moto. | *Pantalla de la moto* |
| **Dato del TFT configurable** | Elige qué sale en el recuadro inferior derecho del cuadro. | *Pantalla de la moto* |
| **Botones del manillar** | Controla EnduLink con los botones de la moto. | *Pantalla de la moto* |
| **Avisos por voz** | Avisos hablados por el intercomunicador del casco. | *Avisos por voz* |
| **Detección de caída** | Cuenta atrás tras una caída y, si no la cancelas, aviso al grupo y SMS a tu contacto. | *Detección de caída* |
| **Registros y diagnóstico** | Registro de ruta en el móvil y envíos opcionales para ayudar a mejorar la app. | *Ajustes* |
| **Novedades** | Pantalla con lo que trae cada versión. | *Antes de empezar* y *Ajustes* |

En **Ajustes**, las opciones nuevas están en tarjetas marcadas **· NUEVO**, entre *Mapas offline* y *Soporte y reportes*.

# Antes de empezar

**EnduLink** es una app de navegación para trail y enduro. Con ella sigues tracks GPX por pistas y caminos, buscas sitios, creas rutas por tipo de camino y grabas tus salidas. Además, envía el mapa por Wi-Fi a la **pantalla TFT de la moto** (cuadros compatibles con **EasyConn / Carbit Ride**, como los de Rieju, CFMoto, Voge o Benelli). Así el móvil puede ir guardado y bloqueado en el bolsillo.

Lo que puedes hacer con EnduLink:

| Para… | Usa… | Capítulo |
|---|---|---|
| Cargar y seguir un track GPX | **Tracks** e **Iniciar ruta** | Tracks GPX y Navegar un track |
| Ir a un pueblo, un cruce o unas coordenadas | El buscador de arriba | Buscar sitios y crear rutas |
| Crear una ruta de ida o un bucle por dificultad | **Generar Ruta** | Buscar sitios y crear rutas |
| Guardar tu recorrido como GPX | **REC** | Grabar tu ruta |
| Marcar cancelas, fuentes, pasos difíciles… | El pin rápido y los waypoints | Waypoints |
| Rodar sin cobertura | Los mapas offline | Mapas offline |
| Llevar el mapa en el cuadro de la moto | **Moto** | Pantalla de la moto |
| Ver a tus compañeros y avisarles | **Grupo** | Rutas en grupo |
| Ver el tiempo, la luz que queda y tus datos de viaje | La temperatura de arriba | Tiempo, luz y viaje |
| Que te avise por voz o si te caes | **Ajustes** | Avisos por voz y Detección de caída |

> [!NOTE]
> Las capturas de este manual están hechas en un emulador de Android, con el GPS simulado en las **Bardenas Reales** (Navarra) y dos tracks de ejemplo. En tu móvil verás tu posición, tus tracks y tu moto. La app está solo en español.

## Qué necesitas

- Un móvil con **Android 8.0 o superior** y GPS.
- Conexión a Internet para buscar sitios, calcular rutas y ver los mapas online. Sin cobertura puedes seguir navegando con los **mapas offline** que hayas descargado.
- Para la pantalla de la moto: una moto con cuadro **EasyConn / Carbit Ride** y su código QR de Wi-Fi.

## Instalar y actualizar

1. Desde el móvil, entra en la página de **Releases** del proyecto en GitHub (`github.com/laita-dev/EnduLink/releases`) y descarga **androidApp-release.apk** de la última versión.
2. Ábrelo. Si es la primera app que instalas fuera de Google Play, Android te pedirá permiso para **instalar aplicaciones desconocidas**: acéptalo.
3. Pulsa **Instalar**.

Después ya no hace falta volver a GitHub: la app avisa de las versiones nuevas en **Ajustes** y se actualiza desde dentro (capítulo *Ajustes*).

## Permisos

La primera vez que abres EnduLink, Android te pide:

- **Ubicación**: elige **Precisa**. Sin ella no hay posición, navegación ni grabación.
- **Notificaciones** (Android 13 o superior): permítelas. Mientras navegas, grabas o envías el mapa a la moto, EnduLink deja una notificación fija («Navegación y conexión con la moto activa») para seguir funcionando con la pantalla apagada.

- **Llamadas** [NOVEDAD] («¿Permitir que EnduLink haga y gestione llamadas?»): permítelo si quieres ver en el cuadro de la moto cuándo te llaman. EnduLink no hace ni contesta llamadas: solo sabe si suena, si la has perdido o cuánto dura.

![Permiso de llamadas, nuevo en la 0.5.0.](shots/02-permiso-llamadas.png)

La **cámara** se pide solo cuando escaneas un código QR (el de la moto o el de un grupo). Si activas el SMS de la detección de caída, se pide también el permiso de **SMS**.

## Novedades [NOVEDAD]

La primera vez que abres una versión nueva, EnduLink te enseña la pantalla **Novedades** con lo que trae. Pulsa **← Volver** para ir al mapa. Puedes volver a verla cuando quieras en **Ajustes → Novedades → Ver novedades**.

![Novedades de la versión 0.5.0.](shots/03-novedades.png)

![Más novedades, desplazando hacia abajo.](shots/03b-novedades.png)

> [!TIP]
> Hasta que el GPS tiene posición, el mapa sale centrado en Madrid.

## La pantalla principal

Todo pasa sobre el mapa. Los paneles (tracks, moto, grupo, ajustes…) se abren encima y se cierran con su botón **✕**, **Cerrar** o con el botón **Atrás** del móvil.

![Pantalla principal: barra superior, temperatura, botones de la derecha y barra inferior.](shots/01-pantalla-principal.png)

| Zona | Qué tiene |
|---|---|
| **Barra superior** | El buscador (**Buscar pueblo, dirección...**) con la mira para marcar un punto en el mapa, y tres botones: **Capas**, **Mapas offline** y **Ajustes**. |
| **Debajo, a la derecha** [NOVEDAD] | La **temperatura** (por ejemplo «☁️ 5°») y, al final del día o si va a llover, la luz que queda y el aviso de lluvia. Tócala para abrir **Tiempo y viaje**. |
| **Botones de la derecha** | Brújula, zoom **+** / **−**, ajustar a la ruta (solo con un track o una ruta), pin rápido y reportar un fallo. |
| **Barra inferior** | **REC**, **Tracks**, **Grupo** y **Moto**. Con un track seleccionado aparecen también **Iniciar ruta** y **Enlace**. |

Puedes cambiar qué botones salen y dónde en **Ajustes → Botones en pantalla (HUD)**.

> [!IMPORTANT]
> El botón **Atrás** cierra primero el panel que esté abierto. Si no hay ninguno, para la navegación y después quita el track seleccionado. Para salir de la app tienes que pulsarlo dos veces seguidas («Pulsa de nuevo para salir de EnduLink»).

# El mapa

## Moverte por el mapa

- **Arrastra** para mover el mapa, **pellizca** para acercar o alejar y **gira con dos dedos** para rotarlo.
- **Toca** un track, un waypoint o un compañero para abrir su ficha.
- **Mantén pulsado** en cualquier punto para soltar una **chincheta**: verás la dirección del sitio y podrás ir, añadirlo como parada o guardarlo como waypoint.

En cuanto mueves el mapa con el dedo, deja de seguir tu posición y aparece el botón **➤ Centrar** (ver más abajo).

## Los botones de la derecha

| Botón | Para qué sirve |
|---|---|
| **N** (brújula) | Cambia entre **norte arriba** y **rumbo arriba** (el mapa gira para que tu dirección de marcha quede siempre hacia arriba). |
| **+** / **−** | Acerca o aleja el mapa. |
| Recuadro naranja | Encuadra entera la ruta o el track activo. Solo sale si hay uno. |
| Pin azul | Abre **Puntos y Marcadores** para marcar algo en tu posición (capítulo *Waypoints*). |
| Bicho | Abre el formulario para reportar un fallo o proponer una mejora. Se pone rojo si la app se cerró de forma inesperada. |

## Volver a tu posición: botón Centrar [NOVEDAD]

El antiguo botón redondo de la mira ya no está. Ahora funciona como en Google Maps:

1. Mientras el mapa te sigue, no hay ningún botón de centrar.
2. Si mueves el mapa con el dedo, abajo aparece un botón azul **➤ Centrar**.
3. Púlsalo y el mapa vuelve a seguirte en el modo que tenías (norte arriba o rumbo arriba).

![Tras mover el mapa con el dedo aparece el botón Centrar.](shots/02c-boton-centrar.png)

Mientras **navegas**, si no tocas el mapa durante 15 segundos se vuelve a centrar solo. Puedes cambiar ese tiempo (o desactivarlo) en **Ajustes → Ruta y navegación → Volver a centrar solo al navegar** (No, 10, 15, 30 o 60 s). El lado en que sale el botón se elige en **Ajustes → Botones en pantalla (HUD) → Botón Centrar (al perder el centrado)**.

## Capas del mapa

Pulsa el botón **Capas** (arriba, el de las hojas apiladas) y elige el mapa de fondo. La capa activa lleva una ✓.

![Capas del Mapa (HD).](shots/30-capas.png)

| Capa | Cuándo usarla |
|---|---|
| **Carreteras (Vial HD)** | Mapa de carreteras limpio. Es la capa de inicio. Solo online. |
| **Esri World Street** | Mapa de carreteras clásico. Se puede descargar. |
| **OsmAnd Outdoor (HD)** | Pistas, senderos y curvas de nivel. Se puede descargar. |
| **Trail OSM (CyclOSM)** | Pistas de tierra, senderos, fuentes y relieve. Se puede descargar. |
| **IGN Topográfico** | El mapa oficial MTN25 de España con curvas de nivel. Se puede descargar. |
| **Satélite Híbrido (HD)** | Foto aérea con carreteras y nombres. Se puede descargar. |
| **Satélite Puro (Esri)** | Foto aérea sin rótulos. Se puede descargar. |

![Capa IGN Topográfico.](shots/31-capa-ign.png)

![Capa Satélite Híbrido.](shots/32-capa-satelite.png)

![Capa Trail OSM: las pistas salen como líneas discontinuas.](shots/33-capa-trail.png)

> [!TIP]
> Para planificar por pistas, **Trail OSM** o **IGN Topográfico** son las que más detalle dan. La capa **Carreteras** no se puede descargar: si vas a rodar sin cobertura, cambia antes a otra.

# Tracks GPX

Un **track GPX** es un recorrido grabado: el que te pasa un compañero, el que descargas de una web de rutas o el que grabas tú con **REC**. EnduLink lo dibuja en el mapa y te guía por él.

## Importar un GPX

1. Pulsa **Tracks** en la barra inferior.
2. Pulsa **Importar GPX**.

![Tracks GPX sin ningún track: pulsa Importar GPX.](shots/04-tracks-vacio.png)

3. Se abre el selector de archivos del móvil. Busca el GPX (normalmente en **Descargas**) y tócalo.

![Selector de archivos de Android: toca el GPX.](shots/05-selector-archivos.png)

EnduLink lo carga, lo dibuja en el mapa y lo deja seleccionado. Arriba verás «Track importado: nombre (km · puntos)». Repite para cargar más tracks.

![La lista con dos tracks importados. El último cargado queda como ACTIVA.](shots/06-tracks-lista.png)

También puedes abrir un GPX desde fuera de la app: desde WhatsApp, Telegram, Drive o el gestor de archivos, pulsa **Compartir** o **Abrir con** y elige **EnduLink**.

> [!NOTE]
> Se admiten archivos `.gpx` de hasta 25 MB. Si el archivo no es un GPX válido o está vacío, la app te lo dice y no carga nada. El enlace **O cargar track de muestra (Guadarrama)** carga un track de ejemplo llamado «Paso de Montaña», útil para probar la app.

## La lista de tracks

Cada track de la lista muestra su color, su nombre, la distancia y el desnivel positivo. El track seleccionado lleva la marca **ACTIVA**. Toca la fila para seleccionarlo.

Debajo de cada track hay una fila de botones:

| Botón | Para qué sirve |
|---|---|
| Círculo de color | Cambia el color del track (cada toque pasa al siguiente). |
| Lápiz | Abre **Editar Track GPX** (nombre, color, notas, visible y sentido). |
| Flecha hacia abajo | Descarga el mapa offline del corredor del track (capítulo *Mapas offline*). |
| Flecha hacia arriba | Comparte o guarda el track como archivo `.gpx`. |
| Gráfica | Abre el perfil de altitud. |
| Flechas opuestas | Invierte el sentido del track. Se pone naranja si está invertido. |
| Ojo | Muestra u oculta el track en el mapa. |
| Papelera | Elimina el track. |

> [!WARNING]
> La papelera de la lista **borra el track al momento, sin pedir confirmación**. Si quieres asegurarte, elimínalo desde la ficha del track, que sí pide confirmar.

## Seleccionar un track

Al seleccionar un track se cierra la lista y abajo aparece su tarjeta: nombre, distancia, desnivel y, mientras navegas, los kilómetros que te faltan.

![Track seleccionado: su tarjeta y el botón Iniciar ruta.](shots/07-track-seleccionado.png)

Desde la tarjeta puedes:

- Tocar el nombre para abrir la **ficha del track**.
- Pulsar el lápiz para editarlo y la flecha para compartirlo.
- **Perfil**: ver el perfil de altitud.
- **Parada**: añadir una parada intermedia en el recorrido.
- **✕ Quitar**: deseleccionar el track (sigue en la lista).

También puedes tocar directamente la línea de cualquier track del mapa para abrir su ficha.

## La ficha del track

![Ficha del track.](shots/08-ficha-track.png)

La ficha muestra **DISTANCIA**, **DESNIVEL** y **ALTITUD** (mínima y máxima), y tiene:

- **COLOR EN EL MAPA**: ocho colores para distinguir tus tracks.
- **Seguir track**: empieza a navegarlo (capítulo *Navegar un track*).
- **Perfil**: el perfil de altitud. El botón de la mira encuadra el track en el mapa.
- **Editar**, **Invertir** y **Ocultar** / **Mostrar**.
- **Offline**: descarga el mapa del corredor del track.
- **Compartir**: lo exporta como `.gpx`.
- **Eliminar**: el primer toque pregunta **¿Confirmar?**; el segundo lo borra.
- **Aviso si te sales del GPX**: activa o desactiva para este track el aviso de salida del recorrido.

## Editar un track

Pulsa **Editar** en la ficha o el lápiz en la lista.

![Editar Track GPX.](shots/09-editar-track.png)

1. Cambia el **Nombre del track** si quieres.
2. Elige el **COLOR**.
3. Escribe unas **Notas / descripción (opcional)**: por ejemplo, «Trialera rápida, fuente en km 22».
4. **Visible en mapa** / **Oculto en mapa** y **Sentido original** / **Sentido invertido** cambian con cada toque.
5. Pulsa **Guardar**.

Un track invertido se recorre del final al principio y su nombre lleva «(Inv)».

## Perfil de altitud

Pulsa **Perfil** en la tarjeta o en la ficha. Verás la gráfica de altitud con la altitud mínima, la máxima, el desnivel positivo y la distancia.

![Perfil de altitud del track.](shots/10-perfil-altitud.png)

Toca o arrastra el dedo sobre la gráfica: arriba verás el kilómetro y la altitud de ese punto, y el mapa se centra en él. **Soltar** quita la marca y **Cerrar** cierra el perfil.

![Al tocar la gráfica: kilómetro, altitud y el punto en el mapa.](shots/11-perfil-punto.png)

## Compartir o exportar un GPX

Pulsa **Compartir** en la ficha (o la flecha hacia arriba en la lista). Se abre el menú de compartir de Android con el archivo `.gpx`: mándalo por WhatsApp o correo, súbelo a Drive o guárdalo en el móvil.

![Compartir el track como archivo GPX.](shots/12-compartir-gpx.png)

# Navegar un track

## Empezar a navegar

1. Selecciona el track (desde **Tracks** o tocándolo en el mapa).
2. Pulsa **Iniciar ruta** en la barra inferior, o **Seguir track** en su ficha.

Si estás **lejos del principio del track** (más de 300 m), al pulsar **Seguir track** la app te pregunta cómo llegar hasta él:

![No estás en el track: elige cómo enlazar.](shots/13-dialogo-enlace.png)

| Opción | Qué hace |
|---|---|
| **🛣️ Enlace al inicio del track** | Calcula una ruta por carretera hasta el principio del track. |
| **📍 Enlace al punto más cercano** | Te lleva al punto del track que tienes más cerca y sigues desde ahí. |
| **🏁 Enlace al final del track** | Te lleva al final (útil si lo vas a hacer al revés). |
| **Iniciar ruta sin enlace** | Empieza a navegar sin ruta de aproximación. |
| **Cancelar** | No hace nada. |

Si pulsas **Iniciar ruta** estando a más de 250 m del track, la app no pregunta: calcula sola el enlace al punto más cercano y empieza.

![Navegando por el enlace: instrucciones de giro y tiempo hasta el track.](shots/14-navegando-enlace.png)

Mientras vas por el enlace, arriba verás la **VEL**ocidad, lo que **RESTAN** hasta el track, el **TIEMPO** aproximado y la siguiente indicación («A 770 m · En la rotonda, toma la 3ª salida…»). Al llegar al track, la app pasa sola a seguirlo: «Enlace completado · Siguiendo track…».

## Durante la navegación

![Navegando por el track, con la barra de progreso arriba.](shots/15-navegando.png)

- Arriba: **VEL** (km/h), **RESTAN** (km hasta el final del track) y **ALT** (altitud).
- El mapa te sigue. Cambia entre norte arriba y rumbo arriba con la brújula. Si mueves el mapa, pulsa **➤ Centrar** o espera 15 s y se centra solo.
- La tarjeta de abajo muestra los kilómetros que te faltan.
- En la barra inferior, **Parar** termina la navegación.

### Barra de progreso de la ruta [NOVEDAD]

Al navegar un track GPX, dentro de la barra de datos de arriba aparece el progreso:

- Los kilómetros hechos y los totales («20 / 100 km») y el porcentaje («20 %»).
- Una línea con el tramo hecho en naranja, un punto que eres tú y marcas de colores en los waypoints del track.
- Si te sales del track, el punto se queda quieto y se pone ámbar hasta que vuelves.

Solo cuenta el track, no el enlace por carretera hasta él. En **Ajustes → Ruta y navegación** puedes cambiar la línea por la silueta del perfil de altitud (**Barra con perfil de altitud**) o quitar la barra.

En el cuadro de la moto sale una línea fina arriba del todo y el recuadro superior izquierdo muestra «GPX - PROGRESO 20/100 KM - 20%».

### Pendiente que viene [NOVEDAD]

Si el track tiene altitudes, EnduLink te avisa de las rampas y bajadas fuertes antes de llegar: «⛰ Rampa 18 % en 200 m» o «Bajada 15 %…», en la barra de arriba y en la franja inferior central del TFT. El aviso salta a partir del 12 %; cámbialo en **Ajustes → Ruta y navegación → Avisar a partir de** (8, 10, 12, 15, 18 o 20 %).

Si añadiste paradas, la app las da por hechas al pasar a menos de 65 m («Parada completada»).

## Si te sales del track

Si te alejas del track más de la tolerancia (35 m de serie), salta un aviso naranja **TE HAS SALIDO DEL TRACK GPX**. Te dice a qué distancia estás y en qué dirección queda el punto más cercano del track, y dibuja en el mapa una línea recta hasta él. Si estás enviando el mapa a la moto, el aviso sale también en el TFT.

![Aviso de salida del track.](shots/16-fuera-de-track.png)

- **Enlace**: calcula una ruta por carretera hasta el punto más cercano del track.
- **Silenciar**: desactiva el aviso. Lo vuelves a activar en **Ajustes** o en el panel **Moto**.

El aviso desaparece solo cuando vuelves al track. Si tienes los **avisos por voz** activados, también te lo dice por el intercomunicador.

> [!TIP]
> Si en zonas con mala cobertura de GPS te salta el aviso sin motivo, sube la **Tolerancia fuera de track** a 50, 80 o 100 m en **Ajustes**.

Cuando navegas por una **ruta calculada** (un destino o un enlace) y te desvías más de 50 m, la app **recalcula** sola la ruta («Recalculando ruta...»).

## Parar

Pulsa **Parar** en la barra inferior. El track sigue seleccionado; para quitarlo pulsa **✕ Quitar** en su tarjeta.

# Tiempo, luz y viaje [NOVEDAD]

EnduLink te enseña el tiempo que hace donde estás, cuánta luz te queda y los datos de tu salida.

## Temperatura actual [NOVEDAD]

Arriba a la derecha del mapa sale la temperatura con un dibujo del tiempo (por ejemplo «☁️ 5°»). En el cuadro de la moto sale junto a la hora. Si el dato tiene más de 30 minutos (por ejemplo, porque no tienes cobertura), lo indica: «hace 40 min». Los datos son de Open-Meteo.

## Luz que queda [NOVEDAD]

Desde una hora antes de que se ponga el sol, EnduLink te avisa con un aviso breve («Queda 1 h de luz · Ocaso 18:12») y deja arriba una pastilla con el tiempo de luz que queda, por ejemplo «☀️ 51 min». La pastilla pasa poco a poco de blanco a ámbar. En el TFT sale «LUZ 51M».

![La luz que queda, junto a la temperatura.](shots/65-luz-restante.png)

La hora del ocaso se calcula con tu posición, **sin necesidad de Internet**. Puedes cambiar la antelación del aviso en **Ajustes → Tiempo, luz y modo noche → Antelación del aviso y del modo noche** (30 min, 45 min, 1 h, 1 h 30 o 2 h).

## Modo noche [NOVEDAD]

Al anochecer, el mapa del móvil y el del TFT se oscurecen **muy poco a poco**, casi sin que lo notes, hasta unos 30 minutos después del ocaso. Solo se oscurece el mapa de fondo: las rutas, tu flecha y los datos siguen igual de visibles. Al amanecer pasa al revés. Se desactiva en **Ajustes → Tiempo, luz y modo noche → Modo noche automático**.

![Mapa en modo noche, media hora después del ocaso.](shots/66-modo-noche.png)

## Aviso de lluvia [NOVEDAD]

Si va a llover pronto donde estás, sale una pastilla «🌧️ 40 min» (o «Lloviendo») y un aviso breve «Lluvia en ~40 min». Se desactiva en **Ajustes → Tiempo, luz y modo noche → Aviso de lluvia próxima**.

## Tiempo y viaje [NOVEDAD]

Toca la temperatura o la barra de datos de arriba para abrir la hoja **Tiempo y viaje**.

![Tiempo y viaje: el tiempo, la luz y el ordenador de viaje.](shots/16b-tiempo-viaje.png)

- **El tiempo**: temperatura, sensación térmica, viento y cuándo se actualizó el dato.
- **ORTO**, **OCASO** y **LUZ RESTANTE** (de noche pone «Noche»).
- **ORDENADOR DE VIAJE**: **PARCIAL** (km), **EN MOVIMIENTO** (tiempo rodando), **MEDIA** y **MÁXIMA** (km/h), **SUBIDA** y **BAJADA** (m), y desde cuándo cuenta.
- **Reiniciar parcial**: pone a cero el ordenador de viaje. Hay que pulsarlo **dos veces** para que no lo borres sin querer.

# Buscar sitios y crear rutas

## Buscar un destino

1. Toca el buscador de arriba (**Buscar pueblo, dirección...**).
2. Elige el **Tipo de camino al pulsar Ir** (ver la tabla de abajo).
3. Escribe un pueblo, una calle, un puerto o unas coordenadas.

![Buscar Destino.](shots/17-buscador.png)

Los resultados salen con su distancia desde tu posición. También aparecen tus waypoints y el inicio y el final de tus tracks, aunque no tengas cobertura.

![Resultados de la búsqueda con el tipo de camino Trail Fácil.](shots/18-resultados.png)

4. Toca el resultado que quieras. La app calcula la ruta y la dibuja en el mapa.

Los tipos de camino son:

| Tipo | Por dónde va |
|---|---|
| **Carretera** (Carretera Rápida) | Vías principales. La forma más rápida de enlazar. |
| **Curvas** (Carretera Curvas) | Evita autopistas y busca puertos y carreteras secundarias. |
| **Trail Fácil** (Trail / Pistas, nivel 1) | Pistas anchas y grava compacta, aptas para maxi-trail. |
| **Off-Road** (Off-Road Medio, nivel 2) | Caminos de tierra, pistas forestales y enlaces por monte. |
| **Enduro** (Enduro Técnico, nivel 3) | Senderos, trialeras y pistas técnicas estrechas. |

## La ruta al destino

![Ruta calculada al destino.](shots/19-destino.png)

La tarjeta del destino muestra el tiempo, la distancia y el desnivel. Desde ella puedes:

- Cambiar el **tipo de camino**: la ruta se vuelve a calcular.
- **Parada**: añadir una parada intermedia (búscala o márcala en el mapa). Las paradas salen numeradas y se quitan con su **✕**.
- **Guardar en Tracks**: guarda la ruta como un track más.
- Elegir una **alternativa**, si la hay.
- **Iniciar ruta** (barra inferior): empezar a navegar.

Para quitar el destino, pulsa la **✕** del buscador de arriba.

> [!NOTE]
> Para buscar sitios y calcular rutas hace falta Internet. Sin cobertura, la app traza una línea recta hasta el destino («Sin cobertura · Enlace directo offline»).

## Marcar un punto en el mapa

Mantén pulsado en el mapa. Aparece una chincheta con la dirección del sitio, sus coordenadas y la distancia.

![Chincheta tras una pulsación larga.](shots/20-chincheta.png)

- **Ir**: calcula la ruta hasta ahí con el tipo de camino elegido.
- **Guardar**: lo guarda como waypoint (capítulo *Waypoints*).
- **Parada**: si ya tienes un destino o un track, lo añade como parada.

Toca en una zona vacía del mapa para quitar la chincheta.

Otra forma: pulsa la **mira** naranja del buscador (o **Seleccionar ubicación en el mapa** dentro del buscador). Mueve el mapa hasta dejar el punto en el centro y pulsa **Confirmar punto**.

## Generador de rutas

Crea una ruta nueva por tipo de camino: de un punto a otro, o un **bucle** que sale y vuelve al mismo sitio.

Ábrelo desde **Tracks → Generar Ruta** o desde el buscador (**Generador de Rutas / Loop Circular**).

### Punto a punto

![Generador de Rutas, punto a punto.](shots/21-generador-a-b.png)

1. **Origen (Punto A)**: por defecto tu posición GPS. Puedes **Buscar** otro sitio o **Marcar en mapa**.
2. **Destino (Punto B)**: **Buscar** o **Marcar en mapa**.
3. Elige el **TIPO DE RUTA Y DIFICULTAD**.
4. Pulsa **Generar Ruta**.

### Circular (Loop)

![Generador de Rutas, circular.](shots/22-generador-loop.png)

1. Pulsa **Circular (Loop)**.
2. **Punto de Salida / Llegada**: por defecto tu posición.
3. **Distancia aproximada del Loop**: arrastra la barra (de 15 a 250 km) o elige 25, 50, 80, 120 o 180 km.
4. **Orientación del recorrido**: **Automático** o hacia el **Norte**, **Este**, **Sur** u **Oeste**.
5. Elige el tipo de ruta y pulsa **Generar Loop**.

![Bucle de 50 km por pistas generado, con otra alternativa.](shots/23-loop-generado.png)

La ruta generada se maneja como un destino: puedes navegarla, cambiar el tipo de camino, elegir otra alternativa o pulsar **Guardar en Tracks** para conservarla.

# Grabar tu ruta

Con **REC** grabas tu recorrido y lo guardas como un track más, que luego puedes compartir como GPX.

1. Pulsa **REC** en la barra inferior. Arriba aparece **REC EN VIVO** con los kilómetros, el desnivel y el tiempo.

![Grabando: REC EN VIVO.](shots/24-rec-en-vivo.png)

2. Rueda. Puedes navegar, mirar el mapa o bloquear el móvil: la grabación sigue.
3. Para terminar, vuelve a pulsar **REC**.

![Finalizar Grabación de Ruta.](shots/25-fin-grabacion.png)

4. Revisa el resumen, cambia el **Nombre del track** si quieres y pulsa:
   - **Guardar en Mis Rutas**: lo guarda en **Tracks** y lo selecciona.
   - **Descartar**: lo tira.
   - **Continuar**: sigue grabando.

Para sacarlo del móvil como archivo, usa **Compartir** en su ficha (capítulo *Tracks GPX*).

> [!TIP]
> Para marcar cancelas, fuentes o pasos difíciles mientras grabas, usa el **pin rápido** (capítulo *Waypoints*): guarda el punto en tu posición con un solo toque.

# Waypoints

Un **waypoint** es un punto guardado: una cancela, una fuente, un paso difícil, una gasolinera… Salen en el mapa con su icono y en el buscador, aunque no tengas cobertura.

## Marcar en tu posición (pin rápido)

Pulsa el **pin azul** de la columna de la derecha.

![Puntos y Marcadores.](shots/26-pin-rapido.png)

Con un toque guardas un punto **en tu posición actual**:

- **Cancela / Valla**
- **Paso Difícil**
- **Fuente / Agua**
- **Peligro / Cortado** (se guarda con el nombre «Peligro en Pista»)

O escribe un **Nombre personalizado** y pulsa **Guardar Marcador**.

## Guardar cualquier punto del mapa

1. Mantén pulsado el punto en el mapa y pulsa **Guardar** en la chincheta.
2. Elige el **TIPO DE WAYPOINT**: Cancela, Paso Difícil, Agua / Fuente, Peligro, Gasolina, Mirador o Punto General. Desliza la fila para ver todos.
3. Escribe el **NOMBRE DEL PUNTO**.
4. Pulsa **✓ Guardar Waypoint**.

![Guardar Waypoint: tipo Mirador y nombre.](shots/27-guardar-waypoint.png)

## Mis Waypoints

Abre el pin rápido y pulsa **Ver y administrar todos los Waypoints**.

![Mis Waypoints.](shots/28-mis-waypoints.png)

- **Filtrar waypoints...** busca por nombre; los botones de arriba filtran por tipo.
- **Ver** centra el mapa en el punto.
- **Ir** calcula la ruta hasta él.
- El lápiz lo edita y la papelera lo borra (sin confirmación).
- **➕ Nuevo** crea uno en tu posición.

## La ficha del waypoint

Toca un waypoint en el mapa para ver sus coordenadas y la distancia a la que está.

![Ficha del waypoint.](shots/29-ficha-waypoint.png)

- **Ir a este punto**: calcula la ruta hasta él.
- **Añadir Parada**: lo añade como parada de la ruta actual.
- **Editar** y **Eliminar**.

# Mapas offline

Descarga los mapas antes de salir y podrás navegar **sin cobertura o en modo avión**, sin gastar datos. Hay dos formas: descargar una **zona** entera o solo el **corredor de un track**.

## Descargar una zona

1. Pulsa el botón **Mapas offline** (arriba, la flecha hacia abajo).
2. En **Descargar zonas**, elige la **Cartografía a descargar**: OsmAnd HD, Trail OSM, IGN Topo, Esri Street, Satélite Puro o Sat + Calles.
3. Elige el **Nivel de zoom máximo**: **Auto** usa el habitual de cada región; de **Z11** a **Z16** das más detalle a cambio de más espacio.
4. Busca la zona por categoría (**Comunidades**, **Países**, **Zonas Trail** o **Todas**) o escribe su nombre.
5. Pulsa **Descargar**. Cada zona muestra antes cuántos MB ocupará.

![Mapas Offline: cartografía, zoom y zonas.](shots/34-offline-zonas.png)

![Zonas Trail: Pirineos, Picos de Europa, Sistema Central, Cazorla…](shots/35-offline-zonas-trail.png)

Mientras descarga verás el avance («N / M teselas») y un botón **Cancelar**. Una zona ya descargada muestra **Actualizar** y una papelera.

## Descargar el corredor de un track

Para una salida concreta no hace falta bajar una comunidad entera. En la ficha del track pulsa **Offline** (o la flecha hacia abajo en la lista de tracks). La app descarga solo una franja alrededor del recorrido, con detalle hasta Z16, en la capa que estés usando (si no se puede descargar, usa OsmAnd). Al terminar avisa: «Mapa offline del track listo».

## Lo que tienes descargado

La pestaña **Descargados** muestra el espacio usado por cada capa. La papelera borra una capa y **Vaciar todo** lo borra todo.

![Descargados: espacio usado por capa.](shots/36-offline-descargados.png)

> [!IMPORTANT]
> Descarga los mapas **en la misma capa que vas a usar** en ruta y con Wi-Fi. Comprueba que tienes espacio: una comunidad entera puede ocupar más de 100 MB.

# Pantalla de la moto

EnduLink envía el mapa por Wi-Fi a la pantalla TFT de las motos con **EasyConn / Carbit Ride**. El móvil se conecta al Wi-Fi que crea el cuadro de la moto y le manda el mapa como vídeo. Tus datos móviles (4G/5G) siguen funcionando a la vez.

Ábrelo con **Moto** (abajo a la derecha).

![Enviar a Pantalla de Moto.](shots/37-moto.png)

## Vincular la moto (solo la primera vez)

El cuadro de la moto muestra un **código QR** con los datos de su Wi-Fi (en la opción de conexión con el móvil de EasyConn / Carbit Ride).

1. En el panel **Moto**, baja hasta **RED WI-FI DE LA PANTALLA**.
2. Pulsa **Escanear QR Wi-Fi de la pantalla** y apunta la cámara al QR del cuadro. Si hay poca luz, pulsa **Linterna**.

![Escanear QR Moto (en el emulador se ve la cámara virtual).](shots/40a-moto-escaner.png)

   Si no puedes escanearlo, pulsa **Introducir o pegar texto del QR manualmente** y pega el enlace del QR (empieza por `http://www.carbit.com.cn/…`) o escribe el código de cuenta (por ejemplo, HJ-064441). Después pulsa **Guardar QR**.

![Código QR de la Pantalla, introducido a mano.](shots/40-moto-qr-manual.png)

3. Según tu versión de Android, puede que te pregunte si permites que EnduLink sugiera redes Wi-Fi. Pulsa **Permitir**.
4. Android te ofrece guardar la red de la moto. Pulsa **Guardar**: así el móvil se conectará solo cada vez que des el contacto.

![Guardar la red Wi-Fi de la moto.](shots/42-moto-guardar-red.png)

La red queda guardada en EnduLink con su nombre (**SSID**), su clave, el modelo y el número de serie.

![Red Wi-Fi de la moto guardada.](shots/43-moto-wifi-guardada.png)

| Botón | Para qué sirve |
|---|---|
| **Conectar Wi-Fi** | Intenta conectar el móvil a la red de la moto. |
| **Copiar clave** | Copia la contraseña por si tienes que conectarte a mano. |
| **Ajustes Wi-Fi** | Abre los ajustes de Wi-Fi del móvil. |
| **Borrar** | Olvida la moto guardada. |
| Icono QR | Escanea otro QR (por ejemplo, de otra moto). |

> [!TIP]
> Si el móvil no se conecta solo la primera vez, pulsa **Copiar clave**, abre **Ajustes Wi-Fi**, elige la red de la moto y pega la clave. A partir de ahí se conectará solo.

## Enviar el mapa

1. Da el contacto a la moto.
2. Pulsa **📡 Conectar y enviar mapa**. Al guardar el QR, la app ya se pone a buscar sola.
3. En cuanto el móvil está en el Wi-Fi de la moto, el mapa sale en el cuadro.

![Buscando la pantalla de la moto.](shots/44-moto-buscando.png)

El **ESTADO DE TRANSMISIÓN** te dice qué está pasando:

| Estado | Qué significa |
|---|---|
| **Sin conectar** | No se está enviando nada. |
| **Buscando pantalla Wi-Fi...** | Busca el cuadro de forma activa durante 3 minutos. |
| **En espera del Wi-Fi de la moto** | Pasados los 3 minutos, espera en reposo para ahorrar batería. En cuanto el móvil se conecte al Wi-Fi de la moto, el mapa saldrá solo. |
| **Pantalla detectada · Negociando** | Ha encontrado el cuadro y se está conectando. |
| **Enviando mapa a la moto** | El mapa se ve en el TFT. Arriba verás los FPS y los kbps. |

El icono de la moto en la barra inferior cambia de color con el estado (amarillo buscando, azul negociando, verde enviando) y el botón pasa a llamarse **En moto**.

Para dejar de enviar, pulsa **⏹️ Detener envío a la moto**. Si apagas la moto, el envío se para solo y vuelve a empezar cuando el móvil recupera el Wi-Fi.

> [!NOTE]
> El mapa de la moto va **siempre centrado en tu GPS**, aunque muevas el mapa del móvil. Puedes bloquear el móvil y guardarlo: el envío sigue en segundo plano.

## Ajustes de la pantalla de la moto

Son independientes de los del móvil. La **Vista previa TFT** te enseña en directo cómo queda.

- **Zoom en moto**: con **−** y **+**.
- **Orientación en moto**: **🧭 Norte** o **▲ Rumbo** (de serie, rumbo arriba).
- **Tamaño texto/mapa**: **Peq**, **Med** o **Grd**.
- **Bitrate vídeo H.264**: **Auto**, 2, 3 o 5 Mbps. Si la imagen va a saltos, baja el bitrate.
- **Mapa en la moto**: la misma capa que el móvil u otra distinta (por ejemplo, satélite en el móvil y carreteras en la moto).

### Auto-Zoom por velocidad

Activa **Auto-Zoom dinámico por velocidad** y la moto acerca o aleja el mapa según lo rápido que vayas. Al activarlo aparecen tres tramos que puedes ajustar con **−** y **+** (velocidad y zoom):

| Tramo | De serie |
|---|---|
| **Lento / Trialera** | Por debajo de 30 km/h, zoom Z17 (mucho detalle). |
| **Medio / Pista** | Por debajo de 75 km/h, zoom Z15. |
| **Rápido / Ctra** | A partir de 75 km/h, zoom Z13 (ves más lejos). |

![Auto-Zoom por velocidad y compañeros en el TFT.](shots/38-moto-autozoom.png)

### Compañeros y avisos en el TFT

- **COMPAÑEROS DE GRUPO EN PANTALLA TFT**: si vas en grupo, decide si ver a los compañeros en el cuadro, sus nombres, el radar en los bordes (flecha e iniciales cuando están fuera de la pantalla), el contador **GRP** y el banner de alertas (SOS, avería).
- **AVISOS Y NOTIFICACIONES EN PANTALLA TFT**: los avisos del grupo y de la app salen unos segundos en el cuadro. Elige cuánto duran (4, 6 o 10 s) y pulsa **Probar en TFT** para ver un ejemplo.
- **Advertencia si te sales del GPX**: el aviso de salida del track también en la moto.

![Avisos en el TFT y red Wi-Fi de la pantalla.](shots/39-moto-tft.png)

> [!NOTE]
> En Android, el TFT muestra los avisos del grupo y de EnduLink. Las notificaciones de otras apps (como WhatsApp) no se reenvían al cuadro. Las llamadas sí se avisan (ver más abajo).

### Lo nuevo en el cuadro de la moto [NOVEDAD]

- La **temperatura**, junto a la hora.
- La **luz que queda** al final del día («LUZ 58M») y el mapa en **modo noche**.
- El **progreso del track**: línea fina arriba y «GPX - PROGRESO 20/100 KM - 20%» en el recuadro superior izquierdo.
- La **pendiente que viene**, en la franja inferior central.
- La alarma de **caída**: «¿CAIDA? TOCA LA PANTALLA PARA CANCELAR».

### Llamadas y batería en el TFT [NOVEDAD]

Con el permiso de llamadas concedido, el cuadro de la moto te avisa:

- **LLAMADA ENTRANTE**: aviso verde que se queda mientras suena el teléfono.
- **LLAMADA PERDIDA**: unos segundos, si no contestas.
- **En llamada 02:15**: mientras hablas.
- **Batería baja** del móvil, al bajar del 20 % y del 10 %.

![Llamada entrante: arriba el aviso de Android y, en la vista previa del TFT, la franja verde de la llamada.](shots/44b-moto-llamada.png)

En esta versión no sale el nombre de quien llama (haría falta el acceso a las notificaciones, que la app no activa). Cada aviso se activa o desactiva en **Ajustes → Llamadas y batería en el TFT**. Si no diste el permiso al abrir la app, pulsa ahí **Dar permiso para detectar llamadas**.

![Ajustes de llamadas y batería en el TFT.](shots/59-ajustes-llamadas.png)

### Dato del recuadro inferior derecho [NOVEDAD]

Elige qué sale en la esquina inferior derecha del cuadro en **Ajustes → Ruta y navegación → Dato del recuadro inferior derecho del TFT**: **Altitud**, **Km parcial**, **Velocidad media**, **Luz restante** o **Temperatura**.

### Botones del manillar [NOVEDAD]

Puedes controlar EnduLink con los botones de la moto (o tocando su pantalla), sin tocar el móvil. Se configura en **Ajustes → Botones del manillar**, con la pantalla de la moto conectada:

1. Activa **Control con los botones**.
2. En la acción que quieras, pulsa **Corta** o **Larga** y, a continuación, pulsa el botón de la moto (pulsación corta o larga). EnduLink lo aprende.
3. La **✕** borra una asignación.

Acciones disponibles: **Acercar zoom**, **Alejar zoom**, **Auto-zoom sí/no**, **Marcar punto aquí**, **Recentrar mapa**, **Cambiar dato del TFT**, **Cancelar alarma de caída** y **Empezar/parar REC**. Con **Confirmación en el TFT** activada, el cuadro confirma cada pulsación («ZOOM 16», «PUNTO MARCADO»…). Abajo verás la **última pulsación recibida de la moto**, útil para comprobar que llegan.

![Botones del manillar.](shots/63-ajustes-manillar.png)

> [!TIP]
> Cualquier pulsación de un botón de la moto cancela también la alarma de caída.

### El registro

**📄 Registro** (arriba a la derecha) muestra paso a paso lo que hace la conexión. Si algo no funciona, este registro ayuda a saber dónde se queda.

![Registro de Transmisión.](shots/45-moto-registro.png)

La opción **Aceptar conexión de simulador en red local** sirve para probar la app con un simulador de pantalla en un ordenador. Puedes dejarla como está.

# Rutas en grupo

Con **Grupo** ves en el mapa (y en el TFT) a tus compañeros de ruta en tiempo real, les mandas avisos rápidos y compartís el track. Funciona por Internet (4G/5G, sin límite de distancia) y también sin cobertura, por un Wi-Fi común o un punto de acceso. Las comunicaciones van cifradas.

## Tu perfil

Pulsa **Grupo** en la barra inferior.

1. En **TU PERFIL EN EL GRUPO**, escribe tu nombre o mote.
2. Elige un color. Es el de tu marcador en el mapa de los demás.
3. Pulsa **Guardar**.

![Grupo en Ruta, sin grupo.](shots/46-grupo-sin-grupo.png)

## Crear un grupo

Pulsa **Crear grupo nuevo**. La app crea una sala con un **CÓDIGO DE SALA** de seis letras (por ejemplo, WDT-BYF) y te dice cómo está conectada (**4G/5G**, **Wi-Fi Local** o las dos).

![Grupo Activo: código de sala, avisos rápidos y compañeros.](shots/47-grupo-creado.png)

Para que se unan tus compañeros:

- **Copiar**: copia el código para mandarlo.
- **Invitar**: abre el menú de compartir con un mensaje de invitación y el código.
- **Ver QR**: enseña un QR que tus compañeros escanean desde su EnduLink.

![QR de invitación al grupo.](shots/48-grupo-qr.png)

> [!NOTE]
> Si nadie se une en 3 minutos, el grupo se cierra solo («Auto-cierre en m:ss si continúas solo»).

## Unirte a un grupo

En **CREAR O UNIRSE A UN GRUPO**:

- Escribe el código que te han pasado (por ejemplo, K7M-9P2) y pulsa **Unirse al grupo**.
- O pulsa el icono QR y escanea el QR del móvil de tu compañero.
- O abre el enlace de invitación que te han mandado: EnduLink se abre con **Invitación recibida**; pulsa **Unirse**.

Si ya estuviste en un grupo, **Reconectar al último grupo** te vuelve a meter.

## Durante la ruta

- **MI AVISO RÁPIDO (MÓVIL + TFT)**: pulsa **En ruta**, **Esperad**, **Avería** o **SOS**. Tus compañeros lo ven en el móvil y en su TFT. También puedes escribir un mensaje corto («pinchazo», «paramos») y pulsar **Enviar**.
- **TRACK / DIRECCIÓN DEL GRUPO**: cuando cargas un track o pones un destino, se comparte solo con el grupo. Los demás verán un aviso con **Cargar** o **Ir ahí**.
- **COMPAÑEROS**: la lista de pilotos con su distancia, velocidad y conexión. **Ver** lo centra en el mapa e **Ir** calcula la ruta hasta él.
- **Ver todos** (arriba a la derecha): encuadra a todo el grupo en el mapa.

Toca a un compañero en el mapa para ver su ficha: distancia, velocidad, altitud y batería, con **Ir hasta aquí**, **Centrar**, **➕ Añadir parada** y **📌 Guardar punto**.

Si un compañero manda **SOS**, **Avería** o **Esperadme**, te sale un aviso arriba con **Ver** e **Ir**.

## Batería y conexión

![Compañeros en el TFT y opciones de batería y conexión.](shots/49-grupo-tft-bateria.png)

- **Modo Ahorro Batería**: envía tu posición cada 10 s en marcha y cada 45 s parado, en lugar de cada 4 s y 25 s. Actívalo en salidas largas.
- **Online 4G/5G (Alcance ilimitado)**: por Internet, a cualquier distancia. Funciona a la vez que envías el mapa a la moto.
- **Offline sin Internet (Wi-Fi Local / Hotspot)**: sin cobertura, si todos estáis en el mismo Wi-Fi o en el punto de acceso de uno de los móviles. No funciona mientras envías el mapa al TFT.
- **Servidor MQTT WSS personalizado (opcional)**: solo si tu grupo usa un servidor propio. Déjalo vacío.

## Salir del grupo

Baja hasta el final y pulsa **Salir del grupo**.

![Salir del grupo.](shots/50-grupo-salir.png)

# Avisos por voz [NOVEDAD]

EnduLink puede decirte los avisos en voz alta por el **intercomunicador del casco**, para que no tengas que mirar la pantalla. Sin intercomunicador ni auriculares conectados no suenan.

Actívalo en **Ajustes → Avisos por voz**. Al activar el interruptor general se activan todos los tipos de aviso, y puedes quitar los que no quieras:

- Te sales del track y vuelves a él.
- Giros.
- Pendiente que viene.
- Luz que queda y lluvia.
- Grupo: SOS, avería y mensajes.
- Cuenta atrás de la alarma de caída.
- Batería baja.
- Conexión con la pantalla de la moto.

![Avisos por voz activados.](shots/60-ajustes-voz.png)

![Repetición, pitido, velocidad y volumen de la voz.](shots/60b-ajustes-voz.png)

También puedes elegir:

- **Repetición**: cada cuántos minutos se repite un aviso que sigue vigente (1, 2, 3, 5 o 10) y cuántas veces como máximo (No, 1, 2, 3, 5 o 10).
- **Pitido** antes de cada aviso.
- **Velocidad** de la voz (lenta, normal o rápida) y su **volumen**.
- **Probar voz**, para oír cómo suena.

Mientras suena un aviso, la música se pausa.

# Detección de caída [NOVEDAD]

Si EnduLink detecta un golpe fuerte, seguido de un frenazo y de unos segundos sin moverte, entiende que te has caído:

1. El móvil muestra una pantalla roja **¿TE HAS CAÍDO?** con una cuenta atrás y el botón **ESTOY BIEN**. En el cuadro de la moto sale «¿CAIDA? TOCA LA PANTALLA PARA CANCELAR».
2. Si estás bien, pulsa **ESTOY BIEN**, toca la pantalla de la moto o pulsa cualquier botón del manillar.
3. Si nadie la cancela, EnduLink pone tu estado en **SOS** en el grupo («Posible caída») y manda un **SMS** a tu contacto con el enlace de tu ubicación. En Android el SMS se envía solo (con el permiso de SMS).

![La alarma de caída (aquí con «Probar la alarma», que no envía nada).](shots/62-caida-alarma.png)

Viene **desactivada**. Se configura en **Ajustes → Detección de caída**:

![Detección de caída activada.](shots/61-ajustes-caida.png)

![Contacto, cuenta atrás y prueba de la alarma.](shots/61b-ajustes-caida.png)

- **Detección de caída**: el interruptor general.
- **Modo prueba**: recomendado al principio. Solo apunta en el registro lo que habría detectado, sin alarma ni avisos, para que compruebes que no salta en tu forma de conducir.
- **Sensibilidad**: Baja, Media o Alta.
- **Cuenta atrás**: 30, 45, 60 o 90 segundos.
- **Avisar al grupo** y **SMS al contacto**, con el **nombre** y el **teléfono** de tu contacto.
- **Probar la alarma (no envía nada)**: para ver cómo es la alarma.

> [!IMPORTANT]
> Solo funciona mientras navegas, grabas, estás en un grupo o conectado a la moto. Ayuda, pero **no es un sistema de emergencia certificado**: no confíes solo en él.

# Ajustes

Pulsa el **engranaje** (arriba a la derecha). **Restablecer** devuelve todos los ajustes a como venían.

## Pantalla y legibilidad

La **VISTA PREVIA EN VIVO** de arriba te enseña cómo quedan los cambios.

![Ajustes: vista previa y legibilidad.](shots/51-ajustes.png)

- **Tamaño de fuente en pantalla**: agranda velocidad, kilómetros, avisos y nombres en el móvil (de 90 % a 180 %; **Normal**, **Grande**, **Muy grd.** o **XL**).
- **Tamaño de datos en pantalla TFT (Moto)**: lo mismo en el cuadro de la moto (**Normal 1.0x**, **Grande 1.2x**, **Extra 1.4x**).
- **Mostrar nombres de waypoints**: desactívalo si un track tiene muchos puntos y solo quieres ver las chinchetas.
- **Telemetría siempre visible**: muestra velocidad y altitud arriba aunque no estés navegando.
- **Mantener pantalla encendida**: **No**, **En ruta / REC** o **Siempre**. Útil si llevas el móvil en el soporte del manillar.

## Mapa y navegación GPX

![Ajustes: mapa, navegación y botones.](shots/52-ajustes-mapa.png)

- **Grosor de la línea del track GPX**: **Fino**, **Normal** o **Grueso** (mejor a pleno sol).
- **Flechas de sentido en el track**: dibuja flechas blancas con la dirección de avance.
- **Aviso de salida de track GPX**: activa o desactiva el aviso en el móvil y en el TFT.
- **Tolerancia fuera de track**: a qué distancia salta el aviso (35, 50, 80 o 100 m).

## Botones en pantalla (HUD)

Decide qué botones salen y dónde: a la **Izquierda**, a la **Derecha**, en la barra de **Abajo** u **Oculto**.

![Plantillas y posición de cada botón.](shots/53-ajustes-botones.png)

- **Plantillas predeterminadas**: **Equilibrado** (la de serie), **Barra Minimalista**, **Barra Completa** o **Controles a la Izquierda**.
- **Posición individual por botón**: coloca uno a uno Grabación REC, Tracks, Crear Ruta, Marcador Rápido, Lista de Puntos, Grupo en Vivo, Pantalla Moto, Reportar Bug, Brújula, Zoom y el **Botón Centrar (al perder el centrado)** [NOVEDAD], que decide en qué lado sale el botón **➤ Centrar**.

![Resto de botones, mapas offline y soporte.](shots/54-ajustes-botones-2.png)

> [!TIP]
> Con guantes es más cómodo tener los botones que más usas en la barra de abajo. La plantilla **Barra Completa** pone ahí también **Crear Ruta** y **Puntos**.

## Las tarjetas nuevas [NOVEDAD]

Entre *Mapas offline* y *Soporte y reportes* hay ocho tarjetas nuevas, marcadas **· NUEVO**:

| Tarjeta | Qué tiene | Capítulo |
|---|---|---|
| **NOVEDADES** | **Ver novedades**: lo que trae cada versión. | *Antes de empezar* |
| **TIEMPO, LUZ Y MODO NOCHE** | Temperatura, aviso de lluvia, aviso de luz, antelación del aviso y modo noche automático. | *Tiempo, luz y viaje* |
| **RUTA Y NAVEGACIÓN** | Barra de progreso (y con perfil de altitud), pendiente que viene, recentrado automático y dato del recuadro del TFT. | *Navegar un track* y *Pantalla de la moto* |
| **LLAMADAS Y BATERÍA EN EL TFT** | Llamada mientras suena, perdidas, tiempo de llamada y batería baja. | *Pantalla de la moto* |
| **AVISOS POR VOZ** | Avisos hablados por el intercomunicador. | *Avisos por voz* |
| **DETECCIÓN DE CAÍDA** | Alarma tras una caída, aviso al grupo y SMS. | *Detección de caída* |
| **BOTONES DEL MANILLAR** | Asignar acciones a los botones de la moto. | *Pantalla de la moto* |
| **REGISTROS Y DIAGNÓSTICO** | Registro de ruta y envíos opcionales. | Aquí debajo |

![Novedades y Tiempo, luz y modo noche.](shots/57-ajustes-novedades-tiempo.png)

![Ruta y navegación.](shots/58-ajustes-ruta.png)

## Registros y diagnóstico [NOVEDAD]

![Registros y diagnóstico.](shots/64-ajustes-registros.png)

- **Registro de ruta** (activado): guarda **solo en tu móvil** lo que pasa en la ruta: conexión con el TFT, GPS, batería, botones de la moto, avisos y caídas en modo prueba. Sirve para averiguar un fallo. **Exportar registro** lo comparte (por ejemplo, para mandarlo con un reporte) y **Borrar** lo vacía.
- **Enviar resumen anónimo de uso** (desactivado): al acabar cada ruta envía duración, km, cortes del TFT, batería y funciones usadas, **sin tu posición ni tu recorrido**.
- **Enviar cierres inesperados** (desactivado): si la app se cierra sola, envía el detalle técnico la próxima vez que la abras.
- **Destino de los reportes de fallos**: déjalo vacío para usar el de serie. Solo sirve si quieres recibir los reportes en tu propio GitHub con tu script.

## Mapas offline, soporte y versión

- **Gestionar mapas descargados → Abrir**: abre **Mapas Offline**.
- **Reportar bug o sugerir mejora → Abrir**: abre el formulario de reportes (ver más abajo).
- **ACTUALIZACIONES Y VERSIÓN**: la versión instalada y si hay una nueva.

![Actualizaciones y versión.](shots/55-ajustes-version.png)

Si hay una versión nueva verás **Nueva versión disponible** y el botón **Descargar e Instalar APK**: la app la descarga y abre el instalador. Si estás al día, verás **Estás al día**. **Buscar actualizaciones** vuelve a comprobarlo. Lo que trae cada versión está en **Ajustes → Novedades**.

## Reportar un fallo o proponer una mejora

Pulsa el **bicho** de la columna de la derecha o **Reportar bug o sugerir mejora** en Ajustes.

![Reportar Bug o Mejora.](shots/56-reportar-bug.png)

1. Elige la **CATEGORÍA**: Fallo / Error, Idea / Mejora, Pantalla Moto (TFT), Rutas, GPX o Mapas, o Grupo en Vivo.
2. Escribe un **Resumen corto** (opcional) y **Describe el problema o mejora**: qué pasó y cómo repetirlo.
3. Si quieres respuesta, deja **Tu email o alias**.
4. **Marcar punto del fallo en el mapa** sirve si el problema es de un sitio concreto.
5. Deja activados **Incluir estado actual del mapa** y **Adjuntar diagnóstico y logs TFT**: ayudan mucho a encontrar el fallo. **Ver qué datos técnicos se adjuntan** te enseña qué se envía.
6. Pulsa **Enviar reporte**.

El reporte llega a los desarrolladores en GitHub. Si no tienes cobertura, se guarda y se envía solo cuando vuelvas a tener Internet. Si la app se cerró de forma inesperada, el formulario te ofrece adjuntar el registro del cierre.

# Problemas frecuentes

## El mapa no me sigue

Has movido el mapa con el dedo. Pulsa el botón azul **➤ Centrar** de abajo. Si estás navegando, se centra solo a los 15 segundos.

## No suenan los avisos por voz

Necesitas un intercomunicador o unos auriculares conectados al móvil. Comprueba también que están activados en **Ajustes → Avisos por voz** y pulsa **Probar voz**.

## No tengo posición o va con retraso

Comprueba que EnduLink tiene permiso de **ubicación precisa** (Ajustes del móvil → Aplicaciones → EnduLink → Permisos). Al aire libre, el GPS tarda unos segundos en fijar la posición.

## Me salta el aviso de salida del track sin haberme salido

Sube la **Tolerancia fuera de track** en Ajustes (50, 80 o 100 m). En barrancos y bosques cerrados el GPS pierde precisión.

## No veo el mapa sin cobertura

Solo se ven sin Internet las zonas que hayas descargado, y en la capa en la que las descargaste. La capa **Carreteras (Vial HD)** no se puede descargar: cambia a OsmAnd, Trail OSM, IGN u otra.

## La moto no muestra el mapa

1. Comprueba que el móvil está conectado al **Wi-Fi de la moto** (en el panel **Moto** verás la IP y la puerta de enlace; si sale «Conecta el Wi-Fi del teléfono a la red de la pantalla antes de enviar», no lo está).
2. Si no se conecta solo: **Copiar clave** → **Ajustes Wi-Fi** → elige la red de la moto y pega la clave.
3. Pulsa **📡 Conectar y enviar mapa**. Si pasan los 3 minutos de búsqueda, la app espera en reposo: en cuanto haya Wi-Fi, saldrá sola.
4. Si sigue sin salir, mira el **📄 Registro** y manda un reporte desde la app con la categoría **Pantalla Moto (TFT)**.

## La imagen en la moto va a saltos

Baja el **Bitrate vídeo H.264** a 2 Mbps en el panel **Moto**.

## La batería dura poco

- En grupo, activa el **Modo Ahorro Batería**.
- Pon **Mantener pantalla encendida** en **No** si el móvil va en el bolsillo.
- Mientras navegas, grabas, envías a la moto o estás en un grupo, el GPS trabaja a plena potencia: lleva el móvil cargando en la moto si puedes.
- El cuadro de la moto te avisa cuando la batería del móvil baja del 20 % y del 10 %.

## He borrado un track sin querer

La papelera de la lista de tracks no pide confirmación y no hay papelera de reciclaje. Vuelve a importar el GPX desde donde lo tuvieras (Descargas, WhatsApp, Drive…).
