package com.oscar.endulink.ride

import com.oscar.endulink.group.createGroupHttpClient
import com.oscar.endulink.tiles.PlatformPaths
import com.oscar.endulink.tiles.TileDiskStorage
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.math.roundToInt

@Serializable
data class WeatherSnapshot(
    val temperatureC: Double,
    val apparentC: Double? = null,
    val weatherCode: Int = 0,
    val windKmh: Double? = null,
    val fetchedAtMs: Long,
    val latitude: Double,
    val longitude: Double,
    /** Minutos hasta que empiece a llover (0 = lloviendo ya). Null = sin lluvia prevista en ~2 h. */
    val rainEtaMinutes: Int? = null,
    /** Momento absoluto previsto de lluvia (para recalcular la cuenta atrás sin red). */
    val rainStartMs: Long? = null
) {
    fun ageMinutes(nowMs: Long): Long = ((nowMs - fetchedAtMs) / 60_000L).coerceAtLeast(0L)

    fun rainEtaAt(nowMs: Long): Int? {
        val start = rainStartMs ?: return null
        val eta = ((start - nowMs) / 60_000L).toInt()
        // Si el dato es muy antiguo o la lluvia ya debería haber pasado, no lo damos por bueno
        return if (eta < -60) null else eta.coerceAtLeast(0)
    }

    val roundedTemp: Int get() = temperatureC.roundToInt()

    val description: String get() = WeatherCodes.describe(weatherCode)
    val emoji: String get() = WeatherCodes.emoji(weatherCode)
}

object WeatherCodes {
    fun describe(code: Int): String = when (code) {
        0 -> "Despejado"
        1 -> "Casi despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55, 56, 57 -> "Llovizna"
        61, 63, 65, 66, 67 -> "Lluvia"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        85, 86 -> "Chubascos de nieve"
        95, 96, 99 -> "Tormenta"
        else -> "—"
    }

    fun emoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    fun isRain(code: Int): Boolean = code in 51..67 || code in 80..82 || code in 95..99
}

/**
 * Cliente de Open-Meteo (gratis, sin clave). Usa el cliente HTTP del grupo para que en Android
 * salga por datos móviles aunque el teléfono esté en el Wi-Fi sin Internet de la moto.
 * La posición se redondea a ~1 km antes de enviarla.
 */
object WeatherService {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var client: HttpClient? = null

    private fun http(): HttpClient = client ?: createGroupHttpClient().also { client = it }

    private fun cachePath(): String = PlatformPaths.getAppDataDir() + "/last_weather.json"

    fun loadCached(): WeatherSnapshot? = try {
        TileDiskStorage.readBytes(cachePath())?.decodeToString()?.let { json.decodeFromString<WeatherSnapshot>(it) }
    } catch (_: Exception) {
        null
    }

    private fun saveCached(snapshot: WeatherSnapshot) {
        try {
            TileDiskStorage.writeBytes(cachePath(), json.encodeToString(snapshot).encodeToByteArray())
        } catch (_: Exception) {}
    }

    internal fun buildUrl(latitude: Double, longitude: Double): String {
        val lat = (latitude * 100.0).roundToInt() / 100.0
        val lon = (longitude * 100.0).roundToInt() / 100.0
        return "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m,precipitation" +
            "&minutely_15=precipitation&forecast_minutely_15=10" +
            "&hourly=precipitation_probability&forecast_hours=3" +
            "&timeformat=unixtime&timezone=GMT"
    }

    suspend fun fetch(latitude: Double, longitude: Double, nowMs: Long): WeatherSnapshot? {
        return try {
            val text = withTimeoutOrNull(12_000L) {
                val resp = http().get(buildUrl(latitude, longitude)) {
                    headers {
                        append(HttpHeaders.UserAgent, "EnduLink-App")
                        append(HttpHeaders.Accept, "application/json")
                    }
                }
                if (resp.status != HttpStatusCode.OK) null else resp.bodyAsText()
            } ?: return null
            parse(text, latitude, longitude, nowMs)?.also { saveCached(it) }
        } catch (_: Exception) {
            null
        }
    }

    /** Interpreta la respuesta de Open-Meteo. Público para tests. */
    fun parse(body: String, latitude: Double, longitude: Double, nowMs: Long): WeatherSnapshot? {
        val root = try { json.parseToJsonElement(body).jsonObject } catch (_: Exception) { return null }
        val current = root["current"] as? JsonObject ?: return null
        val temp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull ?: return null
        val apparent = current["apparent_temperature"]?.jsonPrimitive?.doubleOrNull
        val code = current["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
        val wind = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull
        val currentPrecip = current["precipitation"]?.jsonPrimitive?.doubleOrNull ?: 0.0

        var rainStart: Long? = null
        if (currentPrecip >= 0.1 || WeatherCodes.isRain(code)) {
            rainStart = nowMs
        } else {
            val minutely = root["minutely_15"] as? JsonObject
            val times = (minutely?.get("time") as? JsonArray)?.mapNotNull { it.jsonPrimitive.longOrNull }
            val precip = (minutely?.get("precipitation") as? JsonArray)?.map { it.jsonPrimitive.doubleOrNull ?: 0.0 }
            if (times != null && precip != null) {
                for (i in times.indices) {
                    val tMs = times[i] * 1000L
                    if (tMs + 15 * 60_000L < nowMs) continue
                    if ((precip.getOrNull(i) ?: 0.0) >= 0.2) {
                        rainStart = maxOf(tMs, nowMs)
                        break
                    }
                }
            }
            if (rainStart == null) {
                val hourly = root["hourly"] as? JsonObject
                val hTimes = (hourly?.get("time") as? JsonArray)?.mapNotNull { it.jsonPrimitive.longOrNull }
                val probs = (hourly?.get("precipitation_probability") as? JsonArray)?.map { it.jsonPrimitive.intOrNull ?: 0 }
                if (hTimes != null && probs != null) {
                    for (i in hTimes.indices) {
                        val tMs = hTimes[i] * 1000L
                        if (tMs + 60 * 60_000L < nowMs) continue
                        if (tMs > nowMs + 150 * 60_000L) break
                        if ((probs.getOrNull(i) ?: 0) >= 70) {
                            rainStart = maxOf(tMs, nowMs)
                            break
                        }
                    }
                }
            }
        }

        return WeatherSnapshot(
            temperatureC = temp,
            apparentC = apparent,
            weatherCode = code,
            windKmh = wind,
            fetchedAtMs = nowMs,
            latitude = latitude,
            longitude = longitude,
            rainEtaMinutes = rainStart?.let { ((it - nowMs) / 60_000L).toInt().coerceAtLeast(0) },
            rainStartMs = rainStart
        )
    }
}
