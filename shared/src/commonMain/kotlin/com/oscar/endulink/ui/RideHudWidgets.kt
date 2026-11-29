package com.oscar.endulink.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oscar.endulink.ride.DaylightCalculator
import com.oscar.endulink.ride.RideInfo
import com.oscar.endulink.ride.RouteProgressInfo
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

private val DaylightAmber = Color(0xFFFFB020)

/** Toque sin efecto visual (para fondos que cierran hojas). */
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = composed {
    clickable(
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )
}

@Composable
private fun InfoChip(text: String, color: Color, fontScale: Float, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(EnduPalette.Surface.copy(alpha = 0.94f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = color, fontSize = (12f * fontScale.coerceAtMost(1.4f)).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Fila discreta con temperatura, luz que queda y lluvia. Solo aparece si hay algo que mostrar. */
@Composable
fun RideInfoChipsRow(rideInfo: RideInfo, fontScale: Float, onClick: () -> Unit) {
    var nowMs by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = Clock.System.now().toEpochMilliseconds()
        }
    }
    val s = rideInfo.settings
    val weather = rideInfo.weather?.takeIf { s.showWeather && it.ageMinutes(nowMs) < 6 * 60 }
    val daylight = rideInfo.daylight?.takeIf { s.showDaylight && it.isWarning }
    val rainEta = rideInfo.weather?.takeIf { s.showRainWarning && it.ageMinutes(nowMs) <= 90 }?.rainEtaAt(nowMs)?.takeIf { it <= 120 }
    if (weather == null && daylight == null && rainEta == null) return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rainEta != null) {
            InfoChip(if (rainEta <= 0) "🌧️ Lloviendo" else "🌧️ ${rainEta} min", EnduPalette.AccentBlue, fontScale, onClick)
        }
        if (daylight != null) {
            val mins = daylight.minutesToSunset ?: 0
            // El color pasa muy poco a poco de blanco a ámbar a medida que se acaba la luz
            val color = lerp(Color.White, DaylightAmber, daylight.warningProgress)
            InfoChip(if (mins > 0) "☀️ ${DaylightCalculator.formatRemaining(mins)}" else "🌙 Anocheciendo", color, fontScale, onClick)
        }
        if (weather != null) {
            val age = weather.ageMinutes(nowMs)
            val ageText = when {
                age < 30 -> ""
                age < 90 -> " · hace ${age} min"
                else -> " · hace ${age / 60} h"
            }
            InfoChip("${weather.emoji} ${weather.roundedTemp}°$ageText", if (age < 90) Color.White else EnduPalette.TextSecondary, fontScale, onClick)
        }
    }
}

/** Barra de progreso del track: tramo hecho en naranja, lo que falta en gris y un punto que eres tú. */
@Composable
fun RouteProgressBar(progress: RouteProgressInfo, elevationStyle: Boolean, fontScale: Float) {
    val fs = fontScale.coerceAtMost(1.5f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(progress.label, color = Color.White, fontSize = (12f * fs).sp, fontWeight = FontWeight.Bold)
            Text("${progress.percent} %", color = EnduPalette.Accent, fontSize = (12f * fs).sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        val profile = progress.elevationProfile
        val useProfile = elevationStyle && profile.size >= 2
        Canvas(modifier = Modifier.fillMaxWidth().height(if (useProfile) 22.dp else 12.dp)) {
            val w = size.width
            val h = size.height
            val dotRadius = 5.dp.toPx()
            val x0 = dotRadius
            val x1 = w - dotRadius
            val doneX = x0 + (x1 - x0) * progress.fraction
            val done = EnduPalette.Accent
            val rest = Color(0xFF4A5263)

            if (useProfile) {
                // Silueta del perfil de altitud
                fun pointAt(i: Int): Offset {
                    val fx = i.toFloat() / (profile.size - 1)
                    return Offset(x0 + (x1 - x0) * fx, h - 2f - profile[i] * (h - 6f))
                }
                val area = Path().apply {
                    moveTo(x0, h)
                    for (i in profile.indices) { val p = pointAt(i); lineTo(p.x, p.y) }
                    lineTo(x1, h)
                    close()
                }
                drawPath(area, rest.copy(alpha = 0.55f))
                clipRectCompat(0f, 0f, doneX, h) { drawPath(area, done.copy(alpha = 0.75f)) }
                val idx = ((profile.size - 1) * progress.fraction).toInt().coerceIn(0, profile.size - 1)
                val dotY = pointAt(idx).y
                progress.markers.forEach { m ->
                    val mx = x0 + (x1 - x0) * m.fraction
                    drawLine(Color(m.argb), Offset(mx, h - 7.dp.toPx()), Offset(mx, h), strokeWidth = 2.dp.toPx())
                }
                drawCircle(Color.White, dotRadius, Offset(doneX, dotY))
                drawCircle(if (progress.isOffTrack) EnduPalette.Warning else done, dotRadius, Offset(doneX, dotY), style = Stroke(2.dp.toPx()))
            } else {
                val cy = h / 2f
                val stroke = 4.dp.toPx()
                drawLine(rest, Offset(x0, cy), Offset(x1, cy), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(done, Offset(x0, cy), Offset(doneX, cy), strokeWidth = stroke, cap = StrokeCap.Round)
                progress.markers.forEach { m ->
                    val mx = x0 + (x1 - x0) * m.fraction
                    drawLine(Color(m.argb), Offset(mx, cy - 5.dp.toPx()), Offset(mx, cy + 5.dp.toPx()), strokeWidth = 2.dp.toPx())
                }
                drawCircle(Color.White, dotRadius, Offset(doneX, cy))
                drawCircle(if (progress.isOffTrack) EnduPalette.Warning else done, dotRadius, Offset(doneX, cy), style = Stroke(2.dp.toPx()))
            }
        }
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.clipRectCompat(
    left: Float, top: Float, right: Float, bottom: Float,
    block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit
) {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(left, top, right, bottom)
    block()
    drawContext.canvas.restore()
}

/** Alarma de caída a pantalla completa con el botón grande "ESTOY BIEN". */
@Composable
fun FallAlarmOverlay(secondsLeft: Int, totalSeconds: Int, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color(0xFFA8001C)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(24.dp)) {
            Text("¿TE HAS CAÍDO?", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text(
                "Si no cancelas, se avisará al grupo y a tu contacto de emergencia en",
                color = Color.White,
                fontSize = 15.sp
            )
            Text("$secondsLeft s", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Black)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .border(3.dp, Color(0xFF30D158), RoundedCornerShape(24.dp))
                    .clickable { onCancel() }
            ) {
                Text("ESTOY BIEN", color = Color(0xFF0B7A2E), fontSize = 30.sp, fontWeight = FontWeight.Black)
            }
            Text(
                "También puedes tocar la pantalla de la moto o pulsar un botón del manillar",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp
            )
        }
    }
}
