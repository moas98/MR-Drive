package com.mr.drive.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaCodecList
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.components.SectionTitle
import com.mr.drive.ui.components.StaggerIn
import com.mr.drive.ui.components.StatusBanner
import com.mr.drive.ui.theme.MrColors

private data class CheckItem(val name: String, val ok: Boolean, val note: String)

private fun checks(ctx: Context): List<CheckItem> {
    val pm = ctx.packageManager
    fun f(n: String) = pm.hasSystemFeature(n)
    val h264 = runCatching {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { !it.isEncoder && it.supportedTypes.any { t -> t.equals("video/avc", true) } }
    }.getOrDefault(false)
    return listOf(
        CheckItem("USB host", f(PackageManager.FEATURE_USB_HOST), "Needed for cable connections"),
        CheckItem("Bluetooth", f(PackageManager.FEATURE_BLUETOOTH), "Needed to pair the phone"),
        CheckItem("Bluetooth LE", f(PackageManager.FEATURE_BLUETOOTH_LE), "Used for discovery"),
        CheckItem("Wi-Fi Direct", f(PackageManager.FEATURE_WIFI_DIRECT), "Needed for wireless Android Auto"),
        CheckItem("H.264 video decoder", h264, "Needed to show the phone screen"),
        CheckItem("Microphone", f(PackageManager.FEATURE_MICROPHONE), "Needed for voice assistant (not yet supported)")
    )
}

@Composable
fun GuideScreen() {
    val ctx = LocalContext.current
    val items = remember { checks(ctx) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Guide", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)

        StaggerIn(0) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("THIS SCREEN")
                Spacer(Modifier.height(8.dp))
                items.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (c.ok) Icons.Default.Check else Icons.Default.Warning, null,
                            tint = if (c.ok) MrColors.Emerald else MrColors.Amber, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(c.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MrColors.TextHi)
                            Text(c.note, fontSize = 13.sp, color = MrColors.TextLo)
                        }
                    }
                }
            }
        }

        val steps = listOf(
            "Android phone + USB" to "1. Choose Android Auto (or Auto) and USB cable.\n2. Plug the phone in with a data cable.\n3. Accept the USB prompt on the phone and on this screen.\n4. Press Connect now.",
            "Android phone + Bluetooth" to "1. Pair the phone with this screen in Bluetooth settings.\n2. Turn on Wireless Android Auto on the phone.\n3. Choose Bluetooth and press Connect now.\n4. Accept any Wi-Fi prompt on the phone.",
            "iPhone + USB adapter" to "1. Choose Apple CarPlay and USB cable.\n2. Plug a CarPlay USB adapter into this screen.\n3. Connect the iPhone to the adapter and press Connect now."
        )
        steps.forEachIndexed { i, (title, body) ->
            StaggerIn(i + 1) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MrColors.Cyan)
                    Spacer(Modifier.height(8.dp))
                    Text(body, fontSize = 15.sp, color = MrColors.TextHi)
                }
            }
        }

        StaggerIn(4) {
            StatusBanner(
                "About certification",
                "Android Auto only accepts head units certified by Google (error 7 means the certificate was refused), and CarPlay needs Apple MFi authentication hardware. Until MR-Drive is certified or uses a licensed adapter, phones may refuse to project.",
                MrColors.Amber
            )
        }
    }
}
