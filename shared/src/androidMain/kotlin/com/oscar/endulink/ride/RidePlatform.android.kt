package com.oscar.endulink.ride

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telephony.PhoneStateListener
import android.telephony.SmsManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.oscar.endulink.bike.AndroidBikeKeysStorage
import com.oscar.endulink.platform.AndroidAppContext
import com.oscar.endulink.platform.showPlatformToast
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.sqrt

private fun appCtx(): Context? = AndroidAppContext.appContext ?: AndroidBikeKeysStorage.appContext

/** Lanzador de permisos que registra MainActivity (para pedir el permiso de SMS desde ajustes). */
object AndroidPermissionBridge {
    var requestPermissions: ((Array<String>) -> Unit)? = null
}

// ---------------------------------------------------------------- Voz

private class AndroidVoiceOutput : VoiceOutput {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = ArrayList<() -> Unit>()
    private val activeUtterances = AtomicInteger(0)
    private var focusRequest: AudioFocusRequest? = null
    private var seq = 0

    private val speechAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun ensureTts(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@post
                    val es = Locale("es", "ES")
                    if (engine.isLanguageAvailable(es) >= TextToSpeech.LANG_AVAILABLE) engine.language = es
                    engine.setAudioAttributes(speechAttributes)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) = finishOne()
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = finishOne()
                        override fun onError(utteranceId: String?, errorCode: Int) = finishOne()
                    })
                    ready = true
                    val toRun = pending.toList()
                    pending.clear()
                    toRun.forEach { it() }
                } else {
                    pending.clear()
                    tts = null
                }
            }
        }
    }

    private fun finishOne() {
        if (activeUtterances.decrementAndGet() <= 0) {
            activeUtterances.set(0)
            // Pequeño margen para que la música no vuelva a cortar la última palabra
            mainHandler.postDelayed({ if (activeUtterances.get() == 0) abandonFocus() }, 400)
        }
    }

    private fun audioManager(): AudioManager? = appCtx()?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private fun requestFocus() {
        val am = audioManager() ?: return
        if (focusRequest != null) return
        // GAIN_TRANSIENT (sin "duck"): los reproductores de música se PAUSAN durante el aviso
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(speechAttributes)
            .setOnAudioFocusChangeListener { }
            .build()
        am.requestAudioFocus(req)
        focusRequest = req
    }

    private fun abandonFocus() {
        val am = audioManager() ?: return
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    override fun isHeadsetOutputActive(): Boolean {
        val am = audioManager() ?: return false
        val headsetTypes = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID,
            26, // TYPE_BLE_HEADSET (API 31)
            27  // TYPE_BLE_SPEAKER (API 31)
        )
        return try {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in headsetTypes }
        } catch (_: Exception) {
            false
        }
    }

    override fun speak(text: String, beep: Boolean, rate: Float, volume: Float) {
        val ctx = appCtx() ?: return
        mainHandler.post {
            ensureTts(ctx)
            val job: () -> Unit = { doSpeak(text, beep, rate, volume) }
            if (ready) job() else pending.add(job)
        }
    }

    private fun doSpeak(text: String, beep: Boolean, rate: Float, volume: Float) {
        val engine = tts ?: return
        activeUtterances.incrementAndGet()
        requestFocus()
        val say = {
            engine.setSpeechRate(rate)
            val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.1f, 1f)) }
            seq++
            val result = engine.speak(text, TextToSpeech.QUEUE_ADD, params, "endulink_$seq")
            if (result != TextToSpeech.SUCCESS) finishOne()
        }
        if (beep) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_MUSIC, (volume * 80).toInt().coerceIn(20, 100))
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 160)
                mainHandler.postDelayed({ tone.release() }, 400)
            } catch (_: Exception) {}
            mainHandler.postDelayed({ say() }, 320)
        } else {
            say()
        }
    }
}

actual fun createPlatformVoiceOutput(): VoiceOutput = AndroidVoiceOutput()

// ---------------------------------------------------------------- Acelerómetro

actual class MotionSensorSource actual constructor() {
    private var thread: HandlerThread? = null
    private var listener: SensorEventListener? = null

    actual fun start(onSample: (magnitudeG: Double, tsMs: Long) -> Unit): Boolean {
        val ctx = appCtx() ?: return false
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return false
        stop()
        val ht = HandlerThread("EnduLinkMotion").also { it.start() }
        thread = ht
        val bootOffset = System.currentTimeMillis() - SystemClock.elapsedRealtime()
        val l = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0].toDouble()
                val y = event.values[1].toDouble()
                val z = event.values[2].toDouble()
                val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                onSample(g, event.timestamp / 1_000_000L + bootOffset)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        listener = l
        return sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME, Handler(ht.looper))
    }

    actual fun stop() {
        val ctx = appCtx()
        val sm = ctx?.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        listener?.let { sm?.unregisterListener(it) }
        listener = null
        thread?.quitSafely()
        thread = null
    }
}

// ---------------------------------------------------------------- Alarma de caída

actual object FallAlarmPlayer {
    private val handler = Handler(Looper.getMainLooper())
    private var tone: ToneGenerator? = null
    private var running = false

    private val beepLoop = object : Runnable {
        override fun run() {
            if (!running) return
            try { tone?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 700) } catch (_: Exception) {}
            handler.postDelayed(this, 1200)
        }
    }

    actual fun start() {
        if (running) return
        running = true
        try { tone = ToneGenerator(AudioManager.STREAM_ALARM, 100) } catch (_: Exception) {}
        handler.post(beepLoop)
        val ctx = appCtx() ?: return
        @Suppress("DEPRECATION")
        val vib = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        try {
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
        } catch (_: Exception) {}
    }

    actual fun stop() {
        running = false
        handler.removeCallbacks(beepLoop)
        try { tone?.stopTone(); tone?.release() } catch (_: Exception) {}
        tone = null
        val ctx = appCtx() ?: return
        try {
            @Suppress("DEPRECATION")
            (ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.cancel()
        } catch (_: Exception) {
            // Sin permiso de vibración en algún dispositivo: no debe tumbar la app
        }
    }
}

// ---------------------------------------------------------------- SMS

actual object EmergencySms {
    actual fun canSendAutomatically(): Boolean {
        val ctx = appCtx() ?: return false
        return ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    actual fun hasPermission(): Boolean {
        val ctx = appCtx() ?: return false
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
    }

    actual fun requestPermission() {
        AndroidPermissionBridge.requestPermissions?.invoke(arrayOf(Manifest.permission.SEND_SMS))
    }

    actual fun send(phone: String, text: String): Boolean {
        val ctx = appCtx() ?: return false
        if (phone.isBlank() || !hasPermission()) return false
        return try {
            @Suppress("DEPRECATION")
            val sms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            } ?: return false
            val parts = sms.divideMessage(text)
            sms.sendMultipartTextMessage(phone, null, parts, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}

// ---------------------------------------------------------------- Compartir archivo

actual fun shareTextFile(fileName: String, mimeType: String, content: String) {
    val ctx = appCtx() ?: return
    try {
        val dir = File(ctx.cacheDir, "shared_gpx")
        if (!dir.exists()) dir.mkdirs()
        val safe = fileName.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_")
        val file = File(dir, safe)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, safe)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Compartir $safe").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        ctx.startActivity(chooser)
    } catch (e: Exception) {
        showPlatformToast("No se pudo compartir: ${e.message}")
    }
}

actual object PlatformCallObserver {
    private var registered = false
    private var askedThisSession = false
    // Android solo guarda referencias débiles a estos receptores: hay que mantenerlos vivos aquí
    private var telephonyCallback: Any? = null
    private var legacyListener: Any? = null
    private var lastState = TelephonyManager.CALL_STATE_IDLE

    private fun onCallState(state: Int) {
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> PhoneCallMonitor.onRinging(null)
            TelephonyManager.CALL_STATE_OFFHOOK -> PhoneCallMonitor.onAnswered(null)
            TelephonyManager.CALL_STATE_IDLE -> if (lastState != TelephonyManager.CALL_STATE_IDLE) PhoneCallMonitor.onEnded()
        }
        lastState = state
    }

    actual fun hasPermission(): Boolean {
        val ctx = appCtx() ?: return false
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    }

    actual fun requestPermission() {
        AndroidPermissionBridge.requestPermissions?.invoke(arrayOf(Manifest.permission.READ_PHONE_STATE))
    }

    actual fun start() {
        if (registered) return
        val ctx = appCtx() ?: return
        if (!hasPermission()) {
            // Se pide una vez por sesión; MainActivity vuelve a llamar a start() al conceder el permiso
            if (!askedThisSession) {
                askedThisSession = true
                requestPermission()
            }
            return
        }
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) = onCallState(state)
                }
                telephonyCallback = callback
                tm.registerTelephonyCallback(ContextCompat.getMainExecutor(ctx), callback)
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) = onCallState(state)
                }
                legacyListener = listener
                Handler(Looper.getMainLooper()).post {
                    @Suppress("DEPRECATION")
                    tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                }
            }
            registered = true
        } catch (_: Exception) {}
    }
}
