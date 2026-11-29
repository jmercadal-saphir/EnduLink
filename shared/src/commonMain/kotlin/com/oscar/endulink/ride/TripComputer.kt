package com.oscar.endulink.ride

import com.oscar.endulink.platform.SynchronizedLock
import com.oscar.endulink.platform.withLock
import com.oscar.endulink.tiles.PlatformPaths
import com.oscar.endulink.tiles.TileDiskStorage
import com.oscar.endulink.trail.GeoCoord
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Estadísticas del ordenador de viaje (parcial reiniciable). */
@Serializable
data class TripStats(
    val distanceM: Double = 0.0,
    val movingSeconds: Long = 0L,
    val maxSpeedKmh: Double = 0.0,
    val elevationGainM: Double = 0.0,
    val elevationLossM: Double = 0.0,
    val startedAtMs: Long = 0L
) {
    val distanceKm: Double get() = distanceM / 1000.0

    val avgMovingKmh: Double
        get() = if (movingSeconds < 10) 0.0 else distanceKm / (movingSeconds / 3600.0)

    fun formatMovingTime(): String {
        val h = movingSeconds / 3600
        val m = (movingSeconds % 3600) / 60
        return if (h > 0) "${h} h ${m.toString().padStart(2, '0')} min" else "$m min"
    }
}

/**
 * Acumula distancia, tiempo en movimiento, velocidad máxima y desnivel a partir de las muestras GPS,
 * filtrando el ruido típico (deriva parado, picos de velocidad, altitud GPS inestable).
 */
class TripComputer(initial: TripStats = TripStats()) {

    companion object {
        const val MOVING_SPEED_KMH = 3.0
        const val MAX_ACCURACY_M = 35.0
        const val MIN_STEP_M = 2.0
        const val MAX_GAP_MS = 30_000L
        const val MAX_PLAUSIBLE_KMH = 250.0
        const val ELEVATION_HYSTERESIS_M = 5.0
    }

    private val lock = SynchronizedLock()
    private var stats = initial
    private var lastCoord: GeoCoord? = null
    private var lastTsMs: Long = 0L
    private var refElevation: Double? = null
    private val recentSpeeds = ArrayDeque<Double>()

    val current: TripStats get() = lock.withLock { stats }

    fun reset(nowMs: Long) = lock.withLock {
        stats = TripStats(startedAtMs = nowMs)
        lastCoord = null
        lastTsMs = 0L
        refElevation = null
        recentSpeeds.clear()
    }

    /** Devuelve true si las estadísticas han cambiado. */
    fun onSample(coord: GeoCoord, altitudeM: Double?, speedKmh: Double, accuracyM: Double, tsMs: Long): Boolean = lock.withLock {
        if (accuracyM > MAX_ACCURACY_M) return@withLock false
        if (stats.startedAtMs == 0L) stats = stats.copy(startedAtMs = tsMs)

        val prev = lastCoord
        val prevTs = lastTsMs
        if (prev == null || prevTs <= 0L || tsMs - prevTs > MAX_GAP_MS || tsMs <= prevTs) {
            lastCoord = coord
            lastTsMs = tsMs
            if (refElevation == null && altitudeM != null && altitudeM != 0.0) refElevation = altitudeM
            return@withLock false
        }

        val dtMs = tsMs - prevTs
        val stepM = prev.distanceTo(coord)
        val impliedKmh = stepM / (dtMs / 1000.0) * 3.6
        // La velocidad del GPS (Doppler) es fiable aunque la posición baile: parado da ~0 aunque las
        // coordenadas salten varios metros. Solo si el GPS no da velocidad (<0) usamos la deducida.
        val isMoving = if (speedKmh >= 0.0) speedKmh >= MOVING_SPEED_KMH else impliedKmh >= MOVING_SPEED_KMH
        var changed = false
        var next = stats

        if (isMoving && stepM >= MIN_STEP_M && impliedKmh <= MAX_PLAUSIBLE_KMH) {
            next = next.copy(
                distanceM = next.distanceM + stepM,
                movingSeconds = next.movingSeconds + dtMs / 1000L
            )
            lastCoord = coord
            changed = true
        } else if (impliedKmh > MAX_PLAUSIBLE_KMH) {
            // Salto imposible del GPS: lo descartamos y reanclamos la referencia
            lastCoord = coord
        }
        // Parado, o paso < 2 m a muy poca velocidad: no movemos la referencia (se acumula hasta superar 2 m)
        lastTsMs = tsMs

        // Velocidad máxima: mediana de las 3 últimas muestras para descartar picos sueltos
        if (speedKmh in 0.0..MAX_PLAUSIBLE_KMH) {
            recentSpeeds.addLast(speedKmh)
            while (recentSpeeds.size > 3) recentSpeeds.removeFirst()
            if (recentSpeeds.size == 3) {
                val median = recentSpeeds.sorted()[1]
                if (median > next.maxSpeedKmh) {
                    next = next.copy(maxSpeedKmh = median)
                    changed = true
                }
            }
        }

        // Desnivel con histéresis para ignorar el baile de la altitud GPS
        if (altitudeM != null && altitudeM != 0.0) {
            val ref = refElevation
            if (ref == null) {
                refElevation = altitudeM
            } else {
                val diff = altitudeM - ref
                if (diff >= ELEVATION_HYSTERESIS_M) {
                    next = next.copy(elevationGainM = next.elevationGainM + diff)
                    refElevation = altitudeM
                    changed = true
                } else if (diff <= -ELEVATION_HYSTERESIS_M) {
                    next = next.copy(elevationLossM = next.elevationLossM - diff)
                    refElevation = altitudeM
                    changed = true
                }
            }
        }

        stats = next
        changed
    }
}

object TripStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private fun path(): String = PlatformPaths.getAppDataDir() + "/trip_computer.json"

    fun load(): TripStats = try {
        TileDiskStorage.readBytes(path())?.decodeToString()?.let { json.decodeFromString<TripStats>(it) } ?: TripStats()
    } catch (_: Exception) {
        TripStats()
    }

    fun save(stats: TripStats) {
        try {
            TileDiskStorage.writeBytes(path(), json.encodeToString(stats).encodeToByteArray())
        } catch (_: Exception) {}
    }
}
