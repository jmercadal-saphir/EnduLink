package com.oscar.endulink.ride

import kotlin.math.abs

/**
 * Detector de posible caída del piloto (el móvil va en el bolsillo, así que viaja con él).
 * Exige tres cosas seguidas para evitar falsas alarmas con saltos y baches:
 *  1. Golpe fuerte: pico del acelerómetro ≥ umbral de la sensibilidad.
 *  2. Frenazo: antes del golpe se iba rodando (≥ velocidad mínima) y en ≤ 8 s la velocidad GPS cae por debajo de 3 km/h.
 *  3. Inmovilidad: durante N segundos sigue sin desplazarse y el móvil apenas se mueve.
 */
class FallDetector(private var sensitivity: FallSensitivity = FallSensitivity.MEDIUM) {

    enum class Phase { IDLE, IMPACT, STILLNESS }

    data class Event(val impactAtMs: Long, val peakG: Double, val speedBeforeKmh: Double)

    companion object {
        const val STOPPED_KMH = 3.0
        const val BRAKE_WINDOW_MS = 8_000L
        const val SPEED_LOOKBACK_MS = 12_000L
        const val MOVEMENT_DEVIATION_G = 0.5
        const val MAX_MOVEMENT_SAMPLES = 25
        const val RESUME_KMH = 8.0
    }

    var phase: Phase = Phase.IDLE
        private set

    private val speedHistory = ArrayDeque<Pair<Long, Double>>()
    private var lastSpeedKmh = 0.0
    private var impactAtMs = 0L
    private var peakG = 0.0
    private var speedBefore = 0.0
    private var stillSinceMs = 0L
    private var movementSamples = 0

    fun setSensitivity(value: FallSensitivity) {
        if (value != sensitivity) {
            sensitivity = value
            reset()
        }
    }

    fun reset() {
        phase = Phase.IDLE
        impactAtMs = 0L
        peakG = 0.0
        speedBefore = 0.0
        stillSinceMs = 0L
        movementSamples = 0
    }

    fun onSpeed(speedKmh: Double, tsMs: Long) {
        lastSpeedKmh = speedKmh
        speedHistory.addLast(tsMs to speedKmh)
        while (speedHistory.isNotEmpty() && tsMs - speedHistory.first().first > SPEED_LOOKBACK_MS + BRAKE_WINDOW_MS) {
            speedHistory.removeFirst()
        }
        when (phase) {
            Phase.IMPACT -> if (speedKmh < STOPPED_KMH) {
                phase = Phase.STILLNESS
                stillSinceMs = tsMs
                movementSamples = 0
            }
            Phase.STILLNESS -> if (speedKmh >= RESUME_KMH) reset()
            Phase.IDLE -> Unit
        }
    }

    private fun maxSpeedBefore(tsMs: Long): Double {
        var maxV = 0.0
        for ((t, v) in speedHistory) {
            if (t in (tsMs - SPEED_LOOKBACK_MS)..tsMs && v > maxV) maxV = v
        }
        return maxV
    }

    /** Magnitud total de la aceleración en g (≈1 en reposo). */
    fun onAcceleration(magnitudeG: Double, tsMs: Long) {
        when (phase) {
            Phase.IDLE -> {
                if (magnitudeG >= sensitivity.impactG) {
                    val before = maxSpeedBefore(tsMs)
                    if (before >= sensitivity.minSpeedBeforeKmh) {
                        phase = Phase.IMPACT
                        impactAtMs = tsMs
                        peakG = magnitudeG
                        speedBefore = before
                        if (lastSpeedKmh < STOPPED_KMH) {
                            phase = Phase.STILLNESS
                            stillSinceMs = tsMs
                            movementSamples = 0
                        }
                    }
                }
            }
            Phase.IMPACT -> {
                if (magnitudeG > peakG) peakG = magnitudeG
            }
            Phase.STILLNESS -> {
                if (abs(magnitudeG - 1.0) > MOVEMENT_DEVIATION_G) {
                    movementSamples++
                    // Se está moviendo mucho (levantando la moto, andando): está bien
                    if (movementSamples > MAX_MOVEMENT_SAMPLES) reset()
                }
            }
        }
    }

    /** Llamar periódicamente. Devuelve el evento cuando se cumplen las tres condiciones. */
    fun poll(tsMs: Long): Event? {
        when (phase) {
            Phase.IMPACT -> if (tsMs - impactAtMs > BRAKE_WINDOW_MS) reset()
            Phase.STILLNESS -> if (tsMs - stillSinceMs >= sensitivity.stillSeconds * 1000L) {
                val ev = Event(impactAtMs, peakG, speedBefore)
                reset()
                return ev
            }
            Phase.IDLE -> Unit
        }
        return null
    }
}
