package com.mr.drive.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.R
import com.mr.drive.core.LinkState
import com.mr.drive.core.Snapshot
import com.mr.drive.settings.DriveSettings
import com.mr.drive.settings.Link
import com.mr.drive.settings.Protocol
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.ConnectionRadar
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.components.GradientButton
import com.mr.drive.ui.components.MetricTile
import com.mr.drive.ui.components.PhoneCard
import com.mr.drive.ui.components.SectionTitle
import com.mr.drive.ui.components.Segmented
import com.mr.drive.ui.components.StatRow
import com.mr.drive.ui.components.StatusBanner
import com.mr.drive.ui.components.StepIndicator
import com.mr.drive.ui.theme.MrColors

private val STEPS = listOf("Detect", "Connect", "Secure", "Display")

private fun fmtBytes(b: Long): String = when {
    b >= 1_048_576 -> "%.1f MB".format(b / 1_048_576.0)
    b >= 1024 -> "%.1f KB".format(b / 1024.0)
    else -> "$b B"
}

private fun hint(s: DriveSettings): String = when {
    s.protocol == Protocol.CARPLAY && s.link == Link.BLUETOOTH ->
        "Wireless CarPlay needs Apple MFi hardware, so it cannot work from software alone. Use USB with a CarPlay adapter."
    s.protocol == Protocol.CARPLAY ->
        "Plug a CarPlay USB adapter into this screen and connect your iPhone to it."
    s.protocol == Protocol.ANDROID_AUTO && s.link == Link.USB ->
        "Plug your Android phone in with a data cable and accept the USB prompt."
    s.protocol == Protocol.ANDROID_AUTO ->
        "Pair the phone over Bluetooth and turn on Wireless Android Auto on the phone."
    s.link == Link.USB ->
        "Plug in your phone. Android phones start Android Auto, iPhones need a CarPlay adapter."
    else ->
        "Pair your Android phone over Bluetooth. Wireless Android Auto is used."
}

private fun currentStep(s: Snapshot): Int {
    val err = s.lastError
    if (err != null) return if (err.contains("TLS", true) || err.contains("security", true)) 2 else 1
    return when (s.state) {
        LinkState.IDLE -> 0
        LinkState.USB, LinkState.BLUETOOTH, LinkState.AOAP, LinkState.WIFI, LinkState.ERROR -> 1
        LinkState.NEGOTIATING -> 2
        LinkState.STREAMING -> 4
    }
}

private fun explain(err: String): String =
    if (err.contains("TLS", true) || err.contains("security", true))
        "The phone refused this screen's security certificate (Android Auto error 7). Android Auto only accepts Google-certified head units, so MR-Drive cannot pass this check until it is certified."
    else err

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painterResource(R.drawable.mr_drive_logo), "logo", Modifier.size(46.dp))
        Text("MR-Drive", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
    }
}

@Composable
private fun Hero(snap: Snapshot, fillRadar: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header()
        if (fillRadar) ConnectionRadar(snap.state, Modifier.weight(1f))
        else ConnectionRadar(snap.state, Modifier.fillMaxWidth(0.5f))
        // Keyed on (label, detail) together so the title and the line under it always swap as
        // one unit: animating them separately is what let an old and a new sentence render
        // on top of each other for a frame.
        AnimatedContent(snap.state.label to snap.detail, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) }, label = "title") { (title, detail) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(detail, fontSize = 15.sp, color = MrColors.TextLo, textAlign = TextAlign.Center)
            }
        }
        StepIndicator(STEPS, currentStep(snap), snap.lastError != null)
    }
}

@Composable
private fun ConnectCard(
    snap: Snapshot,
    s: DriveSettings,
    onChange: ((DriveSettings) -> DriveSettings) -> Unit,
    onConnectNow: () -> Unit,
    onDisconnect: () -> Unit
) {
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("1  PHONE TYPE")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            PhoneCard("Auto", "Detect phone", s.protocol == Protocol.AUTO, Modifier.weight(1f)) { onChange { it.copy(protocol = Protocol.AUTO) } }
            PhoneCard("Android Auto", "Android phone", s.protocol == Protocol.ANDROID_AUTO, Modifier.weight(1f)) { onChange { it.copy(protocol = Protocol.ANDROID_AUTO) } }
            PhoneCard("CarPlay", "iPhone", s.protocol == Protocol.CARPLAY, Modifier.weight(1f)) { onChange { it.copy(protocol = Protocol.CARPLAY) } }
        }
        Spacer(Modifier.height(18.dp))
        SectionTitle("2  CONNECTION")
        Spacer(Modifier.height(10.dp))
        Segmented(listOf("Bluetooth", "USB cable"), s.link.ordinal) { i -> onChange { it.copy(link = Link.values()[i]) } }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(hint(s), transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "hint") { h ->
            Text(h, fontSize = 14.sp, color = MrColors.TextLo)
        }
        Spacer(Modifier.height(16.dp))
        GradientButton("Connect now", Modifier.fillMaxWidth(), pulse = snap.state == LinkState.IDLE, onClick = onConnectNow)
        AnimatedVisibility(snap.state != LinkState.IDLE, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column {
                Spacer(Modifier.height(10.dp))
                BigButton("Disconnect", Modifier.fillMaxWidth(), color = MrColors.Danger, onClick = onDisconnect)
            }
        }
    }
}

@Composable
private fun Metrics(snap: Snapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            MetricTile("FPS", "${snap.fps}", Modifier.weight(1f))
            MetricTile("Packets", "${snap.packets}", Modifier.weight(1f))
            MetricTile("Data", fmtBytes(snap.bytes), Modifier.weight(1f))
        }
        GlassCard(Modifier.fillMaxWidth()) {
            StatRow("Transport", snap.transport)
            StatRow("Device", snap.device)
            StatRow("Codec", snap.codec)
        }
    }
}

@Composable
private fun ErrorBanner(snap: Snapshot) {
    val err = snap.lastError
    AnimatedVisibility(err != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        StatusBanner("Connection failed", explain(err ?: ""), MrColors.Danger)
    }
}

@Composable
fun HomeScreen(
    snap: Snapshot,
    settings: DriveSettings,
    onChange: ((DriveSettings) -> DriveSettings) -> Unit,
    onConnectNow: () -> Unit,
    onDisconnect: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
        val compact = maxWidth < 520.dp || maxHeight < 380.dp
        val landscape = maxWidth > maxHeight
        when {
            compact -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                ConnectionRadar(snap.state, Modifier.size(96.dp))
                Column(Modifier.weight(1f)) {
                    Text(snap.state.label, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
                    Text(snap.detail, fontSize = 14.sp, color = MrColors.TextLo)
                }
                GradientButton("Connect now", Modifier.width(190.dp), onClick = onConnectNow)
            }
            landscape -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp)) {
                Hero(snap, true, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
                    ErrorBanner(snap)
                    ConnectCard(snap, settings, onChange, onConnectNow, onDisconnect)
                    Metrics(snap)
                }
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
                Hero(snap, false, Modifier.fillMaxWidth())
                ErrorBanner(snap)
                ConnectCard(snap, settings, onChange, onConnectNow, onDisconnect)
                Metrics(snap)
            }
        }
    }
}
