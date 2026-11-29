package com.oscar.endulink.ride

import com.oscar.endulink.bike.BikeInput
import com.oscar.endulink.trail.GPXPoint
import com.oscar.endulink.trail.GPXRoute
import com.oscar.endulink.trail.GeoCoord
import com.oscar.endulink.trail.SettingsStore
import kotlinx.datetime.Instant
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SunAndDaylightTest {
    private val madridLat = 40.4168
    private val madridLon = -3.7038

    private fun ms(iso: String) = Instant.parse(iso).toEpochMilliseconds()

    @Test
    fun madridSummerSolsticeSunriseAndSunset() {
        val t = SunCalculator.timesFor(ms("2026-06-21T12:00:00Z"), madridLat, madridLon)
        val sunset = assertNotNull(t.sunsetMs)
        val sunrise = assertNotNull(t.sunriseMs)
        // Madrid: orto ~06:44 y ocaso ~21:48 hora peninsular (UTC+2)
        assertTrue(abs(sunset - ms("2026-06-21T19:48:00Z")) < 6 * 60_000L, "ocaso fuera de margen")
        assertTrue(abs(sunrise - ms("2026-06-21T04:44:00Z")) < 6 * 60_000L, "orto fuera de margen")
        val dusk = assertNotNull(t.civilDuskMs)
        assertTrue(dusk - sunset in 20 * 60_000L..45 * 60_000L, "el crepúsculo civil dura ~30 min")
    }

    @Test
    fun daylightWarningAndNightFactor() {
        val noon = DaylightCalculator.compute(ms("2026-06-21T11:00:00Z"), madridLat, madridLon, 60)
        assertFalse(noon.isWarning)
        assertEquals(0f, noon.nightFactor)

        val sunset = SunCalculator.timesFor(ms("2026-06-21T12:00:00Z"), madridLat, madridLon).sunsetMs!!
        val before = DaylightCalculator.compute(sunset - 30 * 60_000L, madridLat, madridLon, 60)
        assertTrue(before.isWarning)
        assertTrue(before.minutesToSunset in 29..31)
        assertTrue(before.nightFactor > 0f && before.nightFactor < 1f)

        val night = DaylightCalculator.compute(ms("2026-06-21T22:30:00Z"), madridLat, madridLon, 60)
        assertEquals(1f, night.nightFactor)
        val earlyMorning = DaylightCalculator.compute(ms("2026-06-21T02:00:00Z"), madridLat, madridLon, 60)
        assertEquals(1f, earlyMorning.nightFactor)
    }

    @Test
    fun nightTransitionIsGradualAndMonotonic() {
        val sunset = SunCalculator.timesFor(ms("2026-06-21T12:00:00Z"), madridLat, madridLon).sunsetMs!!
        var prev = -1f
        var maxStep = 0f
        var t = sunset - 70 * 60_000L
        while (t <= sunset + 40 * 60_000L) {
            val f = DaylightCalculator.compute(t, madridLat, madridLon, 60).nightFactor
            assertTrue(f >= prev - 1e-4f, "el factor de noche nunca retrocede al anochecer")
            if (prev >= 0f) maxStep = maxOf(maxStep, f - prev)
            prev = f
            t += 60_000L
        }
        // Cambio máximo por minuto pequeño: transición imperceptible
        assertTrue(maxStep < 0.03f, "paso por minuto demasiado grande: $maxStep")
    }

    @Test
    fun formatRemaining() {
        assertEquals("1 h 20 min", DaylightCalculator.formatRemaining(80))
        assertEquals("45 min", DaylightCalculator.formatRemaining(45))
        assertEquals("1H05", DaylightCalculator.formatRemainingTft(65))
    }
}

class TripComputerTest {
    private val start = GeoCoord(40.0, -3.0)
    private fun north(meters: Double) = GeoCoord(start.latitude + meters / 111_320.0, start.longitude)

    @Test
    fun accumulatesDistanceMovingTimeAndMaxSpeed() {
        val trip = TripComputer()
        for (i in 0..60) {
            trip.onSample(north(i * 10.0), 600.0, 36.0, 5.0, 1_000_000L + i * 1000L)
        }
        val s = trip.current
        assertTrue(abs(s.distanceM - 600.0) < 15.0, "distancia ${s.distanceM}")
        assertTrue(s.movingSeconds in 58..60)
        assertEquals(36.0, s.maxSpeedKmh)
        assertTrue(abs(s.avgMovingKmh - 36.0) < 2.0)
    }

    @Test
    fun ignoresGpsDriftWhenStopped() {
        val trip = TripComputer()
        for (i in 0..120) {
            val jitter = if (i % 2 == 0) 3.0 else -3.0
            trip.onSample(north(jitter), 600.0, 0.4, 8.0, 2_000_000L + i * 1000L)
        }
        assertTrue(trip.current.distanceM < 1.0, "deriva acumulada ${trip.current.distanceM}")
        assertEquals(0L, trip.current.movingSeconds)
    }

    @Test
    fun maxSpeedIgnoresSingleSpike() {
        val trip = TripComputer()
        val speeds = listOf(30.0, 31.0, 180.0, 32.0, 31.0)
        speeds.forEachIndexed { i, v -> trip.onSample(north(i * 9.0), 600.0, v, 5.0, 3_000_000L + i * 1000L) }
        assertTrue(trip.current.maxSpeedKmh < 40.0, "pico no filtrado: ${trip.current.maxSpeedKmh}")
    }

    @Test
    fun elevationGainWithHysteresis() {
        val trip = TripComputer()
        for (i in 0..20) trip.onSample(north(i * 10.0), 600.0 + i, 36.0, 5.0, 4_000_000L + i * 1000L)
        assertEquals(20.0, trip.current.elevationGainM)
        assertEquals(0.0, trip.current.elevationLossM)
    }

    @Test
    fun ignoresInaccurateFixes() {
        val trip = TripComputer()
        for (i in 0..10) trip.onSample(north(i * 10.0), 600.0, 36.0, 80.0, 5_000_000L + i * 1000L)
        assertEquals(0.0, trip.current.distanceM)
    }

    @Test
    fun doesNotLoseFractionalSecondsOfMovingTime() {
        // Muestras cada 1,9 s a 36 km/h (19 m): antes se sumaba 1 s por muestra y la media salía casi el doble
        val trip = TripComputer()
        for (i in 0..100) trip.onSample(north(i * 19.0), 600.0, 36.0, 5.0, 6_000_000L + i * 1900L)
        val s = trip.current
        assertTrue(s.movingSeconds in 188..190, "tiempo ${s.movingSeconds}")
        assertTrue(abs(s.avgMovingKmh - 36.0) < 2.0, "media ${s.avgMovingKmh}")
    }

    @Test
    fun positionJumpDoesNotInflateAverage() {
        // Va a 38 km/h y la posición salta 400 m en un segundo: ese tramo no debe contar
        val trip = TripComputer()
        var pos = 0.0
        for (i in 0..60) {
            pos += if (i == 30) 400.0 else 10.5
            trip.onSample(north(pos), 600.0, 38.0, 5.0, 7_000_000L + i * 1000L)
        }
        val s = trip.current
        assertTrue(s.distanceM < 700.0, "distancia ${s.distanceM}")
        assertTrue(s.avgMovingKmh <= s.maxSpeedKmh, "media ${s.avgMovingKmh} > máxima ${s.maxSpeedKmh}")
    }
}

class FallDetectorTest {
    private fun ridingThenImpact(detector: FallDetector, impactG: Double, speedBefore: Double): Long {
        var t = 0L
        repeat(10) {
            detector.onSpeed(speedBefore, t)
            t += 1000L
        }
        detector.onAcceleration(impactG, t)
        return t
    }

    @Test
    fun detectsImpactThenBrakeThenStillness() {
        val d = FallDetector(FallSensitivity.MEDIUM)
        var t = ridingThenImpact(d, 6.0, 30.0)
        t += 2000L
        d.onSpeed(0.5, t)
        var event: FallDetector.Event? = null
        val end = t + 26_000L
        while (t <= end && event == null) {
            d.onAcceleration(1.02, t)
            if (t % 1000L == 0L) d.onSpeed(0.3, t)
            event = d.poll(t)
            t += 100L
        }
        assertNotNull(event)
        assertTrue(event.speedBeforeKmh >= 30.0)
    }

    @Test
    fun jumpWhileRidingDoesNotTrigger() {
        val d = FallDetector(FallSensitivity.MEDIUM)
        var t = ridingThenImpact(d, 6.0, 30.0)
        repeat(30) {
            t += 1000L
            d.onSpeed(28.0, t)
            assertNull(d.poll(t))
        }
        assertEquals(FallDetector.Phase.IDLE, d.phase)
    }

    @Test
    fun impactWhileStoppedDoesNotTrigger() {
        val d = FallDetector(FallSensitivity.MEDIUM)
        ridingThenImpact(d, 8.0, 2.0)
        assertEquals(FallDetector.Phase.IDLE, d.phase)
    }

    @Test
    fun movingAroundAfterImpactCancels() {
        val d = FallDetector(FallSensitivity.MEDIUM)
        var t = ridingThenImpact(d, 6.0, 30.0)
        t += 1000L
        d.onSpeed(0.2, t)
        repeat(40) {
            t += 100L
            d.onAcceleration(2.0, t)
        }
        assertEquals(FallDetector.Phase.IDLE, d.phase)
    }

    @Test
    fun lowSensitivityNeedsStrongerImpact() {
        val d = FallDetector(FallSensitivity.LOW)
        ridingThenImpact(d, 4.8, 30.0)
        assertEquals(FallDetector.Phase.IDLE, d.phase)
    }
}

class RouteProgressAndSlopeTest {
    private fun route(points: List<GPXPoint>, total: Double) = GPXRoute(
        id = "r1",
        name = "Test",
        fileName = "test.gpx",
        points = points,
        waypoints = emptyList(),
        totalDistanceKm = total,
        elevationGainM = 0.0,
        importedAtEpochMs = 0L
    )

    @Test
    fun progressFractionAndFreezeWhenOffTrack() {
        val r = route(
            listOf(GPXPoint(40.0, -3.0, cumulativeKm = 0.0), GPXPoint(40.009, -3.0, cumulativeKm = 1.0), GPXPoint(40.018, -3.0, cumulativeKm = 2.0)),
            2.0
        )
        val p = assertNotNull(RouteProgressCalculator.compute(r, remainingKm = 1.5, isOffTrack = false, lastFraction = null))
        assertEquals(0.25f, p.fraction)
        assertEquals(25, p.percent)
        assertEquals("0.5 / 2 km", p.label)

        val frozen = assertNotNull(RouteProgressCalculator.compute(r, remainingKm = 0.2, isOffTrack = true, lastFraction = 0.25f))
        assertEquals(0.25f, frozen.fraction)

        val approach = assertNotNull(RouteProgressCalculator.compute(r, remainingKm = null, isOffTrack = false, lastFraction = null))
        assertEquals(0f, approach.fraction)
    }

    @Test
    fun findsRampAhead() {
        // Llano 300 m y luego +20 m en 100 m (20 %)
        val pts = ArrayList<GPXPoint>()
        for (i in 0..12) {
            val m = i * 50.0
            val ele = when {
                m <= 300.0 -> 500.0
                m <= 400.0 -> 500.0 + (m - 300.0) * 0.20
                else -> 520.0
            }
            pts.add(GPXPoint(40.0 + m / 111_320.0, -3.0, ele, cumulativeKm = m / 1000.0))
        }
        val r = route(pts, 0.6)
        val w = assertNotNull(SlopeAheadCalculator.find(r, doneKm = 0.0, thresholdPct = 12))
        assertTrue(w.isUphill)
        assertEquals(20, w.gradePct)
        assertTrue(w.distanceM in 250..300, "distancia ${w.distanceM}")
        assertTrue(w.phoneText.startsWith("Rampa 20 %"))

        assertNull(SlopeAheadCalculator.find(r, doneKm = 0.0, thresholdPct = 25))
    }

    @Test
    fun noSlopeWithoutElevation() {
        val pts = (0..10).map { GPXPoint(40.0 + it * 0.0005, -3.0, null, cumulativeKm = it * 0.05) }
        assertNull(SlopeAheadCalculator.find(route(pts, 0.5), 0.0, 10))
    }
}

class VoiceAlertManagerTest {
    private class FakeOutput(var headset: Boolean = true) : VoiceOutput {
        val spoken = mutableListOf<String>()
        override fun isHeadsetOutputActive() = headset
        override fun speak(text: String, beep: Boolean, rate: Float, volume: Float) {
            spoken.add(text)
        }
    }

    @Test
    fun respectsMasterSwitchPerTypeAndHeadset() {
        val out = FakeOutput()
        var s = VoiceSettings(enabled = false)
        val vm = VoiceAlertManager(out) { s }
        vm.announce(VoiceAlertType.RAIN, "Lluvia", 0L)
        assertTrue(out.spoken.isEmpty())

        s = VoiceSettings(enabled = true, disabledAlerts = setOf(VoiceAlertType.RAIN.id))
        vm.announce(VoiceAlertType.RAIN, "Lluvia", 1L)
        assertTrue(out.spoken.isEmpty())
        vm.announce(VoiceAlertType.SLOPE, "Rampa", 2L)
        assertEquals(listOf("Rampa"), out.spoken)

        out.headset = false
        vm.announce(VoiceAlertType.GROUP, "SOS", 3L)
        assertEquals(1, out.spoken.size, "sin intercomunicador no habla")
    }

    @Test
    fun allAlertsEnabledByDefaultWhenMasterOn() {
        val s = VoiceSettings(enabled = true)
        VoiceAlertType.entries.forEach { assertTrue(s.isAlertEnabled(it)) }
    }

    @Test
    fun persistentAlertRepeatsUpToMaxAndAnnouncesResolution() {
        val out = FakeOutput()
        val s = VoiceSettings(enabled = true, repeatIntervalMinutes = 1, maxRepeats = 2)
        val vm = VoiceAlertManager(out) { s }
        vm.announcePersistent(VoiceAlertType.OFF_TRACK, "off", "Fuera del track", 0L)
        vm.tick(30_000L)
        vm.tick(60_000L)
        vm.tick(120_000L)
        vm.tick(180_000L)
        vm.tick(240_000L)
        assertEquals(3, out.spoken.size)
        vm.resolve("off", "De vuelta en el track", 250_000L)
        assertEquals("De vuelta en el track", out.spoken.last())
    }

    @Test
    fun dedupeWithinGap() {
        val out = FakeOutput()
        val vm = VoiceAlertManager(out) { VoiceSettings(enabled = true) }
        vm.announce(VoiceAlertType.RAIN, "Lluvia", 0L, dedupeKey = "r", minGapMs = 60_000L)
        vm.announce(VoiceAlertType.RAIN, "Lluvia", 30_000L, dedupeKey = "r", minGapMs = 60_000L)
        vm.announce(VoiceAlertType.RAIN, "Lluvia", 61_000L, dedupeKey = "r", minGapMs = 60_000L)
        assertEquals(2, out.spoken.size)
    }
}

class BikeButtonInterpreterTest {
    private fun key(code: Int, type: Int) = BikeInput(type = type, x = 0, y = 0, slot = 0, key = code)

    @Test
    fun learnsPairedButtonAndDistinguishesLongPress() {
        val b = BikeButtonInterpreter()
        b.startLearning()
        assertNull(b.onInput(key(23, 0), 1000L, emptyList()))
        assertNull(b.onInput(key(23, 1), 1150L, emptyList()))
        val learned = assertNotNull(b.pollLearned(1200L))
        assertEquals(23, learned.keyCode)
        assertTrue(learned.supportsLongPress)

        val bindings = listOf(
            BikeButtonBinding(23, false, BikeButtonAction.ZOOM_IN, 0, 1),
            BikeButtonBinding(23, true, BikeButtonAction.MARK_WAYPOINT, 0, 1)
        )
        assertNull(b.onInput(key(23, 0), 5000L, bindings))
        assertEquals(BikeButtonAction.ZOOM_IN, b.onInput(key(23, 1), 5200L, bindings))
        assertNull(b.onInput(key(23, 0), 6000L, bindings))
        assertEquals(BikeButtonAction.MARK_WAYPOINT, b.onInput(key(23, 1), 6900L, bindings))
    }

    @Test
    fun singleEventButtonWithDebounce() {
        val b = BikeButtonInterpreter()
        b.startLearning()
        b.onInput(key(7, 0), 0L, emptyList())
        assertNull(b.pollLearned(500L))
        val learned = assertNotNull(b.pollLearned(1300L))
        assertFalse(learned.supportsLongPress)

        val bindings = listOf(BikeButtonBinding(7, false, BikeButtonAction.RECENTER))
        assertEquals(BikeButtonAction.RECENTER, b.onInput(key(7, 0), 2000L, bindings))
        assertNull(b.onInput(key(7, 0), 2100L, bindings))
        assertEquals(BikeButtonAction.RECENTER, b.onInput(key(7, 0), 2600L, bindings))
    }

    @Test
    fun touchIsReportedAsTouchCode() {
        val touch = BikeInput(type = 0, x = 120, y = 300, slot = 0, key = 0)
        assertEquals(BikeButtonInterpreter.TOUCH_CODE, BikeButtonInterpreter.codeOf(touch))
        assertEquals("Toque en pantalla", BikeButtonInterpreter.describeCode(BikeButtonInterpreter.TOUCH_CODE))
    }
}

class WeatherAndMiscTest {
    @Test
    fun parsesOpenMeteoWithRainAhead() {
        val now = 1_800_000_000_000L
        val t0 = now / 1000
        val body = """
            {"current":{"time":$t0,"temperature_2m":14.6,"apparent_temperature":12.1,"weather_code":3,"wind_speed_10m":18.0,"precipitation":0.0},
             "minutely_15":{"time":[$t0,${t0 + 900},${t0 + 1800},${t0 + 2700}],"precipitation":[0.0,0.0,0.4,1.0]},
             "hourly":{"time":[$t0],"precipitation_probability":[40]}}
        """.trimIndent()
        val w = assertNotNull(WeatherService.parse(body, 40.4, -3.7, now))
        assertEquals(15, w.roundedTemp)
        assertEquals("Nublado", w.description)
        assertEquals(30, w.rainEtaMinutes)
        assertEquals(20, w.rainEtaAt(now + 10 * 60_000L))
    }

    @Test
    fun parsesOpenMeteoWithoutRain() {
        val now = 1_800_000_000_000L
        val body = """{"current":{"temperature_2m":22.0,"weather_code":0,"precipitation":0.0}}"""
        val w = assertNotNull(WeatherService.parse(body, 40.4, -3.7, now))
        assertNull(w.rainEtaMinutes)
        assertNull(WeatherService.parse("{}", 0.0, 0.0, now))
    }

    @Test
    fun weatherUrlRoundsPosition() {
        val url = WeatherService.buildUrl(40.41678, -3.70379)
        assertTrue(url.contains("latitude=40.42"))
        assertTrue(url.contains("longitude=-3.7"))
    }

    @Test
    fun urlEncoding() {
        assertEquals("a%20b%26%C3%B1", UrlEncoding.encodeQueryValue("a b&ñ"))
    }

    @Test
    fun legacySettingsGetNewDefaults() {
        val legacy = """{"appDisplaySettings":{"hudFontScale":1.2}}"""
        val s = SettingsStore.decodeSettings(legacy).appDisplaySettings
        assertFalse(s.voice.enabled)
        assertFalse(s.fall.enabled)
        assertTrue(s.fall.testMode)
        assertTrue(s.ride.showWeather)
        assertEquals(60, s.ride.daylightWarnMinutes)
        assertEquals(15, s.ride.autoRecenterSeconds)
        assertFalse(s.diagnostics.usageSummaryEnabled)
        assertTrue(s.diagnostics.rideLogEnabled)
    }

    @Test
    fun missedCallVisibility() {
        val st = PhoneCallState(phase = CallPhase.IDLE, missedFrom = "Juan", missedAtMs = 1000L)
        assertEquals("Juan", PhoneCallMonitor.visibleMissed(st, 5000L))
        assertNull(PhoneCallMonitor.visibleMissed(st, 20_000L))
        assertEquals("02:05", PhoneCallMonitor.formatDuration(0L, 125_000L))
    }
}
