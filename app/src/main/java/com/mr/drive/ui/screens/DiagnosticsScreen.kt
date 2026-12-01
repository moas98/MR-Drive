package com.mr.drive.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.core.Diag
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.theme.MrColors

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val lines by Diag.lines.collectAsState()
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.scrollToItem(lines.lastIndex) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BigButton("Back", onClick = onBack)
            BigButton("Clear", color = MrColors.Hairline, contentColor = MrColors.TextHi) { Diag.clear() }
            Text("Diagnostic console", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
        }
        GlassCard(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                items(lines) { Text(it, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = MrColors.TextLo) }
            }
        }
    }
}
