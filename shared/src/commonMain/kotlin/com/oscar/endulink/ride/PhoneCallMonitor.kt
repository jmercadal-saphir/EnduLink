package com.oscar.endulink.ride

import kotlinx.datetime.Clock

/**
 * Máquina de estados de la llamada telefónica, alimentada por la plataforma:
 * - Android: servicio de notificaciones (notificación de llamada sonando / en curso con cronómetro / retirada).
 * - iOS: CallKit (entrante, conectada, terminada).
 * Publica el estado en [RideInfoHub] para el aviso de llamada del TFT.
 */
object PhoneCallMonitor {
    const val MISSED_CALL_VISIBLE_MS = 8_000L

    private var answered = false

    private fun now() = Clock.System.now().toEpochMilliseconds()

    fun onRinging(callerName: String?, nowMs: Long = now()) {
        if (RideInfoHub.current.call.phase != CallPhase.RINGING) RideLog.log("LLAMADA", "Llamada entrante")
        answered = false
        RideInfoHub.update {
            val prev = it.call
            if (prev.phase == CallPhase.RINGING && prev.callerName == callerName) it
            else it.copy(call = PhoneCallState(
                phase = CallPhase.RINGING,
                callerName = callerName?.takeIf { n -> n.isNotBlank() } ?: prev.callerName.takeIf { prev.phase == CallPhase.RINGING },
                ringingSinceMs = if (prev.phase == CallPhase.RINGING) prev.ringingSinceMs else nowMs
            ))
        }
    }

    fun onAnswered(callerName: String? = null, nowMs: Long = now()) {
        if (RideInfoHub.current.call.phase != CallPhase.IN_CALL) RideLog.log("LLAMADA", "En llamada")
        answered = true
        RideInfoHub.update {
            val prev = it.call
            if (prev.phase == CallPhase.IN_CALL) it
            else it.copy(call = PhoneCallState(
                phase = CallPhase.IN_CALL,
                callerName = callerName?.takeIf { n -> n.isNotBlank() } ?: prev.callerName,
                inCallSinceMs = nowMs
            ))
        }
    }

    fun onEnded(nowMs: Long = now()) {
        RideLog.log("LLAMADA", if (answered) "Llamada terminada" else "Llamada perdida o rechazada")
        RideInfoHub.update {
            val prev = it.call
            val wasMissed = prev.phase == CallPhase.RINGING && !answered
            it.copy(call = PhoneCallState(
                phase = CallPhase.IDLE,
                missedFrom = if (wasMissed) (prev.callerName ?: "Mira el móvil para ver quién era") else null,
                missedAtMs = if (wasMissed) nowMs else 0L
            ))
        }
        answered = false
    }

    /** Hay una llamada perdida reciente que mostrar. */
    fun visibleMissed(state: PhoneCallState, nowMs: Long): String? {
        val from = state.missedFrom ?: return null
        return if (nowMs - state.missedAtMs in 0..MISSED_CALL_VISIBLE_MS) from else null
    }

    fun formatDuration(sinceMs: Long, nowMs: Long): String {
        val total = ((nowMs - sinceMs) / 1000L).coerceAtLeast(0L)
        val m = total / 60
        val s = total % 60
        return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }
}
