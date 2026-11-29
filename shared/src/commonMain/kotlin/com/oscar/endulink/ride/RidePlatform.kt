package com.oscar.endulink.ride

/** Acelerómetro del móvil (magnitud total en g, ~50 Hz). */
expect class MotionSensorSource() {
    /** Devuelve false si el dispositivo no tiene acelerómetro. */
    fun start(onSample: (magnitudeG: Double, tsMs: Long) -> Unit): Boolean
    fun stop()
}

/** Alarma sonora + vibración de la cuenta atrás de caída. */
expect object FallAlarmPlayer {
    fun start()
    fun stop()
}

/** SMS de emergencia. En Android se envía solo (con permiso); en iOS solo se puede abrir el mensaje escrito. */
expect object EmergencySms {
    fun canSendAutomatically(): Boolean
    fun hasPermission(): Boolean
    fun requestPermission()
    /** Devuelve true si se ha enviado (Android) o abierto (iOS). */
    fun send(phone: String, text: String): Boolean
}

/** Comparte un archivo de texto (registro de ruta) con la hoja nativa de compartir. */
expect fun shareTextFile(fileName: String, mimeType: String, content: String)

/**
 * Observador de llamadas propio de la plataforma.
 * - Android: estado del teléfono (sonando / en llamada / colgada) con el permiso READ_PHONE_STATE, sin nombre.
 *   Si algún día se activa el servicio de notificaciones, también llegará el nombre de quien llama.
 * - iOS: CallKit (sin nombre de quien llama).
 */
expect object PlatformCallObserver {
    fun start()
    fun hasPermission(): Boolean
    fun requestPermission()
}
