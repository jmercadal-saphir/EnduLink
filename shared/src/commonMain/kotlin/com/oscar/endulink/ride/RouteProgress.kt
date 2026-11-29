package com.oscar.endulink.ride

import com.oscar.endulink.trail.GPXRoute
import com.oscar.endulink.trail.GPXWaypoint
import kotlin.math.abs
import kotlin.math.roundToInt

/** Marca en la barra de progreso (waypoint o parada) con su posición 0..1 y color. */
data class ProgressMarker(val fraction: Float, val argb: Long)

data class RouteProgressInfo(
    val doneKm: Double,
    val totalKm: Double,
    val fraction: Float,
    val isOffTrack: Boolean,
    val markers: List<ProgressMarker> = emptyList(),
    /** Perfil de altitud normalizado (0..1) para el estilo silueta. Vacío si el track no trae altitud. */
    val elevationProfile: FloatArray = FloatArray(0)
) {
    val percent: Int get() = (fraction * 100f).roundToInt().coerceIn(0, 100)

    fun formatKm(value: Double): String {
        val v = if (value >= 100) value.roundToInt().toString() else ((value * 10.0).roundToInt() / 10.0).toString()
        return v.removeSuffix(".0")
    }

    /** "20 / 100 km" */
    val label: String get() = "${formatKm(doneKm)} / ${formatKm(totalKm)} km"
}

object RouteProgressCalculator {

    private var cacheKey: String? = null
    private var cachedMarkers: List<ProgressMarker> = emptyList()
    private var cachedProfile: FloatArray = FloatArray(0)

    fun waypointColor(symbol: String?): Long {
        val sym = symbol?.lowercase().orEmpty()
        return when {
            sym.contains("fuel") || sym.contains("gas") -> 0xFF30D158L
            sym.contains("water") || sym.contains("agua") || sym.contains("drink") -> 0xFF0A84FFL
            sym.contains("danger") || sym.contains("peligro") || sym.contains("warn") -> 0xFFFF453AL
            sym.contains("gate") || sym.contains("cancela") -> 0xFFFFD60AL
            else -> 0xFFFFFFFFL
        }
    }

    private fun buildMarkers(route: GPXRoute, extraWaypoints: List<GPXWaypoint>): List<ProgressMarker> {
        val pts = route.points
        val total = route.totalDistanceKm
        if (pts.size < 2 || total <= 0.0) return emptyList()
        val all = route.waypoints + extraWaypoints
        val out = ArrayList<ProgressMarker>()
        val step = maxOf(1, pts.size / 4000)
        for (w in all) {
            var bestIdx = -1
            var bestD = Double.MAX_VALUE
            var i = 0
            while (i < pts.size) {
                val d = pts[i].coordinate.distanceTo(w.coordinate)
                if (d < bestD) {
                    bestD = d
                    bestIdx = i
                }
                i += step
            }
            // Solo marcamos los puntos que están realmente sobre el track (≤ 150 m)
            if (bestIdx >= 0 && bestD <= 150.0) {
                val frac = (pts[bestIdx].cumulativeKm / total).toFloat().coerceIn(0f, 1f)
                out.add(ProgressMarker(frac, waypointColor(w.symbol)))
            }
        }
        return out
    }

    private fun buildProfile(route: GPXRoute, samples: Int = 120): FloatArray {
        val pts = route.points
        val total = route.totalDistanceKm
        if (pts.size < 2 || total <= 0.0 || pts.count { it.elevation != null } < pts.size / 2) return FloatArray(0)
        val raw = DoubleArray(samples)
        var j = 0
        for (s in 0 until samples) {
            val km = total * s / (samples - 1)
            while (j < pts.size - 1 && pts[j + 1].cumulativeKm < km) j++
            raw[s] = pts[j].elevation ?: pts.getOrNull(j - 1)?.elevation ?: 0.0
        }
        val min = raw.minOrNull() ?: 0.0
        val max = raw.maxOrNull() ?: 0.0
        val range = (max - min).coerceAtLeast(30.0)
        return FloatArray(samples) { ((raw[it] - min) / range).toFloat().coerceIn(0f, 1f) }
    }

    /**
     * @param remainingKm km restantes del track según el navegador (null = aún no hay progreso, p. ej. en el enlace).
     * @param lastFraction última fracción mostrada: se mantiene mientras se está fuera del track.
     */
    fun compute(
        route: GPXRoute,
        remainingKm: Double?,
        isOffTrack: Boolean,
        lastFraction: Float?,
        extraWaypoints: List<GPXWaypoint> = emptyList()
    ): RouteProgressInfo? {
        val total = route.totalDistanceKm
        if (total <= 0.05) return null

        val key = "${route.id}|${route.points.size}|${route.isInverted}|${route.waypoints.size}|${extraWaypoints.size}"
        if (key != cacheKey) {
            cacheKey = key
            cachedMarkers = buildMarkers(route, extraWaypoints)
            cachedProfile = buildProfile(route)
        }

        val liveFraction = if (remainingKm == null) 0f else ((total - remainingKm) / total).toFloat().coerceIn(0f, 1f)
        val fraction = if (isOffTrack && lastFraction != null) lastFraction else liveFraction
        return RouteProgressInfo(
            doneKm = (total * fraction).coerceIn(0.0, total),
            totalKm = total,
            fraction = fraction,
            isOffTrack = isOffTrack,
            markers = cachedMarkers,
            elevationProfile = cachedProfile
        )
    }
}

/** Aviso de rampa: pendiente en % (positivo subida, negativo bajada) y distancia hasta su inicio. */
data class SlopeWarning(
    val gradePct: Int,
    val distanceM: Int,
    /** Identificador estable del tramo (para no repetir el aviso de voz). */
    val segmentKey: Int
) {
    val isUphill: Boolean get() = gradePct > 0

    /** "Rampa 18 % en 200 m" / "Bajada 15 % en 120 m" / "Rampa 18 % ahora" */
    val phoneText: String
        get() {
            val kind = if (isUphill) "Rampa" else "Bajada"
            return if (distanceM <= 15) "$kind ${abs(gradePct)} % ahora" else "$kind ${abs(gradePct)} % en $distanceM m"
        }

    val tftText: String
        get() {
            val kind = if (isUphill) "RAMPA" else "BAJADA"
            return if (distanceM <= 15) "$kind ${abs(gradePct)}%" else "$kind ${abs(gradePct)}% A ${distanceM}M"
        }

    val spokenText: String
        get() {
            val kind = if (isUphill) "Rampa" else "Bajada"
            return if (distanceM <= 15) "$kind del ${abs(gradePct)} por ciento" else "$kind del ${abs(gradePct)} por ciento en $distanceM metros"
        }
}

object SlopeAheadCalculator {
    const val LOOKAHEAD_M = 500.0
    const val WINDOW_M = 100.0

    /**
     * Busca, desde la posición actual sobre el track, el primer tramo de ~100 m cuya pendiente media
     * supere [thresholdPct] dentro de los próximos [LOOKAHEAD_M] metros.
     */
    fun find(route: GPXRoute, doneKm: Double, thresholdPct: Int): SlopeWarning? {
        val pts = route.points
        if (pts.size < 3) return null
        if (pts.count { it.elevation != null } < pts.size / 2) return null

        val startM = doneKm * 1000.0
        val endM = startM + LOOKAHEAD_M
        var i = firstIndexAtOrAfter(route, startM)
        if (i < 0) return null
        if (i > 0) i -= 1

        while (i < pts.size - 1) {
            val aM = pts[i].cumulativeKm * 1000.0
            if (aM > endM) break
            val aEle = pts[i].elevation
            if (aEle != null) {
                var j = i + 1
                while (j < pts.size && (pts[j].cumulativeKm * 1000.0 - aM) < WINDOW_M) j++
                if (j >= pts.size) break
                val bEle = pts[j].elevation
                val runM = pts[j].cumulativeKm * 1000.0 - aM
                if (bEle != null && runM >= WINDOW_M * 0.6) {
                    val grade = (bEle - aEle) / runM * 100.0
                    if (abs(grade) >= thresholdPct && abs(grade) <= 60.0) {
                        val dist = (aM - startM).coerceAtLeast(0.0)
                        val distRounded = if (dist < 15) 0 else ((dist / 10.0).roundToInt() * 10)
                        return SlopeWarning(grade.roundToInt(), distRounded, i)
                    }
                }
            }
            i++
        }
        return null
    }

    private fun firstIndexAtOrAfter(route: GPXRoute, meters: Double): Int {
        val pts = route.points
        var lo = 0
        var hi = pts.size - 1
        val km = meters / 1000.0
        if (pts.isEmpty()) return -1
        if (pts[hi].cumulativeKm < km) return -1
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (pts[mid].cumulativeKm < km) lo = mid + 1 else hi = mid
        }
        return lo
    }
}
