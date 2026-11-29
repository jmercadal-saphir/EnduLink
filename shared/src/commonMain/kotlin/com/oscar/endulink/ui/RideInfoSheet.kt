package com.oscar.endulink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oscar.endulink.ride.DaylightCalculator
import com.oscar.endulink.ride.RideInfo
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

private fun hm(ms: Long?): String {
    if (ms == null) return "—"
    val t = Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
}

@Composable
private fun StatCell(label: String, value: String, unit: String, modifier: Modifier = Modifier, color: Color = Color.White) {
    Column(modifier = modifier.padding(vertical = 6.dp)) {
        Text(label, color = EnduPalette.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(unit, color = EnduPalette.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

/** Hoja inferior "Tiempo y viaje": tiempo actual, luz del día y ordenador de viaje. */
@Composable
fun RideInfoSheet(
    rideInfo: RideInfo,
    onResetTrip: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = remember(rideInfo) { Clock.System.now().toEpochMilliseconds() }
    var confirmReset by remember { mutableStateOf(false) }
    val trip = rideInfo.trip

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(EnduPalette.Surface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tiempo y viaje", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                "Cerrar",
                color = EnduPalette.Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onClose() }.padding(6.dp)
            )
        }

        // ---- Tiempo
        val w = rideInfo.weather
        if (w != null) {
            val age = w.ageMinutes(nowMs)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(w.emoji, fontSize = 34.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${w.roundedTemp} °C · ${w.description}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    val extras = buildList {
                        w.apparentC?.let { add("Sensación ${it.roundToInt()} °C") }
                        w.windKmh?.let { add("Viento ${it.roundToInt()} km/h") }
                    }.joinToString(" · ")
                    if (extras.isNotEmpty()) Text(extras, color = EnduPalette.TextSecondary, fontSize = 12.sp)
                    Text(
                        if (age < 2) "Actualizado ahora" else if (age < 90) "Dato de hace $age min" else "Dato de hace ${age / 60} h (sin cobertura)",
                        color = EnduPalette.TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
            w.rainEtaAt(nowMs)?.takeIf { it <= 120 }?.let { eta ->
                Text(
                    if (eta <= 0) "🌧️ Está lloviendo en tu zona" else "🌧️ Lluvia prevista en ~$eta min",
                    color = EnduPalette.AccentBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Text("Sin datos del tiempo todavía (hace falta cobertura una vez).", color = EnduPalette.TextSecondary, fontSize = 12.5.sp)
        }

        // ---- Luz
        rideInfo.daylight?.let { d ->
            HorizontalDivider(color = EnduPalette.Outline.copy(alpha = 0.5f))
            Row {
                StatCell("ORTO", hm(d.sunriseMs), "", Modifier.weight(1f))
                StatCell("OCASO", hm(d.sunsetMs), "", Modifier.weight(1f))
                val mins = d.daylightMinutesLeft
                StatCell(
                    "LUZ RESTANTE",
                    if (mins != null) DaylightCalculator.formatRemaining(mins) else "Noche",
                    "",
                    Modifier.weight(1.3f),
                    if (d.isWarning) Color(0xFFFFB020) else Color.White
                )
            }
        }

        // ---- Ordenador de viaje
        HorizontalDivider(color = EnduPalette.Outline.copy(alpha = 0.5f))
        Text("ORDENADOR DE VIAJE", color = EnduPalette.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        Row {
            StatCell("PARCIAL", "${(trip.distanceKm * 10.0).roundToInt() / 10.0}", "km", Modifier.weight(1f), EnduPalette.Accent)
            StatCell("EN MOVIMIENTO", trip.formatMovingTime(), "", Modifier.weight(1f))
        }
        Row {
            StatCell("MEDIA", "${trip.avgMovingKmh.roundToInt()}", "km/h", Modifier.weight(1f))
            StatCell("MÁXIMA", "${trip.maxSpeedKmh.roundToInt()}", "km/h", Modifier.weight(1f))
        }
        Row {
            StatCell("SUBIDA", "+${trip.elevationGainM.roundToInt()}", "m", Modifier.weight(1f), EnduPalette.Success)
            StatCell("BAJADA", "-${trip.elevationLossM.roundToInt()}", "m", Modifier.weight(1f), EnduPalette.AccentBlue)
        }
        if (trip.startedAtMs > 0) {
            val t = Instant.fromEpochMilliseconds(trip.startedAtMs).toLocalDateTime(TimeZone.currentSystemDefault())
            Text(
                "Desde el ${t.dayOfMonth}/${t.monthNumber} a las ${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}",
                color = EnduPalette.TextMuted,
                fontSize = 11.sp
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (confirmReset) EnduPalette.Danger else Color.Transparent)
                .border(1.dp, if (confirmReset) EnduPalette.Danger else EnduPalette.Outline, RoundedCornerShape(10.dp))
                .clickable {
                    if (confirmReset) {
                        onResetTrip()
                        confirmReset = false
                    } else {
                        confirmReset = true
                    }
                }
        ) {
            Text(
                if (confirmReset) "Pulsa otra vez para poner a cero" else "Reiniciar parcial",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
