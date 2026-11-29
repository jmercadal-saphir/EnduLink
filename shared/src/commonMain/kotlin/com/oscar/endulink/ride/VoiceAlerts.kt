package com.oscar.endulink.ride

import com.oscar.endulink.platform.SynchronizedLock
import com.oscar.endulink.platform.withLock

/** Altavoz de la plataforma (texto a voz). */
interface VoiceOutput {
    /** True si hay intercomunicador Bluetooth o auriculares: sin ellos los avisos se callan. */
    fun isHeadsetOutputActive(): Boolean
    /** Pausa la música, pita (opcional), habla y reanuda la música al terminar. */
    fun speak(text: String, beep: Boolean, rate: Float, volume: Float)
}

expect fun createPlatformVoiceOutput(): VoiceOutput

/**
 * Gestor de avisos hablados.
 * - Interruptor general + interruptor por tipo (todos activados por defecto al encender el general).
 * - Los avisos "persistentes" (p. ej. fuera del track) se repiten cada X minutos hasta N veces
 *   mientras sigan activos, y se puede anunciar su resolución.
 * - Sin intercomunicador/auriculares no se dice nada.
 */
class VoiceAlertManager(
    private val output: VoiceOutput,
    private val settingsProvider: () -> VoiceSettings
) {
    private data class Persistent(
        val type: VoiceAlertType,
        val text: String,
        var lastSpokenMs: Long,
        var repeatsDone: Int
    )

    private val lock = SynchronizedLock()
    private val persistent = LinkedHashMap<String, Persistent>()
    private val lastByKey = HashMap<String, Long>()

    /** Últimos avisos dichos (para el registro de ruta). */
    var onSpoken: ((VoiceAlertType, String) -> Unit)? = null

    private fun canSpeak(type: VoiceAlertType): Boolean {
        val s = settingsProvider()
        return s.isAlertEnabled(type) && output.isHeadsetOutputActive()
    }

    private fun say(type: VoiceAlertType, text: String) {
        val s = settingsProvider()
        output.speak(text, beep = s.beep, rate = s.rate.factor, volume = s.volume)
        onSpoken?.invoke(type, text)
    }

    /**
     * Aviso puntual. [dedupeKey] evita repetir el mismo aviso en menos de [minGapMs].
     */
    fun announce(type: VoiceAlertType, text: String, nowMs: Long, dedupeKey: String? = null, minGapMs: Long = 60_000L) {
        if (!canSpeak(type)) return
        val key = dedupeKey ?: "${type.id}|$text"
        val shouldSay = lock.withLock {
            val last = lastByKey[key]
            if (last != null && nowMs - last < minGapMs) false else {
                lastByKey[key] = nowMs
                true
            }
        }
        if (shouldSay) say(type, text)
    }

    /** Aviso que se repite mientras siga activo (hasta que se llame a [resolve]). */
    fun announcePersistent(type: VoiceAlertType, key: String, text: String, nowMs: Long) {
        val isNew = lock.withLock {
            if (persistent.containsKey(key)) false else {
                persistent[key] = Persistent(type, text, nowMs, 0)
                true
            }
        }
        if (isNew && canSpeak(type)) say(type, text)
    }

    /** Termina un aviso persistente; si había sonado, anuncia [resolvedText]. */
    fun resolve(key: String, resolvedText: String?, nowMs: Long) {
        val removed = lock.withLock { persistent.remove(key) } ?: return
        if (resolvedText != null && canSpeak(removed.type)) {
            say(removed.type, resolvedText)
        }
    }

    fun isActive(key: String): Boolean = lock.withLock { persistent.containsKey(key) }

    /** Llamar cada pocos segundos: repite los avisos persistentes según los ajustes. */
    fun tick(nowMs: Long) {
        val s = settingsProvider()
        val intervalMs = s.repeatIntervalMinutes * 60_000L
        val due = lock.withLock {
            persistent.values.filter { p ->
                p.repeatsDone < s.maxRepeats && nowMs - p.lastSpokenMs >= intervalMs
            }.onEach {
                it.lastSpokenMs = nowMs
                it.repeatsDone++
            }.map { it.type to it.text }
        }
        for ((type, text) in due) {
            if (canSpeak(type)) say(type, text)
        }
    }

    fun clearAll() = lock.withLock {
        persistent.clear()
        lastByKey.clear()
    }

    /**
     * Botón "Probar voz" de ajustes: suena siempre (también por el altavoz, para poder probarlo en casa).
     * Devuelve si hay intercomunicador/auriculares, para avisar de que en ruta sin ellos no sonaría.
     */
    fun test(text: String): Boolean {
        val s = settingsProvider()
        output.speak(text, beep = s.beep, rate = s.rate.factor, volume = s.volume)
        return output.isHeadsetOutputActive()
    }
}
