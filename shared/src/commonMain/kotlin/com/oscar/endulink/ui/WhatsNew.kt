package com.oscar.endulink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ChangelogItem(val emoji: String, val title: String, val description: String)

data class ChangelogEntry(val version: String, val date: String, val items: List<ChangelogItem>)

/** Novedades de cada versión, guardadas dentro de la app (se ven sin conexión). La más reciente primero. */
object Changelog {
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "0.5.0",
            date = "Noviembre 2026",
            items = listOf(
                ChangelogItem("🌡️", "Temperatura actual", "La temperatura donde estás, en el móvil y en el TFT. Sin cobertura se queda el último dato con su hora."),
                ChangelogItem("🌅", "Luz que queda y modo noche", "Aviso discreto 1 h antes del ocaso (configurable) e indicador del tiempo de luz. El mapa del móvil y del TFT se oscurece poco a poco, casi sin notarlo, hasta que anochece. Al amanecer, al revés."),
                ChangelogItem("🌧️", "Aviso de lluvia", "\"Lluvia en ~40 min\" según la previsión de tu zona."),
                ChangelogItem("📊", "Ordenador de viaje", "Km parcial, velocidad media y máxima, tiempo en movimiento y desnivel. Toca la temperatura o la barra de datos de arriba para verlo y reiniciarlo."),
                ChangelogItem("📍", "Barra de progreso de la ruta", "Una línea arriba con tu posición en el track, \"20 / 100 km\" y el % completado, con marcas de tus waypoints. También en el TFT."),
                ChangelogItem("⛰️", "Pendiente que viene", "\"Rampa 18 % en 200 m\" calculado con el perfil de altitud del track."),
                ChangelogItem("🎯", "Botón Centrar", "Al mover el mapa aparece \"Centrar\" para volver a tu posición, como en Google Maps. Navegando, se recentra solo pasado un tiempo (configurable)."),
                ChangelogItem("📞", "Llamadas en el TFT", "El aviso de llamada se queda mientras suena, avisa de las llamadas perdidas y muestra el tiempo de llamada. En iPhone, \"LLAMADA ENTRANTE\"."),
                ChangelogItem("🔋", "Batería baja del móvil", "Aviso en el TFT al bajar del 20 % y del 10 %."),
                ChangelogItem("🗣️", "Avisos por voz", "Por el intercomunicador del casco: fuera del track, giros, pendiente, luz, lluvia, grupo, caída, batería y TFT. Eliges cuáles, cuántas veces se repiten, velocidad y volumen. La música se pausa durante el aviso."),
                ChangelogItem("🆘", "Detección de caída", "Golpe + frenazo + inmovilidad → cuenta atrás con alarma. Si no la cancelas, SOS al grupo y SMS a tu contacto. Con modo prueba y sensibilidad configurable."),
                ChangelogItem("🎮", "Botones del manillar", "Asigna los botones de la moto a zoom, marcar punto, recentrar, REC, cambiar el dato del TFT o cancelar la alarma de caída."),
                ChangelogItem("🧾", "Registro de ruta", "Guarda en el móvil la conexión con el TFT, GPS, batería y lo que manda la moto, para exportarlo y mejorar la app. Resumen anónimo y envío de fallos opcionales."),
                ChangelogItem("✨", "Novedades", "Esta pantalla: lo nuevo de cada versión, en Ajustes → Novedades.")
            )
        ),
        ChangelogEntry(
            version = "0.4.0",
            date = "Noviembre 2026",
            items = listOf(
                ChangelogItem("🧭", "Generador de rutas", "Rutas punto a punto y circulares por km y rumbo, con perfiles de carretera y dificultad Trail/Off-Road/Enduro."),
                ChangelogItem("🎛️", "Botones del HUD", "Administrador de botones del HUD por guías en Ajustes."),
                ChangelogItem("🗂️", "GPX grandes", "Carga segura de tracks con más de 30.000 puntos."),
                ChangelogItem("🐞", "Reportes", "Botón de reporte de fallos y mejoras con análisis automático.")
            )
        )
    )

    fun baseVersion(version: String): String = version.substringBefore("-").trim()

    fun entryFor(version: String): ChangelogEntry? = entries.firstOrNull { it.version == baseVersion(version) }
}

@Composable
fun WhatsNewScreen(
    currentVersion: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(color = EnduPalette.Background, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "← Volver",
                    color = EnduPalette.Accent,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClose() }.padding(6.dp)
                )
                Text("Novedades", color = EnduPalette.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(60.dp))
            }
            HorizontalDivider(color = EnduPalette.Outline.copy(alpha = 0.5f))
            Box(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Changelog.entries.forEach { entry ->
                        val isCurrent = entry.version == Changelog.baseVersion(currentVersion)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = EnduPalette.Surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Versión ${entry.version}", color = EnduPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    if (isCurrent) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "INSTALADA",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(EnduPalette.Success).padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(entry.date, color = EnduPalette.TextMuted, fontSize = 11.sp)
                                }
                                entry.items.forEach { item ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text(item.emoji, fontSize = 18.sp, modifier = Modifier.width(30.dp))
                                        Column {
                                            Text(item.title, color = EnduPalette.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(item.description, color = EnduPalette.TextSecondary, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
