# Primeros pasos

**EnduLink** es una app para seguir tracks GPX por pistas y llevar el mapa en la **pantalla TFT de la moto** (cuadros **EasyConn / Carbit Ride**), con el móvil guardado en el bolsillo. Esta guía cuenta lo básico. Para todo lo demás, consulta el *Manual completo de EnduLink*. Lo nuevo de la versión 0.5.0 va marcado [NOVEDAD].

## Instalar

1. Desde el móvil, descarga **androidApp-release.apk** de la última versión en `github.com/laita-dev/EnduLink/releases`.
2. Ábrelo y pulsa **Instalar** (si Android lo pide, permite instalar aplicaciones desconocidas).
3. Al abrirla, permite la **ubicación precisa**, las **notificaciones** y, si quieres ver las llamadas en la moto, las **llamadas** [NOVEDAD].

La app se actualiza después desde **Ajustes**. La primera vez que abres una versión nueva te enseña sus **Novedades** [NOVEDAD].

## La pantalla principal

![Barra superior, temperatura, botones de la derecha y barra inferior.](../usuario/shots/01-pantalla-principal.png)

![Al mover el mapa aparece el botón Centrar.](../usuario/shots/02c-boton-centrar.png)

- **Arriba**: el buscador, y los botones de **Capas** (tipo de mapa), **Mapas offline** y **Ajustes**.
- **Temperatura** [NOVEDAD]: arriba a la derecha. Tócala para ver el tiempo, la luz que queda y tu **ordenador de viaje** (km, media, máxima, desnivel).
- **A la derecha**: brújula (norte o rumbo arriba), zoom, pin rápido para marcar fuentes o cancelas, y reportar un fallo.
- **Abajo**: **REC** (grabar), **Tracks**, **Grupo** y **Moto**.
- **➤ Centrar** [NOVEDAD]: si mueves el mapa con el dedo, este botón azul lo vuelve a centrar en ti. Navegando se centra solo a los 15 s.
- Mantén pulsado en el mapa para marcar un punto: podrás ir hasta él o guardarlo.

# Seguir un track

## Cargar un GPX

1. Pulsa **Tracks** y luego **Importar GPX**.
2. Elige el archivo `.gpx` (normalmente en **Descargas**).

También puedes abrirlo desde WhatsApp, Drive o el gestor de archivos con **Compartir** o **Abrir con → EnduLink**.

![La lista de tracks.](../usuario/shots/06-tracks-lista.png)

![Track seleccionado: pulsa Iniciar ruta.](../usuario/shots/07-track-seleccionado.png)

Toca un track para seleccionarlo. Tocando su nombre se abre su **ficha**: color, **Invertir**, perfil de altitud, **Offline** (descargar el mapa del recorrido) y **Compartir**.

> [!WARNING]
> La papelera de la lista de tracks borra al momento, sin preguntar.

## Navegar

1. Con el track seleccionado, pulsa **Iniciar ruta**.
2. Si estás lejos del track, EnduLink calcula solo un enlace por carretera hasta él y luego sigue el track.
3. Arriba verás la velocidad, los km que faltan, la altitud y la **barra de progreso** [NOVEDAD] con los km hechos y el porcentaje. Si el track tiene altitudes, te avisa de las **rampas fuertes** antes de llegar [NOVEDAD].
4. Si te sales del track, salta **TE HAS SALIDO DEL TRACK GPX** con la distancia y la dirección para volver. **Enlace** calcula cómo regresar.
5. **Parar** termina la navegación.

![Navegando, con la barra de progreso arriba.](../usuario/shots/15-navegando.png)

![Aviso al salirte del track.](../usuario/shots/16-fuera-de-track.png)

# Antes de salir y en ruta

## Ir a un sitio

Toca el buscador, elige el **tipo de camino** (**Carretera**, **Curvas**, **Trail Fácil**, **Off-Road** o **Enduro**), escribe el sitio y tócalo en la lista. Pulsa **Iniciar ruta**. Con **Tracks → Generar Ruta** también puedes crear un **bucle** de los kilómetros que quieras.

## Mapas sin cobertura

Pulsa el botón de **Mapas offline** (la flecha hacia abajo) y descarga tu comunidad o una zona trail. Para una salida concreta, basta con **Offline** en la ficha del track. Descárgalos con Wi-Fi y en la capa que vayas a usar: la capa **Carreteras** no se puede descargar.

## Grabar tu ruta

Pulsa **REC** para empezar a grabar. Vuelve a pulsarlo para terminar y elige **Guardar en Mis Rutas**. Para compartirla como GPX, usa **Compartir** en su ficha. Con el **pin azul** de la derecha marcas en tu posición una cancela, un paso difícil, una fuente o un peligro con un solo toque.

## Luz y tiempo [NOVEDAD]

Una hora antes de que se ponga el sol, EnduLink te avisa y enseña la luz que queda («☀️ 51 min»). Al anochecer, el mapa se oscurece poco a poco (**modo noche**). Si va a llover pronto, también te avisa.

# La moto y el grupo

## Llevar el mapa en la moto

1. Pulsa **Moto** (abajo a la derecha).
2. En **RED WI-FI DE LA PANTALLA**, pulsa **Escanear QR Wi-Fi de la pantalla** y apunta al QR que muestra el cuadro de la moto. Acepta guardar la red en Android: así el móvil se conectará solo cada vez que des el contacto.
3. Pulsa **📡 Conectar y enviar mapa**. Cuando el móvil está en el Wi-Fi de la moto, el mapa sale en el cuadro y el estado pasa a **Enviando mapa a la moto**.

![El panel Moto con la red de la moto guardada.](../usuario/shots/43-moto-wifi-guardada.png)

![Buscando la pantalla de la moto.](../usuario/shots/44-moto-buscando.png)

El mapa de la moto va siempre centrado en tu GPS, aunque guardes el móvil bloqueado. Si la imagen va a saltos, baja el **Bitrate vídeo H.264**. El cuadro también te avisa de **llamadas** y de **batería baja** del móvil, y puedes manejar el zoom y otras acciones con los **botones del manillar** (**Ajustes → Botones del manillar**) [NOVEDAD].

## Rodar en grupo

1. Pulsa **Grupo**, escribe tu nombre y pulsa **Guardar**.
2. Uno pulsa **Crear grupo nuevo** y comparte el **código de sala** (o su QR, con **Ver QR**).
3. Los demás escriben el código y pulsan **Unirse al grupo**.

Veréis a todos en el mapa y en el TFT. Con **En ruta**, **Esperad**, **Avería** y **SOS** avisas al resto al momento.

## Seguridad [NOVEDAD]

- **Avisos por voz**: EnduLink puede decirte los avisos por el intercomunicador del casco (**Ajustes → Avisos por voz**).
- **Detección de caída**: si te caes y no cancelas la cuenta atrás, avisa al grupo y manda un SMS a tu contacto. Viene desactivada: actívala en **Ajustes → Detección de caída**, empezando por el **Modo prueba**. No es un sistema de emergencia certificado.

> [!TIP]
> ¿Algo falla? Pulsa el **bicho** de la derecha y cuéntalo: el reporte llega a los desarrolladores.
