package com.oscar.endulink.ride

import com.oscar.endulink.platform.PlatformAppUpdater
import com.oscar.endulink.tiles.PlatformPaths
import com.oscar.endulink.tiles.TileDiskStorage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionPortBluetoothA2DP
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortCarAudio
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionPortHeadphones
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.AVFAudio.currentRoute
import platform.AVFAudio.setActive
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.AudioToolbox.kSystemSoundID_Vibrate
import platform.CallKit.CXCall
import platform.CallKit.CXCallObserver
import platform.CallKit.CXCallObserverDelegateProtocol
import platform.CoreGraphics.CGRectMake
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSDate
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSThread
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.sqrt

private fun nowMs(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

// ---------------------------------------------------------------- Voz

@OptIn(ExperimentalForeignApi::class)
private class IosVoiceOutput : VoiceOutput {
    private val synth = AVSpeechSynthesizer()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var releaseJob: Job? = null

    override fun isHeadsetOutputActive(): Boolean {
        val ports = setOf(
            AVAudioSessionPortBluetoothA2DP,
            AVAudioSessionPortBluetoothHFP,
            AVAudioSessionPortBluetoothLE,
            AVAudioSessionPortHeadphones,
            AVAudioSessionPortCarAudio
        )
        return try {
            AVAudioSession.sharedInstance().currentRoute.outputs.any { out ->
                (out as? AVAudioSessionPortDescription)?.portType in ports
            }
        } catch (_: Throwable) {
            false
        }
    }

    override fun speak(text: String, beep: Boolean, rate: Float, volume: Float) {
        scope.launch {
            try {
                val session = AVAudioSession.sharedInstance()
                // Categoría Playback sin mezclar: la música de otras apps se PAUSA durante el aviso
                session.setCategory(AVAudioSessionCategoryPlayback, null)
                session.setActive(true, null)
                if (beep) {
                    AudioServicesPlaySystemSound(1057u)
                    delay(300)
                }
                val utt = AVSpeechUtterance(string = text)
                utt.rate = (AVSpeechUtteranceDefaultSpeechRate * rate).coerceIn(0.1f, 0.9f)
                utt.volume = volume.coerceIn(0.1f, 1f)
                AVSpeechSynthesisVoice.voiceWithLanguage("es-ES")?.let { utt.voice = it }
                synth.speakUtterance(utt)
                scheduleRelease()
            } catch (_: Throwable) {}
        }
    }

    private fun scheduleRelease() {
        releaseJob?.cancel()
        releaseJob = scope.launch {
            delay(500)
            while (isActive && synth.speaking) delay(250)
            delay(300)
            try {
                // Avisar a las demás apps para que reanuden la música
                AVAudioSession.sharedInstance().setActive(false, AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, null)
            } catch (_: Throwable) {}
        }
    }
}

actual fun createPlatformVoiceOutput(): VoiceOutput = IosVoiceOutput()

// ---------------------------------------------------------------- Acelerómetro

@OptIn(ExperimentalForeignApi::class)
actual class MotionSensorSource actual constructor() {
    private val manager = CMMotionManager()
    private val queue = NSOperationQueue()

    actual fun start(onSample: (magnitudeG: Double, tsMs: Long) -> Unit): Boolean {
        if (!manager.accelerometerAvailable) return false
        manager.accelerometerUpdateInterval = 0.02
        manager.startAccelerometerUpdatesToQueue(queue) { data, _ ->
            data?.acceleration?.useContents {
                val g = sqrt(x * x + y * y + z * z)
                onSample(g, nowMs())
            }
        }
        return true
    }

    actual fun stop() {
        manager.stopAccelerometerUpdates()
    }
}

// ---------------------------------------------------------------- Alarma de caída

actual object FallAlarmPlayer {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var job: Job? = null

    actual fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            while (isActive) {
                AudioServicesPlaySystemSound(1005u)
                AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
                delay(1200)
            }
        }
    }

    actual fun stop() {
        job?.cancel()
        job = null
    }
}

// ---------------------------------------------------------------- SMS

actual object EmergencySms {
    actual fun canSendAutomatically(): Boolean = false
    actual fun hasPermission(): Boolean = true
    actual fun requestPermission() {}

    actual fun send(phone: String, text: String): Boolean {
        if (phone.isBlank()) return false
        // iOS no permite enviar SMS sin que el usuario pulse "Enviar": abrimos el mensaje ya escrito
        PlatformAppUpdater.openExternalUrl("sms:$phone&body=${UrlEncoding.encodeQueryValue(text)}")
        return true
    }
}

// ---------------------------------------------------------------- Compartir archivo

private fun findTopViewController(): UIViewController? {
    val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
    var top: UIViewController = root
    while (top.presentedViewController != null) {
        top = top.presentedViewController ?: break
    }
    return top
}

@OptIn(ExperimentalForeignApi::class)
actual fun shareTextFile(fileName: String, mimeType: String, content: String) {
    try {
        val safe = fileName.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_")
        val path = "${PlatformPaths.getAppDataDir()}/$safe"
        TileDiskStorage.writeBytes(path, content.encodeToByteArray())
        val fileUrl = NSURL.fileURLWithPath(path)
        val present: () -> Unit = {
            try {
                val top = findTopViewController()
                if (top != null) {
                    val vc = UIActivityViewController(activityItems = listOf(fileUrl), applicationActivities = null)
                    vc.popoverPresentationController?.let { popover ->
                        popover.sourceView = top.view
                        val rect = top.view.bounds.useContents { CGRectMake(size.width / 2.0, size.height / 2.0, 1.0, 1.0) }
                        popover.sourceRect = rect
                    }
                    top.presentViewController(vc, animated = true, completion = null)
                }
            } catch (_: Exception) {}
        }
        if (NSThread.isMainThread) present() else dispatch_async(dispatch_get_main_queue(), present)
    } catch (_: Exception) {}
}

// ---------------------------------------------------------------- Llamadas (CallKit)

private class EnduCallObserverDelegate : NSObject(), CXCallObserverDelegateProtocol {
    override fun callObserver(callObserver: CXCallObserver, callChanged: CXCall) {
        when {
            callChanged.hasEnded -> PhoneCallMonitor.onEnded()
            callChanged.hasConnected -> PhoneCallMonitor.onAnswered(null)
            !callChanged.outgoing -> PhoneCallMonitor.onRinging(null)
        }
    }
}

actual object PlatformCallObserver {
    private var observer: CXCallObserver? = null
    private var delegate: EnduCallObserverDelegate? = null

    actual fun start() {
        if (observer != null) return
        try {
            val obs = CXCallObserver()
            val del = EnduCallObserverDelegate()
            obs.setDelegate(del, dispatch_get_main_queue())
            observer = obs
            delegate = del
        } catch (_: Throwable) {}
    }

    actual fun hasPermission(): Boolean = true
    actual fun requestPermission() {}
}
