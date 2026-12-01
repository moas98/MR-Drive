package com.mr.drive.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.R
import com.mr.drive.core.LinkState
import com.mr.drive.core.Snapshot
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.ConnectionRadar
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.components.StatRow
import com.mr.drive.ui.theme.MrColors

private fun fmtBytes(b: Long): String = when {
    b >= 1_048_576 -> "%.1f MB".format(b / 1_048_576.0)
    b >= 1024 -> "%.1f KB".format(b / 1024.0)
    else -> "$b B"
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painterResource(R.drawable.mr_drive_logo), "logo", Modifier.size(48.dp))
        Text("MR-Drive", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
    }
}

@Composable
private fun StatusText(s: Snapshot) {
    Text(s.state.label, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = MrColors.Cyan)
    Text(s.detail, fontSize = 15.sp, color = MrColors.TextLo)
}

@Composable
private fun Telemetry(s: Snapshot, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth()) {
        Text("Live telemetry", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MrColors.TextHi)
        Spacer(Modifier.height(8.dp))
        StatRow("Transport", s.transport)
        StatRow("Device", s.device)
        StatRow("Codec", s.codec)
        StatRow("Frame rate", "${s.fps} FPS")
        StatRow("Packets", s.packets.toString())
        StatRow("Data", fmtBytes(s.bytes))
        StatRow("Service", if (s.serviceRunning) "Running" else "Stopped")
    }
}

@Composable
private fun Buttons(s: Snapshot, mod: Modifier, onSettings: () -> Unit, onDiag: () -> Unit, onDisconnect: () -> Unit) {
    BigButton("Settings", mod, onClick = onSettings)
    BigButton("Diagnostics", mod, color = MrColors.Hairline, contentColor = MrColors.TextHi, onClick = onDiag)
    if (s.state != LinkState.IDLE) BigButton("Disconnect", mod, color = MrColors.Danger, onClick = onDisconnect)
}

@Composable
fun HomeScreen(snap: Snapshot, onSettings: () -> Unit, onDiag: () -> Unit, onDisconnect: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(20.dp)) {
        val compact = maxWidth < 560.dp || maxHeight < 380.dp
        val landscape = maxWidth > maxHeight
        when {
            // Split-screen / floating window: single-glance dock
            compact -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                ConnectionRadar(snap.state, Modifier.size(88.dp))
                Column(Modifier.weight(1f)) { StatusText(snap) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Buttons(snap, Modifier, onSettings, onDiag, onDisconnect)
                }
            }
            // Widescreen cockpit: radar pane + telemetry pane
            landscape -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                    Header()
                    ConnectionRadar(snap.state, Modifier.weight(1f))
                    StatusText(snap)
                }
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(16.dp)) {
                    Telemetry(snap, Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                        Buttons(snap, Modifier.weight(1f), onSettings, onDiag, onDisconnect)
                    }
                }
            }
            // Rotated portrait cockpit
            else -> Column(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
                Header()
                ConnectionRadar(snap.state, Modifier.weight(1f))
                StatusText(snap)
                Telemetry(snap)
                Buttons(snap, Modifier.fillMaxWidth(), onSettings, onDiag, onDisconnect)
            }
        }
    }
}
