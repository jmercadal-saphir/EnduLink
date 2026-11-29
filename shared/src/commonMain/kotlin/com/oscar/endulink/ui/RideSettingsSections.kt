package com.oscar.endulink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oscar.endulink.platform.getPlatformName
import com.oscar.endulink.platform.showPlatformToast
import com.oscar.endulink.ride.BikeButtonAction
import com.oscar.endulink.ride.BikeButtonInterpreter
import com.oscar.endulink.ride.EmergencySms
import com.oscar.endulink.ride.FallDetectionSettings
import com.oscar.endulink.ride.FallSensitivity
import com.oscar.endulink.ride.RideLog
import com.oscar.endulink.ride.RideSettings
import com.oscar.endulink.ride.TftInfoBox
import com.oscar.endulink.ride.VoiceAlertType
import com.oscar.endulink.ride.VoiceRate
import com.oscar.endulink.ride.VoiceSettings
import com.oscar.endulink.trail.AppDisplaySettings
import kotlin.math.roundToInt

private const val NEW_TAG = " · NUEVO"

@Composable
private fun SettingsHint(text: String, color: Color = EnduPalette.TextMuted) {
    Text(text = text, color = color, fontSize = 11.sp)
}

@Composable
private fun SettingsLabel(text: String) {
    Text(text = text, color = EnduPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SettingsActionButton(
    text: String,
    color: Color = EnduPalette.Accent,
    filled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (filled) color else Color.Transparent)
            .border(1.dp, color, RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp)
    ) {
        Text(text, color = if (filled) Color.White else color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { opt ->
            SettingsChoiceChip(
                label = label(opt),
                selected = opt == selected,
                onClick = { onSelect(opt) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SettingsTextField(value: String, placeholder: String, keyboardType: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, color = EnduPalette.TextMuted, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = EnduPalette.TextPrimary,
            unfocusedTextColor = EnduPalette.TextPrimary,
            focusedBorderColor = EnduPalette.Accent,
            unfocusedBorderColor = EnduPalette.Outline,
            focusedContainerColor = EnduPalette.SurfaceHigh,
            unfocusedContainerColor = EnduPalette.SurfaceHigh
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Tarjetas de ajustes de las funciones nuevas de la v0.5.0. Todo es configurable.
 */
@Composable
fun RideFeatureSettingsCards(
    settings: AppDisplaySettings,
    onUpdateSettings: ((AppDisplaySettings) -> AppDisplaySettings) -> Unit,
    rideFeatures: RideFeaturesController,
    onOpenWhatsNew: () -> Unit
) {
    val ride = settings.ride
    fun updateRide(t: (RideSettings) -> RideSettings) = onUpdateSettings { it.copy(ride = t(it.ride)) }
    fun updateVoice(t: (VoiceSettings) -> VoiceSettings) = onUpdateSettings { it.copy(voice = t(it.voice)) }
    fun updateFall(t: (FallDetectionSettings) -> FallDetectionSettings) = onUpdateSettings { it.copy(fall = t(it.fall)) }
    val isIos = remember { !getPlatformName().startsWith("Android", ignoreCase = true) }

    // ---------------------------------------------------------------- Novedades
    SettingsSectionCard(title = "NOVEDADES") {
        SettingsHint("Qué trae cada versión de EnduLink.")
        SettingsActionButton("Ver novedades", modifier = Modifier.fillMaxWidth()) { onOpenWhatsNew() }
    }

    // ---------------------------------------------------------------- Tiempo y luz
    SettingsSectionCard(title = "TIEMPO, LUZ Y MODO NOCHE$NEW_TAG") {
        SettingsSwitchRow(
            title = "Temperatura actual",
            subtitle = "En el móvil y en el TFT. Sin cobertura se muestra el último dato con su hora",
            checked = ride.showWeather,
            onCheckedChange = { v -> updateRide { it.copy(showWeather = v) } }
        )
        SettingsSwitchRow(
            title = "Aviso de lluvia próxima",
            subtitle = "\"Lluvia en ~40 min\" según la previsión de tu zona",
            checked = ride.showRainWarning,
            onCheckedChange = { v -> updateRide { it.copy(showRainWarning = v) } }
        )
        SettingsSwitchRow(
            title = "Aviso de luz que queda",
            subtitle = "Aviso discreto antes del ocaso e indicador del tiempo de luz restante",
            checked = ride.showDaylight,
            onCheckedChange = { v -> updateRide { it.copy(showDaylight = v) } }
        )
        if (ride.showDaylight || ride.autoNightMode) {
            SettingsLabel("Antelación del aviso y del modo noche")
            ChoiceRow(RideSettings.DAYLIGHT_WARN_OPTIONS, ride.daylightWarnMinutes, { m -> if (m >= 60 && m % 60 == 0) "${m / 60} h" else if (m > 60) "${m / 60}h${m % 60}" else "$m min" }) { v ->
                updateRide { it.copy(daylightWarnMinutes = v) }
            }
        }
        SettingsSwitchRow(
            title = "Modo noche automático",
            subtitle = "Oscurece el mapa del móvil y del TFT muy poco a poco desde el aviso hasta que anochece del todo (~30 min tras el ocaso). Al amanecer, al revés",
            checked = ride.autoNightMode,
            onCheckedChange = { v -> updateRide { it.copy(autoNightMode = v) } }
        )
    }

    // ---------------------------------------------------------------- Ruta
    SettingsSectionCard(title = "RUTA Y NAVEGACIÓN$NEW_TAG") {
        SettingsSwitchRow(
            title = "Barra de progreso de la ruta",
            subtitle = "Línea arriba con tu posición, \"20 / 100 km\" y % completado (solo el track GPX)",
            checked = ride.showProgressBar,
            onCheckedChange = { v -> updateRide { it.copy(showProgressBar = v) } }
        )
        if (ride.showProgressBar) {
            SettingsSwitchRow(
                title = "Barra con perfil de altitud",
                subtitle = "En vez de una línea recta, la silueta de subidas y bajadas del track",
                checked = ride.progressBarElevationStyle,
                onCheckedChange = { v -> updateRide { it.copy(progressBarElevationStyle = v) } }
            )
        }
        SettingsSwitchRow(
            title = "Pendiente que viene",
            subtitle = "\"Rampa 18 % en 200 m\" con el perfil de altitud del track",
            checked = ride.showSlopeWarning,
            onCheckedChange = { v -> updateRide { it.copy(showSlopeWarning = v) } }
        )
        if (ride.showSlopeWarning) {
            SettingsLabel("Avisar a partir de")
            ChoiceRow(RideSettings.SLOPE_THRESHOLD_OPTIONS, ride.slopeThresholdPct, { "$it %" }) { v ->
                updateRide { it.copy(slopeThresholdPct = v) }
            }
        }
        SettingsLabel("Volver a centrar solo al navegar")
        SettingsHint("Si mueves el mapa y no pulsas \"Centrar\", se recentra tras este tiempo sin tocarlo")
        ChoiceRow(RideSettings.AUTO_RECENTER_OPTIONS, ride.autoRecenterSeconds, { if (it == 0) "No" else "$it s" }) { v ->
            updateRide { it.copy(autoRecenterSeconds = v) }
        }
        SettingsLabel("Dato del recuadro inferior derecho del TFT")
        val boxes = TftInfoBox.entries
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            boxes.take(3).forEach { b ->
                SettingsChoiceChip(b.label, ride.tftInfoBox == b, { updateRide { it.copy(tftInfoBox = b) } }, Modifier.weight(1f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            boxes.drop(3).forEach { b ->
                SettingsChoiceChip(b.label, ride.tftInfoBox == b, { updateRide { it.copy(tftInfoBox = b) } }, Modifier.weight(1f))
            }
            Spacer(Modifier.weight(1f))
        }
    }

    // ---------------------------------------------------------------- Llamadas y batería
    SettingsSectionCard(title = "LLAMADAS Y BATERÍA EN EL TFT$NEW_TAG") {
        SettingsSwitchRow(
            title = "Aviso de llamada mientras suena",
            subtitle = if (isIos) "Sale \"LLAMADA ENTRANTE\" sin nombre (Apple no deja leerlo)"
                else "Se queda en pantalla mientras suena, hasta que contestas o cuelgas. Sin nombre: para leerlo haría falta el acceso a notificaciones, que esta versión no activa",
            checked = ride.callBannerOnTft,
            onCheckedChange = { v -> updateRide { it.copy(callBannerOnTft = v) } }
        )
        if (ride.callBannerOnTft && !com.oscar.endulink.ride.PlatformCallObserver.hasPermission()) {
            SettingsActionButton("Dar permiso para detectar llamadas", EnduPalette.Warning, filled = false, modifier = Modifier.fillMaxWidth()) {
                com.oscar.endulink.ride.PlatformCallObserver.requestPermission()
            }
        }
        if (ride.callBannerOnTft) {
            SettingsSwitchRow(
                title = "Llamadas perdidas",
                subtitle = "\"Llamada perdida de Juan\" unos segundos si no contestas",
                checked = ride.missedCallOnTft,
                onCheckedChange = { v -> updateRide { it.copy(missedCallOnTft = v) } }
            )
            SettingsSwitchRow(
                title = "Tiempo de llamada",
                subtitle = "\"En llamada · 02:15\" mientras hablas",
                checked = ride.inCallTimerOnTft,
                onCheckedChange = { v -> updateRide { it.copy(inCallTimerOnTft = v) } }
            )
        }
        SettingsSwitchRow(
            title = "Aviso de batería baja del móvil",
            subtitle = "Aviso en el TFT al bajar del 20 % y del 10 %",
            checked = ride.batteryLowAlerts,
            onCheckedChange = { v -> updateRide { it.copy(batteryLowAlerts = v) } }
        )
    }

    // ---------------------------------------------------------------- Voz
    VoiceSettingsCard(settings.voice, ::updateVoice, rideFeatures)

    // ---------------------------------------------------------------- Caída
    FallSettingsCard(settings.fall, ::updateFall, rideFeatures, isIos)

    // ---------------------------------------------------------------- Botones
    BikeButtonsSettingsCard(settings, onUpdateSettings, rideFeatures)

    // ---------------------------------------------------------------- Registros
    DiagnosticsSettingsCard(settings, onUpdateSettings, rideFeatures)
}

@Composable
private fun VoiceSettingsCard(voice: VoiceSettings, update: ((VoiceSettings) -> VoiceSettings) -> Unit, rideFeatures: RideFeaturesController) {
    SettingsSectionCard(title = "AVISOS POR VOZ$NEW_TAG") {
        SettingsSwitchRow(
            title = "Avisos por voz",
            subtitle = "Por el intercomunicador del casco. Sin intercomunicador ni auriculares no suenan",
            checked = voice.enabled,
            onCheckedChange = { v -> update { it.copy(enabled = v) } }
        )
        if (!voice.enabled) return@SettingsSectionCard

        SettingsLabel("Avisos que quieres oír")
        VoiceAlertType.entries.forEach { type ->
            SettingsSwitchRow(
                title = type.label,
                subtitle = "",
                checked = type.id !in voice.disabledAlerts,
                onCheckedChange = { on ->
                    update { v -> v.copy(disabledAlerts = if (on) v.disabledAlerts - type.id else v.disabledAlerts + type.id) }
                }
            )
        }
        HorizontalDivider(color = EnduPalette.Outline.copy(alpha = 0.45f))
        SettingsLabel("Repetir los avisos que siguen activos cada")
        ChoiceRow(VoiceSettings.REPEAT_INTERVAL_OPTIONS, voice.repeatIntervalMinutes, { "$it min" }) { v -> update { it.copy(repeatIntervalMinutes = v) } }
        SettingsLabel("Número máximo de repeticiones")
        ChoiceRow(VoiceSettings.MAX_REPEAT_OPTIONS, voice.maxRepeats, { if (it == 0) "No" else "$it" }) { v -> update { it.copy(maxRepeats = v) } }
        SettingsSwitchRow(
            title = "Pitido antes del aviso",
            subtitle = "Un \"ding\" corto para que te pongas atento",
            checked = voice.beep,
            onCheckedChange = { v -> update { it.copy(beep = v) } }
        )
        SettingsLabel("Velocidad de la voz")
        ChoiceRow(VoiceRate.entries, voice.rate, { it.label }) { v -> update { it.copy(rate = v) } }
        SettingsLabel("Volumen de los avisos: ${(voice.volume * 100).roundToInt()} %")
        Slider(
            value = voice.volume,
            onValueChange = { v -> update { it.copy(volume = v) } },
            valueRange = 0.1f..1f,
            colors = SliderDefaults.colors(thumbColor = EnduPalette.Accent, activeTrackColor = EnduPalette.Accent)
        )
        SettingsHint("La música se pausa durante el aviso y continúa después.")
        SettingsActionButton("Probar voz", modifier = Modifier.fillMaxWidth()) {
            val headset = rideFeatures.testVoice()
            if (!headset) showPlatformToast("Sin intercomunicador: en ruta este aviso no sonaría")
        }
    }
}

@Composable
private fun FallSettingsCard(
    fall: FallDetectionSettings,
    update: ((FallDetectionSettings) -> FallDetectionSettings) -> Unit,
    rideFeatures: RideFeaturesController,
    isIos: Boolean
) {
    SettingsSectionCard(title = "DETECCIÓN DE CAÍDA$NEW_TAG") {
        SettingsHint(
            "Golpe fuerte + frenazo + quieto unos segundos → cuenta atrás con alarma. Si no la cancelas, avisa al grupo (SOS) y a tu contacto. Ayuda, pero no es un sistema certificado.",
            EnduPalette.TextSecondary
        )
        SettingsSwitchRow(
            title = "Detección de caída",
            subtitle = "Solo funciona mientras navegas, grabas, estás en grupo o conectado a la moto",
            checked = fall.enabled,
            onCheckedChange = { v -> update { it.copy(enabled = v) } }
        )
        if (!fall.enabled) return@SettingsSectionCard
        SettingsSwitchRow(
            title = "Modo prueba",
            subtitle = "Recomendado las primeras rutas: no hay alarma, solo apunta en el registro cuándo habría saltado",
            checked = fall.testMode,
            onCheckedChange = { v -> update { it.copy(testMode = v) } }
        )
        SettingsLabel("Sensibilidad")
        ChoiceRow(FallSensitivity.entries, fall.sensitivity, { it.label }) { v -> update { it.copy(sensitivity = v) } }
        SettingsHint(fall.sensitivity.description)
        SettingsLabel("Cuenta atrás para cancelar")
        ChoiceRow(FallDetectionSettings.COUNTDOWN_OPTIONS, fall.countdownSeconds, { "$it s" }) { v -> update { it.copy(countdownSeconds = v) } }
        SettingsSwitchRow(
            title = "Avisar al grupo",
            subtitle = "Pone tu estado en SOS con tu posición (si estás en un grupo)",
            checked = fall.notifyGroup,
            onCheckedChange = { v -> update { it.copy(notifyGroup = v) } }
        )
        SettingsSwitchRow(
            title = "SMS al contacto de emergencia",
            subtitle = if (isIos) "En iPhone se abre el mensaje ya escrito: Apple obliga a pulsar Enviar" else "Se envía solo, con el enlace a tu ubicación",
            checked = fall.sendSms,
            onCheckedChange = { v ->
                update { it.copy(sendSms = v) }
                if (v && !EmergencySms.hasPermission()) EmergencySms.requestPermission()
            }
        )
        if (fall.sendSms) {
            var name by remember(fall.emergencyContactName) { mutableStateOf(fall.emergencyContactName) }
            var phone by remember(fall.emergencyContactPhone) { mutableStateOf(fall.emergencyContactPhone) }
            SettingsTextField(name, "Nombre del contacto") { v ->
                name = v
                update { it.copy(emergencyContactName = v) }
            }
            SettingsTextField(phone, "Teléfono (ej. +34600111222)", KeyboardType.Phone) { v ->
                phone = v
                update { it.copy(emergencyContactPhone = v) }
            }
            if (!isIos && !EmergencySms.hasPermission()) {
                SettingsActionButton("Dar permiso para enviar SMS", EnduPalette.Warning, filled = false, modifier = Modifier.fillMaxWidth()) {
                    EmergencySms.requestPermission()
                }
            }
        }
        SettingsActionButton("Probar la alarma (no envía nada)", EnduPalette.Danger, filled = false, modifier = Modifier.fillMaxWidth()) {
            rideFeatures.simulateFall()
        }
    }
}

@Composable
private fun BikeButtonsSettingsCard(
    settings: AppDisplaySettings,
    onUpdateSettings: ((AppDisplaySettings) -> AppDisplaySettings) -> Unit,
    rideFeatures: RideFeaturesController
) {
    val bs = settings.bikeButtons
    val learning by rideFeatures.learningAction.collectAsState()
    val lastEvent by rideFeatures.lastButtonEvent.collectAsState()

    SettingsSectionCard(title = "BOTONES DEL MANILLAR$NEW_TAG") {
        SettingsHint("Usa los botones de la moto o el toque en su pantalla para controlar EnduLink. Asigna cada acción pulsando el botón con la pantalla de la moto conectada.")
        SettingsSwitchRow(
            title = "Control con los botones",
            subtitle = "Cualquier pulsación cancela además la alarma de caída",
            checked = bs.enabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(bikeButtons = it.bikeButtons.copy(enabled = v)) } }
        )
        SettingsSwitchRow(
            title = "Confirmación en el TFT",
            subtitle = "Aviso breve tipo \"ZOOM 15\" o \"PUNTO MARCADO\"",
            checked = bs.showFeedbackOnTft,
            onCheckedChange = { v -> onUpdateSettings { it.copy(bikeButtons = it.bikeButtons.copy(showFeedbackOnTft = v)) } }
        )

        learning?.let { (action, long) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EnduPalette.Accent.copy(alpha = 0.18f))
                    .border(1.dp, EnduPalette.Accent, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Pulsa ahora el botón de la moto${if (long) " y mantenlo 1 segundo" else ""} para \"${action.label}\"",
                    color = EnduPalette.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                SettingsActionButton("Cancelar", EnduPalette.TextSecondary, filled = false) { rideFeatures.cancelLearning() }
            }
        }

        lastEvent?.let { SettingsHint("Última pulsación recibida de la moto: $it") }

        BikeButtonAction.entries.forEach { action ->
            val bound = bs.bindings.filter { it.action == action }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(action.label, color = EnduPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (bound.isEmpty()) "Sin asignar" else bound.joinToString { "${BikeButtonInterpreter.describeCode(it.keyCode)}${if (it.longPress) " (larga)" else ""}" },
                        color = if (bound.isEmpty()) EnduPalette.TextMuted else EnduPalette.Success,
                        fontSize = 11.sp
                    )
                }
                Text(
                    "Corta",
                    color = EnduPalette.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { rideFeatures.startLearning(action, false) }.padding(8.dp)
                )
                Text(
                    "Larga",
                    color = EnduPalette.AccentBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { rideFeatures.startLearning(action, true) }.padding(8.dp)
                )
                if (bound.isNotEmpty()) {
                    Text(
                        "✕",
                        color = EnduPalette.TextMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { bound.forEach { rideFeatures.removeBinding(it) } }.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSettingsCard(
    settings: AppDisplaySettings,
    onUpdateSettings: ((AppDisplaySettings) -> AppDisplaySettings) -> Unit,
    rideFeatures: RideFeaturesController
) {
    val d = settings.diagnostics
    SettingsSectionCard(title = "REGISTROS Y DIAGNÓSTICO$NEW_TAG") {
        SettingsSwitchRow(
            title = "Registro de ruta",
            subtitle = "Se guarda solo en el móvil: conexión con el TFT, GPS, batería, mensajes y botones de la moto, avisos y caídas en modo prueba. Tú decides si lo compartes",
            checked = d.rideLogEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(diagnostics = it.diagnostics.copy(rideLogEnabled = v)) } }
        )
        SettingsHint("Líneas guardadas: ${RideLog.lineCount}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SettingsActionButton("Exportar registro", modifier = Modifier.weight(1f)) { rideFeatures.exportRideLog() }
            SettingsActionButton("Borrar", EnduPalette.TextSecondary, filled = false) {
                rideFeatures.clearRideLog()
                showPlatformToast("Registro borrado")
            }
        }
        HorizontalDivider(color = EnduPalette.Outline.copy(alpha = 0.45f))
        SettingsSwitchRow(
            title = "Enviar resumen anónimo de uso",
            subtitle = "Al acabar cada ruta: duración, km, conexión del TFT, cortes, batería y funciones usadas. Sin tu posición exacta ni tu recorrido",
            checked = d.usageSummaryEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(diagnostics = it.diagnostics.copy(usageSummaryEnabled = v)) } }
        )
        SettingsSwitchRow(
            title = "Enviar cierres inesperados",
            subtitle = "Si la app se cierra sola, envía el detalle técnico del fallo la próxima vez que la abras",
            checked = d.crashAutoSendEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(diagnostics = it.diagnostics.copy(crashAutoSendEnabled = v)) } }
        )
        if (d.usageSummaryEnabled || d.crashAutoSendEnabled) {
            var url by remember(d.telemetryEndpointUrl) { mutableStateOf(d.telemetryEndpointUrl) }
            SettingsLabel("Dirección de destino (script de Google)")
            SettingsTextField(url, "https://script.google.com/macros/s/.../exec", KeyboardType.Uri) { v ->
                url = v
                onUpdateSettings { it.copy(diagnostics = it.diagnostics.copy(telemetryEndpointUrl = v.trim())) }
            }
            if (d.telemetryEndpointUrl.isBlank()) SettingsHint("Sin dirección no se envía nada.", EnduPalette.Warning)
        }
        HorizontalDivider(color = EnduPalette.Outline.copy(alpha = 0.45f))
        var relay by remember(settings.bugRelayWebhookUrl) { mutableStateOf(settings.bugRelayWebhookUrl) }
        SettingsLabel("Destino de los reportes de fallos")
        SettingsHint("Vacío = el de serie. Pega aquí la dirección de tu propio script para recibir los reportes en tu GitHub.")
        SettingsTextField(relay, "https://script.google.com/macros/s/.../exec", KeyboardType.Uri) { v ->
            relay = v
            onUpdateSettings { it.copy(bugRelayWebhookUrl = v.trim()) }
        }
    }
}
