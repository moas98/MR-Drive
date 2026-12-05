package com.mr.drive.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.mr.drive.ui.components.SectionTitle
import com.mr.drive.ui.components.Segmented
import com.mr.drive.ui.components.StaggerIn
import com.mr.drive.ui.theme.MrColors

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, color = MrColors.TextHi, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 13.sp, color = MrColors.TextLo)
        }
        Switch(
            checked, onChecked,
            colors = SwitchDefaults.colors(checkedTrackColor = MrColors.Emerald, checkedThumbColor = MrColors.Obsidian)
        )
    }
}

@Composable
fun SettingsScreen(settings: DriveSettings, onChange: ((DriveSettings) -> DriveSettings) -> Unit) {
    var dpi by remember(settings.dpi) { mutableFloatStateOf(settings.dpi.toFloat()) }
    val resolutions = Resolution.values()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Settings", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)

        StaggerIn(0) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("VIDEO")
                Spacer(Modifier.height(10.dp))
                Text("Resolution", fontSize = 16.sp, color = MrColors.TextHi)
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("Auto", "Full HD", "HD"), settings.resolution.ordinal) { i -> onChange { it.copy(resolution = resolutions[i]) } }
                Spacer(Modifier.height(16.dp))
                Text("Frame rate", fontSize = 16.sp, color = MrColors.TextHi)
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("60 FPS", "30 FPS"), if (settings.fps >= 60) 0 else 1) { i -> onChange { it.copy(fps = if (i == 0) 60 else 30) } }
            }
        }
        StaggerIn(1) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("DISPLAY")
                Spacer(Modifier.height(10.dp))
                Text("UI density: ${dpi.toInt()} DPI", fontSize = 16.sp, color = MrColors.TextHi)
                Slider(
                    dpi, { dpi = it }, valueRange = 120f..400f,
                    onValueChangeFinished = { onChange { it.copy(dpi = dpi.toInt()) } },
                    colors = SliderDefaults.colors(thumbColor = MrColors.Cyan, activeTrackColor = MrColors.Cyan, inactiveTrackColor = MrColors.Hairline),
                    modifier = Modifier.heightIn(min = 60.dp)
                )
            }
        }
        StaggerIn(2) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("BEHAVIOUR")
                SwitchRow("Auto-launch on boot", "Start the connection service when the car starts", settings.autoLaunch) { v -> onChange { it.copy(autoLaunch = v) } }
                SwitchRow("Floating home pill", "Quick return button above other apps", settings.floatingPill) { v -> onChange { it.copy(floatingPill = v) } }
            }
        }
        StaggerIn(3) {
            BigButton("Reset to defaults", Modifier.fillMaxWidth(), color = MrColors.Hairline, contentColor = MrColors.TextHi) {
                onChange { DriveSettings(dpi = it.dpi) }
            }
        }
    }
}
