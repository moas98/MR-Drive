package com.mr.drive.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.mr.drive.settings.DriveSettings
import com.mr.drive.settings.Link
import com.mr.drive.settings.Protocol
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.ChoiceButton
import com.mr.drive.ui.components.ConnectionRadar
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.components.StatRow
import com.mr.drive.ui.theme.MrColors

private fun fmtBytes(b: Long): String = when {
    b >= 1_048_576 -> "%.1f MB".format(b / 1_048_576.0)
    b >= 1024 -> "%.1f KB".format(b / 1024.0)
    else -> "$b B"
}

private fun hint(s: DriveSettings): String = when {
    s.protocol == Protocol.CARPLAY && s.link == Link.BLUETOOTH ->
        "Wireless CarPlay needs Apple MFi hardware, so it is not possible from software alone. Use USB with an adapter."
    s.protocol == Protocol.CARPLAY ->
        "Plug a CarPlay USB adapter (Carlinkit / AutoKit style) into this screen and connect your iPhone to it."
    s.protocol == Protocol.ANDROID_AUTO && s.link == Link.USB ->
        "Plug your Android phone in with a data cable and accept the USB prompt, then press Connect now."
    s.protocol == Protocol.ANDROID_AUTO ->
        "Pair the phone with this screen over Bluetooth, turn on Wireless Android Auto, then press Connect now."
    s.link == Link.USB ->
        "Auto mode: an Android phone starts Android Auto; an iPhone needs a CarPlay USB adapter. Plug in, then press Connect now."
    else ->
        "Auto mode over Bluetooth works for Android phones (Wireless Android Auto). Pair the phone, then press Connect now."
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
private fun ConnectPanel(s: DriveSettings, onChange: ((DriveSettings) -> DriveSettings) -> Unit, onConnectNow: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text("1. Phone type", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MrColors.TextHi)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Protocol.values().forEach { p ->
                ChoiceButton(p.label, s.protocol == p, Modifier.weight(1f)) { onChange { d -> d.copy(protocol = p) } }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("2. Connection", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MrColors.TextHi)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Link.values().forEach { l ->
                ChoiceButton(l.label, s.link == l, Modifier.weight(1f)) { onChange { d -> d.copy(link = l) } }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(hint(s), fontSize = 14.sp, color = MrColors.TextLo)
        Spacer(Modifier.height(12.dp))
        BigButton("Connect now", Modifier.fillMaxWidth(), color = MrColors.Emerald, onClick = onConnectNow)
    }
}

@Composable
private fun Telemetry(s: Snapshot) {
    GlassCard(Modifier.fillMaxWidth()) {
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
fun HomeScreen(
    snap: Snapshot,
    settings: DriveSettings,
    onChange: ((DriveSettings) -> DriveSettings) -> Unit,
    onConnectNow: () -> Unit,
    onSettings: () -> Unit,
    onDiag: () -> Unit,
    onDisconnect: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(20.dp)) {
        val compact = maxWidth < 560.dp || maxHeight < 380.dp
        val landscape = maxWidth > maxHeight
        when {
            compact -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                ConnectionRadar(snap.state, Modifier.size(88.dp))
                Column(Modifier.weight(1f)) { StatusText(snap) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton("Connect now", color = MrColors.Emerald, onClick = onConnectNow)
                    BigButton("Settings", onClick = onSettings)
                }
            }
            landscape -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                    Header()
                    ConnectionRadar(snap.state, Modifier.weight(1f))
                    StatusText(snap)
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
                    ConnectPanel(settings, onChange, onConnectNow)
                    Telemetry(snap)
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                        Buttons(snap, Modifier.weight(1f), onSettings, onDiag, onDisconnect)
                    }
                }
            }
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally
            ) {
                Header()
                ConnectionRadar(snap.state, Modifier.fillMaxWidth(0.6f))
                StatusText(snap)
                ConnectPanel(settings, onChange, onConnectNow)
                Telemetry(snap)
                Buttons(snap, Modifier.fillMaxWidth(), onSettings, onDiag, onDisconnect)
            }
        }
    }
}
