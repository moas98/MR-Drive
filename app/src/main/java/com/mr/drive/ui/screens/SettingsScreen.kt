package com.mr.drive.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.settings.DriveSettings
import com.mr.drive.settings.Resolution
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.theme.MrColors

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(title, fontSize = 18.sp, color = MrColors.TextHi)
        Switch(checked, onChecked)
    }
}

@Composable
fun SettingsScreen(settings: DriveSettings, onChange: ((DriveSettings) -> DriveSettings) -> Unit, onBack: () -> Unit) {
    var dpi by remember(settings.dpi) { mutableFloatStateOf(settings.dpi.toFloat()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BigButton("Back", onClick = onBack)
            Text("Pro Settings", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Text("Video resolution", fontSize = 18.sp, color = MrColors.TextHi)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Resolution.values().forEach { r ->
                    FilterChip(settings.resolution == r, { onChange { it.copy(resolution = r) } },
                        { Text(r.label, fontSize = 16.sp) }, Modifier.heightIn(min = 56.dp))
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Text("Frame rate", fontSize = 18.sp, color = MrColors.TextHi)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60 to "60 FPS Ultra-Smooth", 30 to "30 FPS Power Save").forEach { (v, label) ->
                    FilterChip(settings.fps == v, { onChange { it.copy(fps = v) } },
                        { Text(label, fontSize = 16.sp) }, Modifier.heightIn(min = 56.dp))
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Text("UI density / icon scale: ${dpi.toInt()} DPI", fontSize = 18.sp, color = MrColors.TextHi)
            Slider(dpi, { dpi = it }, valueRange = 120f..400f,
                onValueChangeFinished = { onChange { it.copy(dpi = dpi.toInt()) } },
                modifier = Modifier.heightIn(min = 60.dp))
        }
        GlassCard(Modifier.fillMaxWidth()) {
            SwitchRow("Auto-launch on car boot", settings.autoLaunch) { v -> onChange { it.copy(autoLaunch = v) } }
            SwitchRow("Floating home pill", settings.floatingPill) { v -> onChange { it.copy(floatingPill = v) } }
        }
    }
}
