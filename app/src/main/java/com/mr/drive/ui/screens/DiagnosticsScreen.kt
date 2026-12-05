package com.mr.drive.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.core.Diag
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.theme.MrColors

@Composable
fun DiagnosticsScreen() {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val lines by Diag.lines.collectAsState()
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Logs", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            BigButton("Copy", Modifier.weight(1f)) { clip.setText(AnnotatedString(lines.joinToString("\n"))) }
            BigButton("Share", Modifier.weight(1f), color = MrColors.Violet, contentColor = MrColors.TextHi) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
                runCatching { ctx.startActivity(Intent.createChooser(send, "Share log")) }
            }
            BigButton("Clear", Modifier.weight(1f), color = MrColors.Hairline, contentColor = MrColors.TextHi) { Diag.clear() }
        }
        GlassCard(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                items(lines) { l ->
                    val c = when {
                        l.contains("fail", true) || l.contains("error", true) || l.contains("rejected", true) -> MrColors.Danger
                        l.contains("complete", true) || l.contains("connected", true) || l.contains("streaming", true) -> MrColors.Emerald
                        else -> MrColors.TextLo
                    }
                    Text(l, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = c)
                }
            }
        }
    }
}
