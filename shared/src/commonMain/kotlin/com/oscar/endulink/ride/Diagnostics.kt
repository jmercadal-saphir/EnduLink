package com.oscar.endulink.ride

import com.oscar.endulink.group.createGroupHttpClient
import com.oscar.endulink.platform.PlatformAppUpdater
import com.oscar.endulink.platform.SynchronizedLock
import com.oscar.endulink.platform.getPlatformName
import com.oscar.endulink.platform.withLock
import com.oscar.endulink.tiles.PlatformPaths
import com.oscar.endulink.tiles.TileDiskStorage
import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Capa 1: registro de ruta LOCAL. Nunca se envía solo: el usuario lo exporta y lo comparte cuando quiere.
 * Guarda conexión/cortes del TFT, calidad GPS, batería, mensajes del cuadro, botones, avisos de voz
 * y lo que habría hecho la detección de caída en modo prueba.
 */
object RideLog {
    private const val MAX_LINES = 4000
    private val lock = SynchronizedLock()
    private val lines = ArrayDeque<String>()
    private var dirty = false
    @kotlin.concurrent.Volatile
    var enabled: Boolean = true

    private fun path(): String = PlatformPaths.getAppDataDir() + "/ride_log.txt"

    fun load() = lock.withLock {
        try {
            val text = TileDiskStorage.readBytes(path())?.decodeToString().orEmpty()
            lines.clear()
            text.lineSequence().filter { it.isNotBlank() }.toList().takeLast(MAX_LINES).forEach { lines.addLast(it) }
        } catch (_: Exception) {}
    }

    private fun stamp(nowMs: Long): String {
        val t = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(TimeZone.currentSystemDefault())
        return "${t.dayOfMonth.toString().padStart(2, '0')}/${t.monthNumber.toString().padStart(2, '0')} " +
            "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}:${t.second.toString().padStart(2, '0')}"
    }

    fun log(category: String, text: String, nowMs: Long = Clock.System.now().toEpochMilliseconds()) {
        if (!enabled) return
        lock.withLock {
            lines.addLast("${stamp(nowMs)} [$category] ${text.replace('\n', ' ').take(600)}")
            while (lines.size > MAX_LINES) lines.removeFirst()
            dirty = true
        }
    }

    fun flush() = lock.withLock {
        if (!dirty) return@withLock
        try {
            TileDiskStorage.writeBytes(path(), lines.joinToString("\n").encodeToByteArray())
            dirty = false
        } catch (_: Exception) {}
    }

    fun clear() = lock.withLock {
        lines.clear()
        dirty = true
    }

    val lineCount: Int get() = lock.withLock { lines.size }

    fun export(header: String): String = lock.withLock {
        buildString {
            appendLine("=== Registro de ruta EnduLink ===")
            appendLine(header)
            appendLine("Líneas: ${lines.size}")
            appendLine()
            lines.forEach { appendLine(it) }
        }
    }

    /** Hex + texto legible de un mensaje binario del cuadro (máx. 256 bytes). */
    fun describeBytes(body: ByteArray): String {
        val shown = body.take(256)
        val hex = shown.joinToString(" ") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
        val text = shown.map { b -> val c = b.toInt() and 0xFF; if (c in 32..126) c.toChar() else '.' }.joinToString("")
        return "${body.size} bytes · hex: $hex · texto: $text"
    }
}

@Serializable
data class UsageSummary(
    val mode: String = "usage_summary",
    val installId: String,
    val appVersion: String,
    val platform: String,
    val startedAt: String,
    val durationMin: Int,
    val km: Double,
    val region: String,
    val tftConnected: Boolean,
    val tftSecondsToConnect: Int?,
    val tftDisconnects: Int,
    val batteryStartPct: Int,
    val batteryEndPct: Int,
    val routeCalcFailures: Int,
    val offlineDownloadFailures: Int,
    val featuresUsed: List<String>
)

@Serializable
data class CrashSummary(
    val mode: String = "crash",
    val installId: String,
    val appVersion: String,
    val platform: String,
    val crashLog: String
)

/**
 * Capas 2 y 3: resumen anónimo de uso y cierres inesperados. Solo se envían si el usuario lo activa
 * en ajustes y ha configurado la dirección de su script de Google. Sin posición exacta (región a ~10 km),
 * sin recorrido GPS y con un identificador aleatorio de instalación.
 */
object TelemetryUploader {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private const val MAX_QUEUED = 30
    private var client: HttpClient? = null
    private val lock = SynchronizedLock()

    private fun http(): HttpClient = client ?: createGroupHttpClient().also { client = it }
    private fun queuePath() = PlatformPaths.getAppDataDir() + "/telemetry_queue.json"
    private fun sentCrashPath() = PlatformPaths.getAppDataDir() + "/telemetry_crash_sent.txt"

    fun newInstallId(): String {
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        return (1..16).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    fun regionOf(latitude: Double?, longitude: Double?): String {
        if (latitude == null || longitude == null) return "?"
        val lat = (latitude * 10.0).roundToInt() / 10.0
        val lon = (longitude * 10.0).roundToInt() / 10.0
        return "$lat,$lon"
    }

    private fun loadQueue(): MutableList<String> = lock.withLock {
        try {
            TileDiskStorage.readBytes(queuePath())?.decodeToString()?.let { json.decodeFromString<List<String>>(it) }?.toMutableList()
                ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    private fun saveQueue(items: List<String>) = lock.withLock {
        try {
            TileDiskStorage.writeBytes(queuePath(), json.encodeToString(items.takeLast(MAX_QUEUED)).encodeToByteArray())
        } catch (_: Exception) {}
    }

    private suspend fun post(endpoint: String, payload: String): Boolean = try {
        withTimeoutOrNull(15_000L) {
            val resp = http().post(endpoint) {
                contentType(ContentType.Application.Json)
                headers { append(HttpHeaders.UserAgent, "EnduLink-Telemetry") }
                setBody(payload)
            }
            // Apps Script ejecuta doPost y responde 302: lo damos por recibido
            resp.status.value in 200..399
        } ?: false
    } catch (_: Exception) {
        false
    }

    suspend fun enqueueAndFlush(endpoint: String, summary: UsageSummary) {
        val q = loadQueue()
        q.add(json.encodeToString(summary))
        saveQueue(q)
        flush(endpoint)
    }

    suspend fun flush(endpoint: String) {
        if (endpoint.isBlank()) return
        val q = loadQueue()
        if (q.isEmpty()) return
        val remaining = mutableListOf<String>()
        for (item in q) {
            if (!post(endpoint, item)) remaining.add(item)
        }
        saveQueue(remaining)
    }

    /** Envía el último cierre inesperado una sola vez (no lo borra: el usuario puede seguir mandándolo en un reporte). */
    suspend fun sendCrashIfNew(endpoint: String, installId: String, crashLog: String) {
        if (endpoint.isBlank() || crashLog.isBlank()) return
        val signature = crashLog.hashCode().toString()
        val already = try { TileDiskStorage.readBytes(sentCrashPath())?.decodeToString() } catch (_: Exception) { null }
        if (already == signature) return
        val payload = json.encodeToString(
            CrashSummary(
                installId = installId,
                appVersion = PlatformAppUpdater.getAppVersionName(),
                platform = getPlatformName(),
                crashLog = crashLog.take(4000)
            )
        )
        if (post(endpoint, payload)) {
            try { TileDiskStorage.writeBytes(sentCrashPath(), signature.encodeToByteArray()) } catch (_: Exception) {}
        }
    }
}

/** Acumula los datos de una "sesión de ruta" para el resumen anónimo (capa 2). */
class RideSessionTracker {
    var active = false
        private set
    private var startedAtMs = 0L
    private var startKm = 0.0
    private var batteryStart = -1
    private var tftConnected = false
    private var tftFirstSearchMs = 0L
    private var tftSecondsToConnect: Int? = null
    var tftDisconnects = 0
    var routeCalcFailures = 0
    var offlineDownloadFailures = 0
    val features = LinkedHashSet<String>()
    private var lastActiveMs = 0L

    fun markActive(nowMs: Long, tripKm: Double, batteryPct: Int) {
        if (!active) {
            active = true
            startedAtMs = nowMs
            startKm = tripKm
            batteryStart = batteryPct
            tftConnected = false
            tftFirstSearchMs = 0L
            tftSecondsToConnect = null
            tftDisconnects = 0
            routeCalcFailures = 0
            offlineDownloadFailures = 0
            features.clear()
        }
        lastActiveMs = nowMs
    }

    fun onTftSearching(nowMs: Long) {
        if (tftFirstSearchMs == 0L) tftFirstSearchMs = nowMs
    }

    fun onTftConnected(nowMs: Long) {
        if (!tftConnected) {
            tftConnected = true
            if (tftFirstSearchMs > 0L) tftSecondsToConnect = ((nowMs - tftFirstSearchMs) / 1000L).toInt()
        }
    }

    fun idleFor(nowMs: Long): Long = if (active) nowMs - lastActiveMs else 0L

    fun finish(nowMs: Long, tripKm: Double, batteryPct: Int, installId: String, region: String): UsageSummary? {
        if (!active) return null
        active = false
        val minutes = ((lastActiveMs - startedAtMs) / 60_000L).toInt()
        if (minutes < 2) return null
        val started = Instant.fromEpochMilliseconds(startedAtMs).toLocalDateTime(TimeZone.currentSystemDefault())
        return UsageSummary(
            installId = installId,
            appVersion = PlatformAppUpdater.getAppVersionName(),
            platform = getPlatformName(),
            startedAt = "${started.date} ${started.hour.toString().padStart(2, '0')}:00",
            durationMin = minutes,
            km = ((tripKm - startKm).coerceAtLeast(0.0) * 10.0).roundToInt() / 10.0,
            region = region,
            tftConnected = tftConnected,
            tftSecondsToConnect = tftSecondsToConnect,
            tftDisconnects = tftDisconnects,
            batteryStartPct = batteryStart,
            batteryEndPct = batteryPct,
            routeCalcFailures = routeCalcFailures,
            offlineDownloadFailures = offlineDownloadFailures,
            featuresUsed = features.toList()
        )
    }
}
