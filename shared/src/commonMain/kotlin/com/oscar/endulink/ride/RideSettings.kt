package com.oscar.endulink.ride

import kotlinx.serialization.Serializable

/** Dato que muestra el recuadro inferior derecho del TFT. */
@Serializable
enum class TftInfoBox(val label: String, val tftLabel: String) {
    ALTITUDE("Altitud", "ALTITUD"),
    TRIP_KM("Km parcial", "PARCIAL"),
    AVG_SPEED("Velocidad media", "MEDIA"),
    DAYLIGHT("Luz restante", "LUZ"),
    TEMPERATURE("Temperatura", "TEMP");

    fun next(): TftInfoBox = entries[(ordinal + 1) % entries.size]
}

/** Ajustes de tiempo, luz, ordenador de viaje, progreso, pendiente, centrado y llamadas. */
@Serializable
data class RideSettings(
    val showWeather: Boolean = true,
    val showRainWarning: Boolean = true,
    val showDaylight: Boolean = true,
    val daylightWarnMinutes: Int = 60,
    val autoNightMode: Boolean = true,
    val showProgressBar: Boolean = true,
    val progressBarElevationStyle: Boolean = false,
    val showSlopeWarning: Boolean = true,
    val slopeThresholdPct: Int = 12,
    val tftInfoBox: TftInfoBox = TftInfoBox.ALTITUDE,
    val autoRecenterSeconds: Int = 15,
    val callBannerOnTft: Boolean = true,
    val missedCallOnTft: Boolean = true,
    val inCallTimerOnTft: Boolean = true,
    val batteryLowAlerts: Boolean = true
) {
    fun normalized(): RideSettings = copy(
        daylightWarnMinutes = daylightWarnMinutes.coerceIn(15, 180),
        slopeThresholdPct = slopeThresholdPct.coerceIn(6, 30),
        autoRecenterSeconds = if (autoRecenterSeconds <= 0) 0 else autoRecenterSeconds.coerceIn(5, 120)
    )

    companion object {
        val DAYLIGHT_WARN_OPTIONS = listOf(30, 45, 60, 90, 120)
        val SLOPE_THRESHOLD_OPTIONS = listOf(8, 10, 12, 15, 18, 20)
        val AUTO_RECENTER_OPTIONS = listOf(0, 10, 15, 30, 60)
    }
}

/** Tipos de aviso hablado. Todos vienen activados al encender el interruptor general. */
@Serializable
enum class VoiceAlertType(val id: String, val label: String) {
    OFF_TRACK("off_track", "Fuera del track / de vuelta"),
    TURN("turn", "Indicaciones de giro"),
    SLOPE("slope", "Pendiente que viene"),
    DAYLIGHT("daylight", "Luz que queda"),
    RAIN("rain", "Lluvia próxima"),
    GROUP("group", "SOS, avería y mensajes del grupo"),
    FALL("fall", "Cuenta atrás de caída"),
    PHONE_BATTERY("battery", "Batería baja del móvil"),
    BIKE_CONNECTION("bike", "Conexión del TFT")
}

@Serializable
enum class VoiceRate(val label: String, val factor: Float) {
    SLOW("Lenta", 0.8f),
    NORMAL("Normal", 1.0f),
    FAST("Rápida", 1.25f)
}

@Serializable
data class VoiceSettings(
    val enabled: Boolean = false,
    val disabledAlerts: Set<String> = emptySet(),
    val repeatIntervalMinutes: Int = 2,
    val maxRepeats: Int = 3,
    val beep: Boolean = true,
    val rate: VoiceRate = VoiceRate.NORMAL,
    val volume: Float = 1.0f
) {
    fun isAlertEnabled(type: VoiceAlertType): Boolean = enabled && type.id !in disabledAlerts

    fun normalized(): VoiceSettings = copy(
        repeatIntervalMinutes = repeatIntervalMinutes.coerceIn(1, 30),
        maxRepeats = maxRepeats.coerceIn(0, 10),
        volume = volume.coerceIn(0.1f, 1.0f)
    )

    companion object {
        val REPEAT_INTERVAL_OPTIONS = listOf(1, 2, 3, 5, 10)
        val MAX_REPEAT_OPTIONS = listOf(0, 1, 2, 3, 5, 10)
    }
}

@Serializable
enum class FallSensitivity(
    val label: String,
    val description: String,
    val impactG: Double,
    val minSpeedBeforeKmh: Double,
    val stillSeconds: Int
) {
    LOW("Baja", "Golpe muy fuerte (≥6 g) rodando a más de 20 km/h y 30 s quieto", 6.0, 20.0, 30),
    MEDIUM("Media", "Golpe fuerte (≥4,5 g) rodando a más de 15 km/h y 25 s quieto", 4.5, 15.0, 25),
    HIGH("Alta", "Golpe (≥3,5 g) rodando a más de 10 km/h y 20 s quieto", 3.5, 10.0, 20)
}

@Serializable
data class FallDetectionSettings(
    val enabled: Boolean = false,
    val testMode: Boolean = true,
    val sensitivity: FallSensitivity = FallSensitivity.MEDIUM,
    val countdownSeconds: Int = 45,
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val notifyGroup: Boolean = true,
    val sendSms: Boolean = true
) {
    fun normalized(): FallDetectionSettings = copy(
        countdownSeconds = countdownSeconds.coerceIn(15, 180),
        emergencyContactName = emergencyContactName.trim().take(40),
        emergencyContactPhone = emergencyContactPhone.filter { it.isDigit() || it == '+' }.take(20)
    )

    companion object {
        val COUNTDOWN_OPTIONS = listOf(30, 45, 60, 90)
    }
}

/** Acciones asignables a los botones del manillar o al toque en el TFT. */
@Serializable
enum class BikeButtonAction(val label: String, val tftFeedback: String) {
    ZOOM_IN("Acercar zoom", "ZOOM +"),
    ZOOM_OUT("Alejar zoom", "ZOOM -"),
    TOGGLE_AUTO_ZOOM("Auto-zoom sí/no", "AUTO-ZOOM"),
    MARK_WAYPOINT("Marcar punto aquí", "PUNTO MARCADO"),
    RECENTER("Recentrar mapa", "CENTRADO"),
    CYCLE_INFO_BOX("Cambiar dato del TFT", "DATO"),
    CANCEL_FALL_ALARM("Cancelar alarma de caída", "ESTOY BIEN"),
    TOGGLE_REC("Empezar/parar REC", "REC")
}

@Serializable
data class BikeButtonBinding(
    val keyCode: Int,
    val longPress: Boolean = false,
    val action: BikeButtonAction,
    /** Tipo de evento de "pulsar" y de "soltar" aprendido (si la moto manda ambos). */
    val downType: Int? = null,
    val upType: Int? = null
)

@Serializable
data class BikeButtonSettings(
    val enabled: Boolean = true,
    val bindings: List<BikeButtonBinding> = emptyList(),
    val showFeedbackOnTft: Boolean = true
)

@Serializable
data class DiagnosticsSettings(
    val rideLogEnabled: Boolean = true,
    val usageSummaryEnabled: Boolean = false,
    val crashAutoSendEnabled: Boolean = false,
    val telemetryEndpointUrl: String = "",
    val installId: String = ""
)
