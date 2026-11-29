package com.oscar.endulink.ui

import com.oscar.endulink.bike.BikeInput
import com.oscar.endulink.bike.BikeState
import com.oscar.endulink.group.GroupMember
import com.oscar.endulink.group.RiderStatus
import com.oscar.endulink.platform.BugReportManager
import com.oscar.endulink.platform.PhoneNotificationCenter
import com.oscar.endulink.platform.PlatformAppUpdater
import com.oscar.endulink.platform.RiderTelemetry
import com.oscar.endulink.platform.SynchronizedLock
import com.oscar.endulink.platform.withLock
import com.oscar.endulink.platform.TftNotificationCategory
import com.oscar.endulink.platform.getPlatformBatteryStatus
import com.oscar.endulink.platform.getPlatformName
import com.oscar.endulink.ride.BikeButtonAction
import com.oscar.endulink.ride.BikeButtonBinding
import com.oscar.endulink.ride.BikeButtonInterpreter
import com.oscar.endulink.ride.DaylightCalculator
import com.oscar.endulink.ride.EmergencySms
import com.oscar.endulink.ride.FallAlarmPlayer
import com.oscar.endulink.ride.FallAlertState
import com.oscar.endulink.ride.FallDetector
import com.oscar.endulink.ride.LearnedButton
import com.oscar.endulink.ride.MotionSensorSource
import com.oscar.endulink.ride.PlatformCallObserver
import com.oscar.endulink.ride.RideInfoHub
import com.oscar.endulink.ride.RideLog
import com.oscar.endulink.ride.RideSessionTracker
import com.oscar.endulink.ride.RouteProgressCalculator
import com.oscar.endulink.ride.SlopeAheadCalculator
import com.oscar.endulink.ride.TelemetryUploader
import com.oscar.endulink.ride.TripComputer
import com.oscar.endulink.ride.TripStore
import com.oscar.endulink.ride.VoiceAlertManager
import com.oscar.endulink.ride.VoiceAlertType
import com.oscar.endulink.ride.WeatherService
import com.oscar.endulink.ride.createPlatformVoiceOutput
import com.oscar.endulink.ride.shareTextFile
import com.oscar.endulink.trail.AppDisplaySettings
import com.oscar.endulink.trail.GeoCoord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

/**
 * Coordina las funciones de ruta añadidas en la v0.5.0: tiempo, luz y modo noche, ordenador de viaje,
 * barra de progreso, pendiente que viene, avisos por voz, detección de caída, botones del manillar,
 * llamadas y batería en el TFT, y registros de diagnóstico.
 * Publica todo en [RideInfoHub], que leen el HUD del móvil y el TFT.
 */
class RideFeaturesController(
    private val controller: EnduController,
    private val scope: CoroutineScope
) {
    private fun now() = Clock.System.now().toEpochMilliseconds()
    private val settings: AppDisplaySettings get() = controller.appDisplaySettings.value

    // ---- Ordenador de viaje
    private val trip = TripComputer(TripStore.load())
    private var lastTripSaveMs = 0L
    private var lastTripPublishMs = 0L

    // ---- Tiempo
    private var weatherFetching = false
    private var lastWeatherAttemptMs = 0L
    private var lastWeatherCoord: GeoCoord? = null
    private var announcedRainStartMs: Long? = null

    // ---- Luz
    private var lastDaylightMs = 0L
    private var wasDaylightWarning = false
    private var daylightAnnouncedForSunset: Long? = null

    // ---- Progreso y pendiente
    private var lastProgressFraction: Float? = null
    private var lastSlopeVoiceMs = 0L
    private var lastSlopeVoiceKey = -1

    // ---- Voz
    val voice = VoiceAlertManager(createPlatformVoiceOutput()) { settings.voice }
    private var lastTurnBase: String? = null
    private var lastTurnNowBase: String? = null
    private var wasOffTrack = false
    private val groupAlertsSpoken = HashMap<String, Pair<RiderStatus, String>>()
    private var lastBikeState: BikeState = BikeState.CLOSED

    // ---- Caída
    private val fallDetector = FallDetector(settings.fall.sensitivity)
    /** El acelerómetro llama desde su propio hilo: todo acceso al detector pasa por este cerrojo. */
    private val fallLock = SynchronizedLock()
    private val motion = MotionSensorSource()
    private var motionRunning = false
    private var fallCountdownJob: kotlinx.coroutines.Job? = null

    // ---- Botones
    private val buttons = BikeButtonInterpreter()
    private var pendingLearn: Pair<BikeButtonAction, Boolean>? = null
    private val _learningAction = MutableStateFlow<Pair<BikeButtonAction, Boolean>?>(null)
    val learningAction: StateFlow<Pair<BikeButtonAction, Boolean>?> = _learningAction.asStateFlow()
    private val _lastButtonEvent = MutableStateFlow<String?>(null)
    val lastButtonEvent: StateFlow<String?> = _lastButtonEvent.asStateFlow()

    // ---- Batería
    private var lastBatteryCheckMs = 0L
    private var battery20Warned = false
    private var battery10Warned = false

    // ---- Diagnóstico
    private val session = RideSessionTracker()
    private var lastGpsLogMs = 0L
    private var lastBatteryLogMs = 0L
    private var lastEncoderLogMs = 0L

    init {
        RideLog.load()
        RideLog.enabled = settings.diagnostics.rideLogEnabled
        WeatherService.loadCached()?.let { cached -> RideInfoHub.update { it.copy(weather = cached) } }
        RideInfoHub.update { it.copy(settings = settings.ride, trip = trip.current) }
        if (settings.diagnostics.installId.isBlank()) {
            controller.updateAppDisplaySettings { it.copy(diagnostics = it.diagnostics.copy(installId = TelemetryUploader.newInstallId())) }
        }
        if (settings.ride.callBannerOnTft) PlatformCallObserver.start()
        voice.onSpoken = { type, text -> RideLog.log("VOZ", "${type.label}: $text") }
        RideLog.log("APP", "Inicio EnduLink v${PlatformAppUpdater.getAppVersionName()} (${getPlatformName()})")

        scope.launch { mainLoop() }
        scope.launch {
            controller.appDisplaySettings.collect { s ->
                RideInfoHub.update { it.copy(settings = s.ride, nightFactor = if (s.ride.autoNightMode) it.daylight?.nightFactor ?: 0f else 0f) }
                RideLog.enabled = s.diagnostics.rideLogEnabled
                if (s.ride.callBannerOnTft) PlatformCallObserver.start()
                fallLock.withLock { fallDetector.setSensitivity(s.fall.sensitivity) }
                lastDaylightMs = 0L
            }
        }
        scope.launch {
            controller.isOffGpxTrack.collect { off -> onOffTrackChanged(off) }
        }
        scope.launch {
            controller.bikeState.collect { st -> onBikeStateChanged(st) }
        }
        scope.launch {
            controller.groupManager.members.collect { members -> onGroupMembers(members) }
        }
        scope.launch(Dispatchers.Default) { sendCrashIfEnabled() }
    }

    // =====================================================================
    // Bucle principal (1 s)
    // =====================================================================

    private suspend fun mainLoop() {
        var tick = 0L
        while (scope.isActive) {
            val nowMs = now()
            val rider = controller.riderTelemetry.value
            try {
                updateDaylight(nowMs, rider)
                maybeFetchWeather(nowMs, rider)
                checkRain(nowMs)
                checkBattery(nowMs)
                updateFallSensor()
                fallLock.withLock { fallDetector.poll(nowMs) }?.let { onFallDetected(it) }
                pollButtonLearning(nowMs)
                if (tick % 5 == 0L) voice.tick(nowMs)
                autoRecenter(nowMs)
                updateSession(nowMs, rider)
                logPeriodic(nowMs, rider)
                if (tick % 30 == 0L) RideLog.flush()
            } catch (_: Exception) {
            }
            tick++
            delay(1000L)
        }
    }

    // =====================================================================
    // GPS: viaje, progreso, pendiente, giros, caída
    // =====================================================================

    fun onTelemetry(t: RiderTelemetry) {
        val nowMs = now()
        val pos = t.coordinate ?: return
        fallLock.withLock { fallDetector.onSpeed(t.speedKmh, nowMs) }
        val acc = if (t.horizontalAccuracyM > 0) t.horizontalAccuracyM else 10.0
        if (trip.onSample(pos, t.altitudeM, t.speedKmh, acc, nowMs) && nowMs - lastTripPublishMs >= 1000L) {
            lastTripPublishMs = nowMs
            RideInfoHub.update { it.copy(trip = trip.current) }
        }
        if (nowMs - lastTripSaveMs >= 30_000L) {
            lastTripSaveMs = nowMs
            TripStore.save(trip.current)
        }
        updateProgressAndSlope(nowMs)
        announceTurns(nowMs, pos)
    }

    fun resetTrip() {
        trip.reset(now())
        TripStore.save(trip.current)
        RideInfoHub.update { it.copy(trip = trip.current) }
        RideLog.log("VIAJE", "Ordenador de viaje reiniciado")
    }

    private fun updateProgressAndSlope(nowMs: Long) {
        val rs = settings.ride
        val route = controller.selectedRoute?.takeIf { it.isVisible }
        val followingGpx = controller.isNavigating.value && route != null && controller.destinationRoadRoute == null
        if (!followingGpx || route == null) {
            lastProgressFraction = null
            if (RideInfoHub.current.progress != null || RideInfoHub.current.slope != null) {
                RideInfoHub.update { it.copy(progress = null, slope = null) }
            }
            return
        }
        // Durante el enlace por carretera la barra muestra el track a 0 (solo cuenta el track GPX)
        val onApproach = controller.approachRoadRoute.value != null
        val remaining = if (onApproach) null else controller.trackProgress.value?.remainingKm
        val progress = if (rs.showProgressBar) {
            RouteProgressCalculator.compute(route, remaining, controller.isOffGpxTrack.value, lastProgressFraction)
        } else null
        if (progress != null && !progress.isOffTrack) lastProgressFraction = progress.fraction

        val slope = if (rs.showSlopeWarning && !onApproach && remaining != null) {
            SlopeAheadCalculator.find(route, route.totalDistanceKm - remaining, rs.slopeThresholdPct)
        } else null
        RideInfoHub.update { it.copy(progress = progress, slope = slope) }

        if (slope != null) {
            val farEnough = slope.segmentKey !in (lastSlopeVoiceKey - 3)..(lastSlopeVoiceKey + 8)
            if (farEnough && nowMs - lastSlopeVoiceMs > 45_000L) {
                lastSlopeVoiceMs = nowMs
                lastSlopeVoiceKey = slope.segmentKey
                voice.announce(VoiceAlertType.SLOPE, slope.spokenText, nowMs, dedupeKey = "slope_${slope.segmentKey}")
                RideLog.log("PENDIENTE", slope.phoneText)
            }
        }
    }

    private fun announceTurns(nowMs: Long, pos: GeoCoord) {
        if (!controller.isNavigating.value) return
        val road = controller.destinationRoadRoute ?: controller.approachRoadRoute.value ?: return
        val instr = road.currentInstruction(pos) ?: return
        val isNow = instr.startsWith("Ahora: ")
        val base = instr.substringAfter(" · ", instr).removePrefix("Ahora: ").trim()
        if (base.isBlank()) return
        if (isNow) {
            if (lastTurnNowBase != base) {
                lastTurnNowBase = base
                voice.announce(VoiceAlertType.TURN, "Ahora, $base", nowMs, dedupeKey = "turn_now_$base", minGapMs = 20_000L)
            }
        } else if (lastTurnBase != base) {
            val meters = Regex("A (\\d+) m").find(instr)?.groupValues?.get(1)?.toIntOrNull()
            if (meters == null || meters <= 500) {
                lastTurnBase = base
                val spoken = if (meters != null) "En $meters metros, $base" else base
                voice.announce(VoiceAlertType.TURN, spoken, nowMs, dedupeKey = "turn_$base", minGapMs = 20_000L)
            }
        }
    }

    private fun onOffTrackChanged(off: Boolean) {
        val nowMs = now()
        if (off && !wasOffTrack) {
            val meters = controller.trackProgress.value?.offTrackMeters?.roundToInt()
            val text = if (meters != null) "Fuera del track. Estás a $meters metros de la ruta" else "Fuera del track"
            voice.announcePersistent(VoiceAlertType.OFF_TRACK, "off_track", text, nowMs)
            RideLog.log("NAV", "Fuera del track (${meters ?: "?"} m)")
        } else if (!off && wasOffTrack) {
            voice.resolve("off_track", "De vuelta en el track", nowMs)
            RideLog.log("NAV", "De vuelta en el track")
        }
        wasOffTrack = off
    }

    // =====================================================================
    // Luz y modo noche
    // =====================================================================

    private fun formatHm(ms: Long): String {
        val t = Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.currentSystemDefault())
        return "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
    }

    private fun updateDaylight(nowMs: Long, rider: RiderTelemetry) {
        if (nowMs - lastDaylightMs < 30_000L) return
        val pos = rider.coordinate ?: controller.mapCenter.value
        lastDaylightMs = nowMs
        val rs = settings.ride
        val info = DaylightCalculator.compute(nowMs, pos.latitude, pos.longitude, rs.daylightWarnMinutes)
        RideInfoHub.update {
            it.copy(daylight = info, nightFactor = if (rs.autoNightMode) info.nightFactor else 0f)
        }
        if (rs.showDaylight && info.isWarning && !wasDaylightWarning && info.sunsetMs != null &&
            daylightAnnouncedForSunset != info.sunsetMs && (info.minutesToSunset ?: 0) > 0
        ) {
            daylightAnnouncedForSunset = info.sunsetMs
            val mins = info.minutesToSunset ?: 0
            controller.showStatusBanner("Queda ${DaylightCalculator.formatRemaining(mins)} de luz · Ocaso ${formatHm(info.sunsetMs)}")
            voice.announce(
                VoiceAlertType.DAYLIGHT,
                "Queda ${spokenDuration(mins)} de luz. El sol se pone a las ${formatHm(info.sunsetMs)}",
                nowMs,
                dedupeKey = "daylight_${info.sunsetMs}",
                minGapMs = 6 * 3600_000L
            )
            RideLog.log("LUZ", "Aviso de luz: quedan $mins min (ocaso ${formatHm(info.sunsetMs)})")
        }
        wasDaylightWarning = info.isWarning
    }

    private fun spokenDuration(minutes: Int): String = when {
        minutes >= 60 && minutes % 60 == 0 -> if (minutes == 60) "una hora" else "${minutes / 60} horas"
        minutes >= 60 -> "${minutes / 60} hora${if (minutes >= 120) "s" else ""} y ${minutes % 60} minutos"
        else -> "$minutes minutos"
    }

    // =====================================================================
    // Tiempo y lluvia
    // =====================================================================

    private fun maybeFetchWeather(nowMs: Long, rider: RiderTelemetry) {
        val rs = settings.ride
        if (!rs.showWeather && !rs.showRainWarning) return
        if (weatherFetching) return
        val pos = rider.coordinate ?: return
        val cached = RideInfoHub.current.weather
        val moved = lastWeatherCoord?.let { it.distanceTo(pos) > 7_000.0 } ?: true
        val stale = cached == null || nowMs - cached.fetchedAtMs > 15 * 60_000L
        if (!(stale || moved)) return
        if (nowMs - lastWeatherAttemptMs < 3 * 60_000L) return
        lastWeatherAttemptMs = nowMs
        weatherFetching = true
        scope.launch(Dispatchers.Default) {
            try {
                val snap = WeatherService.fetch(pos.latitude, pos.longitude, nowMs)
                if (snap != null) {
                    lastWeatherCoord = pos
                    RideInfoHub.update { it.copy(weather = snap) }
                    RideLog.log("TIEMPO", "${snap.roundedTemp} °C · ${snap.description}${snap.rainEtaMinutes?.let { m -> " · lluvia en $m min" } ?: ""}")
                }
            } finally {
                weatherFetching = false
            }
        }
    }

    private fun checkRain(nowMs: Long) {
        if (!settings.ride.showRainWarning) return
        val w = RideInfoHub.current.weather ?: return
        val start = w.rainStartMs ?: return
        val eta = w.rainEtaAt(nowMs) ?: return
        if (eta > 120 || w.ageMinutes(nowMs) > 90) return
        val key = start / (15 * 60_000L)
        if (announcedRainStartMs == key) return
        announcedRainStartMs = key
        val text = if (eta <= 0) "Está lloviendo en tu zona" else "Lluvia prevista en $eta minutos"
        controller.showStatusBanner(if (eta <= 0) "🌧️ Lloviendo en tu zona" else "🌧️ Lluvia en ~$eta min")
        voice.announce(VoiceAlertType.RAIN, text, nowMs, dedupeKey = "rain_$key", minGapMs = 3600_000L)
    }

    // =====================================================================
    // Batería del móvil
    // =====================================================================

    private fun checkBattery(nowMs: Long) {
        if (nowMs - lastBatteryCheckMs < 60_000L) return
        lastBatteryCheckMs = nowMs
        val b = getPlatformBatteryStatus()
        if (b.percentage < 0) return
        if (b.isCharging || b.percentage >= 25) {
            battery20Warned = false
            battery10Warned = false
            return
        }
        if (!settings.ride.batteryLowAlerts) return
        val level = when {
            b.percentage <= 10 && !battery10Warned -> 10
            b.percentage <= 20 && !battery20Warned -> 20
            else -> return
        }
        if (level == 10) battery10Warned = true
        battery20Warned = true
        PhoneNotificationCenter.postNotification(
            appName = "Batería del móvil",
            title = "Batería al ${b.percentage}%",
            text = if (level == 10) "Conecta el móvil a la moto si puedes" else "Batería baja",
            category = TftNotificationCategory.ALERT,
            accentArgb = if (level == 10) 0xFFFF453AL else 0xFFFF9F0AL,
            durationSeconds = 8,
            key = "battery_$level",
            bypassDedupe = true
        )
        voice.announce(VoiceAlertType.PHONE_BATTERY, "Batería del móvil al ${b.percentage} por ciento", nowMs, dedupeKey = "battery_$level", minGapMs = 3600_000L)
        RideLog.log("BAT", "Aviso de batería baja: ${b.percentage}%")
    }

    // =====================================================================
    // Grupo y TFT (voz)
    // =====================================================================

    private fun onGroupMembers(members: List<GroupMember>) {
        val nowMs = now()
        val ids = HashSet<String>()
        for (m in members) {
            ids.add(m.id)
            if (m.hasActiveTftAlert) {
                val cur = m.status to m.statusMessage
                if (groupAlertsSpoken[m.id] != cur) {
                    groupAlertsSpoken[m.id] = cur
                    val what = when (m.status) {
                        RiderStatus.SOS -> "pide ayuda, SOS"
                        RiderStatus.MECHANICAL -> "tiene una avería"
                        RiderStatus.STOPPED_WAIT -> "pide que le esperéis"
                        else -> "dice"
                    }
                    val msg = if (m.statusMessage.isNotBlank()) ". ${m.statusMessage}" else ""
                    voice.announce(VoiceAlertType.GROUP, "${m.name} $what$msg", nowMs, dedupeKey = "grp_${m.id}_${m.status.raw}_${m.statusMessage}", minGapMs = 30_000L)
                }
            } else {
                groupAlertsSpoken.remove(m.id)
            }
        }
        groupAlertsSpoken.keys.retainAll(ids)
    }

    private fun onBikeStateChanged(st: BikeState) {
        val nowMs = now()
        val prev = lastBikeState
        lastBikeState = st
        RideLog.log("TFT", "Estado: ${st.title}")
        when {
            st == BikeState.SHOWING && prev != BikeState.SHOWING -> {
                session.onTftConnected(nowMs)
                voice.resolve("bike_lost", null, nowMs)
                voice.announce(VoiceAlertType.BIKE_CONNECTION, "Pantalla de la moto conectada", nowMs, minGapMs = 120_000L)
            }
            (prev == BikeState.SHOWING || prev == BikeState.GREETED) && st == BikeState.LISTENING -> {
                session.tftDisconnects++
                voice.announce(VoiceAlertType.BIKE_CONNECTION, "Conexión con la pantalla de la moto perdida", nowMs, minGapMs = 60_000L)
            }
            st == BikeState.LISTENING -> session.onTftSearching(nowMs)
            else -> Unit
        }
    }

    // =====================================================================
    // Detección de caída
    // =====================================================================

    private fun isRidingContext(): Boolean {
        val bs = controller.bikeState.value
        return controller.isNavigating.value || controller.isRecording.value ||
            bs == BikeState.SHOWING || bs == BikeState.GREETED ||
            controller.groupManager.activeRoomCode.value != null
    }

    private fun updateFallSensor() {
        val shouldRun = settings.fall.enabled && isRidingContext()
        if (shouldRun && !motionRunning) {
            motionRunning = motion.start { g, ts -> fallLock.withLock { fallDetector.onAcceleration(g, ts) } }
            if (motionRunning) RideLog.log("CAIDA", "Detección de caída activa (${settings.fall.sensitivity.label}${if (settings.fall.testMode) ", modo prueba" else ""})")
        } else if (!shouldRun && motionRunning) {
            motion.stop()
            motionRunning = false
            fallLock.withLock { fallDetector.reset() }
        }
    }

    private fun onFallDetected(ev: FallDetector.Event) {
        val fs = settings.fall
        val detail = "pico ${(ev.peakG * 10).roundToInt() / 10.0} g a ${ev.speedBeforeKmh.roundToInt()} km/h"
        if (fs.testMode) {
            RideLog.log("CAIDA", "MODO PRUEBA: se habría activado la alarma de caída ($detail)")
            controller.showStatusBanner("Modo prueba: habría saltado la alarma de caída")
            return
        }
        RideLog.log("CAIDA", "Posible caída detectada ($detail): empieza la cuenta atrás")
        startFallCountdown(fs.countdownSeconds)
    }

    /** Para probar la alarma desde ajustes sin caerse. */
    fun simulateFall() {
        RideLog.log("CAIDA", "Prueba manual de la alarma de caída")
        startFallCountdown(settings.fall.countdownSeconds, isTest = true)
    }

    private fun startFallCountdown(total: Int, isTest: Boolean = false) {
        if (fallCountdownJob?.isActive == true) return
        FallAlarmPlayer.start()
        fallCountdownJob = scope.launch {
            var left = total
            while (left > 0 && isActive) {
                RideInfoHub.update { it.copy(fallAlert = FallAlertState(left, total)) }
                if (left == total || left % 15 == 0) {
                    voice.announce(
                        VoiceAlertType.FALL,
                        "Posible caída. Toca la pantalla o pulsa un botón para cancelar. Quedan $left segundos",
                        now(),
                        dedupeKey = "fall_$left",
                        minGapMs = 5_000L
                    )
                }
                delay(1000L)
                left--
            }
            if (isActive) {
                FallAlarmPlayer.stop()
                RideInfoHub.update { it.copy(fallAlert = null) }
                if (isTest) {
                    controller.showStatusBanner("Prueba terminada: en una caída real ahora se enviaría el aviso")
                } else {
                    sendFallAlert()
                }
            }
        }
    }

    fun cancelFallAlarm() {
        if (fallCountdownJob?.isActive != true) return
        fallCountdownJob?.cancel()
        fallCountdownJob = null
        FallAlarmPlayer.stop()
        RideInfoHub.update { it.copy(fallAlert = null) }
        RideInfoHub.showTftToast("ESTOY BIEN", 0xFF30D158L, now())
        controller.showStatusBanner("Alarma de caída cancelada")
        voice.announce(VoiceAlertType.FALL, "Alarma cancelada", now(), minGapMs = 1_000L)
        RideLog.log("CAIDA", "Alarma cancelada por el usuario")
    }

    val isFallCountdownActive: Boolean get() = fallCountdownJob?.isActive == true

    private fun sendFallAlert() {
        val fs = settings.fall
        val pos = controller.riderTelemetry.value.coordinate
        val sent = mutableListOf<String>()
        if (fs.notifyGroup && controller.groupManager.activeRoomCode.value != null) {
            controller.groupManager.setMyStatus(RiderStatus.SOS, "Posible caída")
            sent.add("grupo")
        }
        if (fs.sendSms && fs.emergencyContactPhone.isNotBlank()) {
            val name = controller.groupManager.config.value.nickname.ifBlank { "el piloto" }
            val where = pos?.let { "https://maps.google.com/?q=${it.latitude},${it.longitude}" } ?: "ubicación desconocida"
            val text = "EnduLink: posible caída de $name. No ha cancelado la alarma. Ubicación: $where"
            if (EmergencySms.send(fs.emergencyContactPhone, text)) sent.add(if (EmergencySms.canSendAutomatically()) "SMS" else "SMS (pendiente de enviar)")
        }
        val summary = if (sent.isEmpty()) "No había a quién avisar (revisa los ajustes de caída)" else "Aviso de caída enviado: ${sent.joinToString(", ")}"
        controller.showStatusBanner(summary)
        RideLog.log("CAIDA", summary)
    }

    // =====================================================================
    // Botones del manillar
    // =====================================================================

    fun onBikeInput(input: BikeInput) {
        val nowMs = now()
        RideLog.log("BOTON", "tipo=${input.type} tecla=${input.key} x=${input.x} y=${input.y} slot=${input.slot}")
        _lastButtonEvent.value = "${BikeButtonInterpreter.describeCode(BikeButtonInterpreter.codeOf(input))} (tipo ${input.type})"
        // Cualquier pulsación o toque cancela la alarma de caída
        if (isFallCountdownActive) {
            cancelFallAlarm()
            return
        }
        val bs = settings.bikeButtons
        if (!bs.enabled && !buttons.isLearning) return
        val action = buttons.onInput(input, nowMs, bs.bindings) ?: return
        executeButtonAction(action)
    }

    fun startLearning(action: BikeButtonAction, longPress: Boolean) {
        pendingLearn = action to longPress
        _learningAction.value = pendingLearn
        buttons.startLearning()
    }

    fun cancelLearning() {
        pendingLearn = null
        _learningAction.value = null
        buttons.cancelLearning()
    }

    private fun pollButtonLearning(nowMs: Long) {
        val learned: LearnedButton = buttons.pollLearned(nowMs) ?: return
        val (action, long) = pendingLearn ?: return
        pendingLearn = null
        _learningAction.value = null
        if (long && !learned.supportsLongPress) {
            controller.showStatusBanner("Este botón no distingue pulsación larga: asignado como pulsación corta")
        }
        val binding = BikeButtonBinding(
            keyCode = learned.keyCode,
            longPress = long && learned.supportsLongPress,
            action = action,
            downType = learned.downType,
            upType = learned.upType
        )
        controller.updateAppDisplaySettings { s ->
            val others = s.bikeButtons.bindings.filterNot {
                it.action == action || (it.keyCode == binding.keyCode && it.longPress == binding.longPress)
            }
            // Si el botón aprende tipos de pulsar/soltar, los aplicamos a todas sus asignaciones
            val synced = others.map { if (it.keyCode == binding.keyCode) it.copy(downType = binding.downType, upType = binding.upType) else it }
            s.copy(bikeButtons = s.bikeButtons.copy(bindings = synced + binding))
        }
        controller.showStatusBanner("${learned.label} → ${action.label}${if (binding.longPress) " (larga)" else ""}")
        RideLog.log("BOTON", "Aprendido ${learned.label} (tipos ${learned.downType}/${learned.upType}) para ${action.label}")
    }

    fun removeBinding(binding: BikeButtonBinding) {
        controller.updateAppDisplaySettings { s ->
            s.copy(bikeButtons = s.bikeButtons.copy(bindings = s.bikeButtons.bindings - binding))
        }
    }

    private fun feedback(text: String) {
        if (settings.bikeButtons.showFeedbackOnTft) RideInfoHub.showTftToast(text, 0xFFFF6B00L, now())
    }

    fun executeButtonAction(action: BikeButtonAction) {
        RideLog.log("BOTON", "Acción: ${action.label}")
        when (action) {
            BikeButtonAction.ZOOM_IN, BikeButtonAction.ZOOM_OUT -> {
                val delta = if (action == BikeButtonAction.ZOOM_IN) 1 else -1
                val newOffset = (RideInfoHub.current.tftZoomOffset + delta).coerceIn(-4, 4)
                RideInfoHub.update { it.copy(tftZoomOffset = newOffset) }
                val cfg = controller.bikeMapConfig.value
                val level = (cfg.resolveEffectiveZoom(controller.riderTelemetry.value.speedKmh) + newOffset).coerceIn(5, 18)
                feedback("ZOOM $level")
            }
            BikeButtonAction.TOGGLE_AUTO_ZOOM -> {
                val enabled = !controller.bikeMapConfig.value.autoZoomBySpeed
                controller.setBikeAutoZoomBySpeed(enabled)
                RideInfoHub.update { it.copy(tftZoomOffset = 0) }
                feedback(if (enabled) "AUTO-ZOOM SI" else "AUTO-ZOOM NO")
            }
            BikeButtonAction.MARK_WAYPOINT -> {
                val t = Instant.fromEpochMilliseconds(now()).toLocalDateTime(TimeZone.currentSystemDefault())
                controller.addWaypoint("Punto ${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}", "flag")
                feedback("PUNTO MARCADO")
            }
            BikeButtonAction.RECENTER -> {
                controller.recenterMap()
                RideInfoHub.update { it.copy(tftZoomOffset = 0) }
                feedback("CENTRADO")
            }
            BikeButtonAction.CYCLE_INFO_BOX -> {
                val next = settings.ride.tftInfoBox.next()
                controller.updateAppDisplaySettings { it.copy(ride = it.ride.copy(tftInfoBox = next)) }
                feedback(next.tftLabel)
            }
            BikeButtonAction.CANCEL_FALL_ALARM -> cancelFallAlarm()
            BikeButtonAction.TOGGLE_REC -> {
                if (controller.isRecording.value) {
                    val t = Instant.fromEpochMilliseconds(now()).toLocalDateTime(TimeZone.currentSystemDefault())
                    controller.saveRecordedTrack("REC ${t.dayOfMonth}/${t.monthNumber} ${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}")
                    feedback("REC GUARDADO")
                } else {
                    controller.startRecording()
                    feedback("REC")
                }
            }
        }
    }

    // =====================================================================
    // Centrado automático
    // =====================================================================

    private fun autoRecenter(nowMs: Long) {
        val secs = settings.ride.autoRecenterSeconds
        if (secs <= 0 || !controller.isNavigating.value) return
        if (controller.followMode.value != MapFollowMode.FREE) return
        val last = controller.lastMapGestureMs
        if (last <= 0L || !controller.autoRecenterArmed) return
        if (nowMs - last >= secs * 1000L) controller.recenterMap()
    }

    // =====================================================================
    // Diagnóstico
    // =====================================================================

    fun onBikeMessage(command: UInt, body: ByteArray) {
        RideLog.log("MOTO", "Mensaje 0x${command.toString(16)}: ${RideLog.describeBytes(body)}")
    }

    fun onBikeLog(line: String) {
        if (line.contains("perdida", true) || line.contains("conect", true) || line.contains("se presenta", true) ||
            line.contains("serie", true) || line.contains("Primer fotograma", true)
        ) {
            RideLog.log("TFT", line)
        }
    }

    fun noteFeature(name: String) {
        session.features.add(name)
    }

    fun noteRouteCalcFailure() {
        session.routeCalcFailures++
        RideLog.log("RUTA", "Fallo al calcular ruta")
    }

    fun noteOfflineDownloadFailure() {
        session.offlineDownloadFailures++
    }

    private fun updateSession(nowMs: Long, rider: RiderTelemetry) {
        val active = isRidingContext()
        val tripKm = trip.current.distanceKm
        if (active) {
            session.markActive(nowMs, tripKm, getPlatformBatteryStatus().percentage)
            if (controller.isNavigating.value) session.features.add("navegacion")
            if (controller.isRecording.value) session.features.add("grabacion")
            if (controller.bikeState.value == BikeState.SHOWING) session.features.add("tft")
            if (controller.groupManager.activeRoomCode.value != null) session.features.add("grupo")
            if (settings.voice.enabled) session.features.add("voz")
            if (settings.fall.enabled) session.features.add(if (settings.fall.testMode) "caida_prueba" else "caida")
        } else if (session.active && session.idleFor(nowMs) > 5 * 60_000L) {
            finishSession(nowMs, rider)
        }
    }

    private fun finishSession(nowMs: Long, rider: RiderTelemetry) {
        val d = settings.diagnostics
        val summary = session.finish(
            nowMs,
            trip.current.distanceKm,
            getPlatformBatteryStatus().percentage,
            d.installId,
            TelemetryUploader.regionOf(rider.coordinate?.latitude, rider.coordinate?.longitude)
        ) ?: return
        RideLog.log("SESION", "Fin de ruta: ${summary.durationMin} min, ${summary.km} km, TFT ${if (summary.tftConnected) "sí" else "no"}, cortes ${summary.tftDisconnects}")
        if (d.usageSummaryEnabled && d.telemetryEndpointUrl.isNotBlank()) {
            scope.launch(Dispatchers.Default) { TelemetryUploader.enqueueAndFlush(d.telemetryEndpointUrl, summary) }
        }
    }

    private suspend fun sendCrashIfEnabled() {
        val d = settings.diagnostics
        if (!d.crashAutoSendEnabled || d.telemetryEndpointUrl.isBlank()) return
        val crash = BugReportManager.loadLastCrashLog() ?: return
        TelemetryUploader.sendCrashIfNew(d.telemetryEndpointUrl, d.installId, crash)
        if (d.usageSummaryEnabled) TelemetryUploader.flush(d.telemetryEndpointUrl)
    }

    private var batteryAtLastLog = -1
    private var batteryLogAtMs = 0L

    private fun logPeriodic(nowMs: Long, rider: RiderTelemetry) {
        if (!isRidingContext()) return
        if (nowMs - lastGpsLogMs >= 60_000L) {
            lastGpsLogMs = nowMs
            RideLog.log(
                "GPS",
                "precisión ${rider.horizontalAccuracyM.roundToInt()} m · ${rider.speedKmh.roundToInt()} km/h · alt ${rider.altitudeM.roundToInt()} m"
            )
        }
        if (nowMs - lastBatteryLogMs >= 5 * 60_000L) {
            lastBatteryLogMs = nowMs
            val b = getPlatformBatteryStatus()
            val perHour = if (batteryAtLastLog >= 0 && batteryLogAtMs > 0 && !b.isCharging) {
                val drop = batteryAtLastLog - b.percentage
                val hours = (nowMs - batteryLogAtMs) / 3_600_000.0
                if (hours > 0) " · ${(drop / hours).roundToInt()} %/h" else ""
            } else ""
            RideLog.log("BAT", "${b.percentage}%${if (b.isCharging) " (cargando)" else ""}$perHour")
            batteryAtLastLog = b.percentage
            batteryLogAtMs = nowMs
        }
        if (controller.bikeState.value == BikeState.SHOWING && nowMs - lastEncoderLogMs >= 60_000L) {
            lastEncoderLogMs = nowMs
            val st = controller.encoderStats.value
            RideLog.log("TFT", "vídeo ${st.fps.roundToInt()} fps · ${st.bitrateKbps} kbps · cola ${st.backlog}")
        }
    }

    fun exportRideLog() {
        RideLog.flush()
        val s = settings
        val header = buildString {
            appendLine("App: v${PlatformAppUpdater.getAppVersionName()} · ${getPlatformName()}")
            appendLine("Moto conectada: ${controller.bikeState.value.title}")
            appendLine("Voz: ${if (s.voice.enabled) "sí" else "no"} · Caída: ${if (s.fall.enabled) (if (s.fall.testMode) "modo prueba" else "activa") else "no"} (${s.fall.sensitivity.label})")
            appendLine("Botones asignados: ${s.bikeButtons.bindings.joinToString { "${BikeButtonInterpreter.describeCode(it.keyCode)}${if (it.longPress) " larga" else ""}=${it.action.label}" }.ifBlank { "ninguno" }}")
        }
        val t = Instant.fromEpochMilliseconds(now()).toLocalDateTime(TimeZone.currentSystemDefault())
        val name = "endulink-registro-${t.year}${t.monthNumber.toString().padStart(2, '0')}${t.dayOfMonth.toString().padStart(2, '0')}-" +
            "${t.hour.toString().padStart(2, '0')}${t.minute.toString().padStart(2, '0')}.txt"
        shareTextFile(name, "text/plain", RideLog.export(header))
    }

    fun clearRideLog() {
        RideLog.clear()
        RideLog.flush()
    }

    fun testVoice(): Boolean = voice.test("Prueba de avisos por voz de EnduLink. Queda una hora de luz.")

    fun onAppStop() {
        TripStore.save(trip.current)
        val rider = controller.riderTelemetry.value
        if (session.active) finishSession(now(), rider)
        RideLog.log("APP", "Cierre de la app")
        RideLog.flush()
        if (motionRunning) {
            motion.stop()
            motionRunning = false
        }
    }
}
