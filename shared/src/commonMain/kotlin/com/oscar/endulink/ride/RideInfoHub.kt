package com.oscar.endulink.ride

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado de la llamada telefónica actual (para el TFT). */
enum class CallPhase { IDLE, RINGING, IN_CALL }

data class PhoneCallState(
    val phase: CallPhase = CallPhase.IDLE,
    val callerName: String? = null,
    val ringingSinceMs: Long = 0L,
    val inCallSinceMs: Long = 0L,
    val missedFrom: String? = null,
    val missedAtMs: Long = 0L
)

/** Aviso breve en el TFT (respuesta a un botón del manillar, batería baja...). */
data class TftToast(val text: String, val argb: Long, val shownAtMs: Long, val durationMs: Long = 2500L) {
    fun isActive(nowMs: Long) = nowMs in shownAtMs..(shownAtMs + durationMs)
}

/** Estado de la alarma de caída para pintarla en móvil y TFT. */
data class FallAlertState(
    val secondsLeft: Int,
    val totalSeconds: Int
)

/** Todo lo que el HUD del móvil y el TFT necesitan de las funciones de ruta. */
data class RideInfo(
    val settings: RideSettings = RideSettings(),
    val weather: WeatherSnapshot? = null,
    val daylight: DaylightInfo? = null,
    val trip: TripStats = TripStats(),
    val progress: RouteProgressInfo? = null,
    val slope: SlopeWarning? = null,
    val call: PhoneCallState = PhoneCallState(),
    val tftToast: TftToast? = null,
    val fallAlert: FallAlertState? = null,
    val tftZoomOffset: Int = 0,
    /** Factor de noche efectivo (0 si el modo noche automático está apagado). */
    val nightFactor: Float = 0f
)

/**
 * Punto de encuentro entre el controlador (que calcula) y los pintores del móvil y del TFT (que leen).
 * El TFT lo lee desde su hilo de render, por eso es un StateFlow (lecturas seguras sin bloqueo).
 */
object RideInfoHub {
    private val _state = MutableStateFlow(RideInfo())
    val state: StateFlow<RideInfo> = _state.asStateFlow()

    val current: RideInfo get() = _state.value

    fun update(transform: (RideInfo) -> RideInfo) {
        _state.update(transform)
    }

    fun showTftToast(text: String, argb: Long = 0xFFFF6B00L, nowMs: Long, durationMs: Long = 2500L) {
        update { it.copy(tftToast = TftToast(text, argb, nowMs, durationMs)) }
    }
}
