package com.oscar.endulink.ride

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Cálculo astronómico offline de orto, ocaso y crepúsculo civil (ecuación del amanecer,
 * precisión de ~1 minuto en latitudes habituales). No necesita conexión.
 */
object SunCalculator {

    data class SunTimes(
        val sunriseMs: Long?,
        val sunsetMs: Long?,
        val civilDawnMs: Long?,
        val civilDuskMs: Long?,
        val alwaysDay: Boolean = false,
        val alwaysNight: Boolean = false
    )

    private const val J2000 = 2451545.0
    private const val UNIX_EPOCH_JD = 2440587.5
    private const val MS_PER_DAY = 86_400_000.0
    private const val DEG = PI / 180.0

    private fun toJulian(epochMs: Long): Double = epochMs / MS_PER_DAY + UNIX_EPOCH_JD
    private fun fromJulian(jd: Double): Long = ((jd - UNIX_EPOCH_JD) * MS_PER_DAY).roundToLong()

    /** Número de día (desde J2000) cuyo mediodía solar local está más cerca de [epochMs]. */
    internal fun dayNumberFor(epochMs: Long, longitude: Double): Int {
        val n = toJulian(epochMs) - J2000 + longitude / 360.0
        return floor(n + 0.5).toInt()
    }

    fun timesForDay(dayNumber: Int, latitude: Double, longitude: Double): SunTimes {
        val jStar = dayNumber - longitude / 360.0
        val m = ((357.5291 + 0.98560028 * jStar) % 360.0 + 360.0) % 360.0
        val mRad = m * DEG
        val c = 1.9148 * sin(mRad) + 0.02 * sin(2 * mRad) + 0.0003 * sin(3 * mRad)
        val lambda = ((m + c + 180.0 + 102.9372) % 360.0 + 360.0) % 360.0
        val lRad = lambda * DEG
        val jTransit = J2000 + jStar + 0.0053 * sin(mRad) - 0.0069 * sin(2 * lRad)
        val decl = asin(sin(lRad) * sin(23.4397 * DEG))
        val phi = latitude.coerceIn(-89.9, 89.9) * DEG

        fun hourAngle(altitudeDeg: Double): Double? {
            val cosW = (sin(altitudeDeg * DEG) - sin(phi) * sin(decl)) / (cos(phi) * cos(decl))
            if (cosW < -1.0 || cosW > 1.0) return null
            return acos(cosW) / DEG
        }

        val w0 = hourAngle(-0.833)
        val wCivil = hourAngle(-6.0)
        // Si no hay hora de ocaso: día polar si el sol al mediodía está por encima del horizonte
        val noonAltitude = 90.0 - abs(latitude - decl / DEG)
        val polarDay = w0 == null && noonAltitude > 0
        val polarNight = w0 == null && noonAltitude <= 0

        return SunTimes(
            sunriseMs = w0?.let { fromJulian(jTransit - it / 360.0) },
            sunsetMs = w0?.let { fromJulian(jTransit + it / 360.0) },
            civilDawnMs = wCivil?.let { fromJulian(jTransit - it / 360.0) },
            civilDuskMs = wCivil?.let { fromJulian(jTransit + it / 360.0) },
            alwaysDay = polarDay,
            alwaysNight = polarNight
        )
    }

    fun timesFor(epochMs: Long, latitude: Double, longitude: Double): SunTimes =
        timesForDay(dayNumberFor(epochMs, longitude), latitude, longitude)
}

/** Estado de la luz del día para el HUD, el TFT y los avisos. */
data class DaylightInfo(
    val sunsetMs: Long?,
    val sunriseMs: Long?,
    val civilDuskMs: Long?,
    /** Minutos hasta el ocaso (negativo si ya ha pasado). Null si no aplica. */
    val minutesToSunset: Int?,
    /** True desde [warnMinutes] antes del ocaso hasta el final del crepúsculo civil. */
    val isWarning: Boolean,
    /** 0 = pleno día, 1 = modo noche completo. Varía muy despacio (transición imperceptible). */
    val nightFactor: Float,
    /** 0..1: cuánto ha avanzado el aviso (blanco → ámbar). */
    val warningProgress: Float,
    /** True entre el orto y el ocaso (de noche no tiene sentido hablar de "luz restante"). */
    val isDaytime: Boolean = true
) {
    /** Minutos de luz que quedan, o null si ya es de noche. */
    val daylightMinutesLeft: Int? get() = if (isDaytime) minutesToSunset?.takeIf { it > 0 } else null
}

object DaylightCalculator {

    private fun smoothstep(x: Double): Double {
        val t = x.coerceIn(0.0, 1.0)
        return t * t * (3 - 2 * t)
    }

    /**
     * Calcula la luz restante y el factor de noche.
     * - Atardecer: empieza [warnMinutes] antes del ocaso y llega a noche completa al final del crepúsculo civil.
     * - Amanecer: lo mismo al revés (noche hasta el alba civil, día completo [warnMinutes] después del orto).
     */
    fun compute(nowMs: Long, latitude: Double, longitude: Double, warnMinutes: Int): DaylightInfo {
        val warnMs = warnMinutes.coerceAtLeast(1) * 60_000L
        val day = SunCalculator.dayNumberFor(nowMs, longitude)
        val today = SunCalculator.timesForDay(day, latitude, longitude)

        if (today.alwaysDay) return DaylightInfo(null, null, null, null, false, 0f, 0f)
        if (today.alwaysNight) return DaylightInfo(null, null, null, null, false, 1f, 0f)

        val sunset = today.sunsetMs
        val sunrise = today.sunriseMs
        val dusk = today.civilDuskMs ?: sunset?.plus(30 * 60_000L)
        val dawn = today.civilDawnMs ?: sunrise?.minus(30 * 60_000L)

        var factor = 0.0
        if (sunset != null && dusk != null && sunrise != null && dawn != null) {
            val eveningStart = sunset - warnMs
            val morningEnd = sunrise + warnMs
            factor = when {
                nowMs >= dusk -> 1.0
                nowMs >= eveningStart -> smoothstep((nowMs - eveningStart).toDouble() / (dusk - eveningStart).toDouble())
                nowMs <= dawn -> 1.0
                nowMs <= morningEnd -> 1.0 - smoothstep((nowMs - dawn).toDouble() / (morningEnd - dawn).toDouble())
                else -> 0.0
            }
        }

        val minutesToSunset = sunset?.let { ((it - nowMs) / 60_000L).toInt() }
        val isWarning = sunset != null && dusk != null && nowMs >= sunset - warnMs && nowMs < dusk
        val progress = if (isWarning && sunset != null) {
            ((nowMs - (sunset - warnMs)).toDouble() / warnMs.toDouble()).coerceIn(0.0, 1.0).toFloat()
        } else 0f

        return DaylightInfo(
            sunsetMs = sunset,
            sunriseMs = sunrise,
            civilDuskMs = dusk,
            minutesToSunset = minutesToSunset,
            isWarning = isWarning,
            nightFactor = factor.toFloat().coerceIn(0f, 1f),
            warningProgress = progress,
            isDaytime = sunrise != null && sunset != null && nowMs in sunrise..sunset
        )
    }

    /** "1 h 20 min", "45 min". */
    fun formatRemaining(minutes: Int): String {
        val m = minutes.coerceAtLeast(0)
        return if (m >= 60) "${m / 60} h ${(m % 60).toString().padStart(2, '0')} min" else "$m min"
    }

    /** Versión compacta para el TFT: "1H20", "45M". */
    fun formatRemainingTft(minutes: Int): String {
        val m = minutes.coerceAtLeast(0)
        return if (m >= 60) "${m / 60}H${(m % 60).toString().padStart(2, '0')}" else "${m}M"
    }
}
