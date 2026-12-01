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
import com.mr.drive.permissions.PermissionManager
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.theme.MrColors

@Composable
fun PermissionScreen(missing: List<String>, onGrant: () -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), contentAlignment = Alignment.Center) {
        GlassCard(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.mr_drive_logo), "logo", Modifier.size(56.dp))
                Text("System Readiness & Permissions", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
            }
            Spacer(Modifier.height(16.dp))
            PermissionManager.groups().forEach { (name, perms) ->
                val ok = perms.none { it in missing }
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween) {
                    Text(name, fontSize = 18.sp, color = MrColors.TextHi)
                    Text(if (ok) "Ready" else "Needed", fontSize = 18.sp, color = if (ok) MrColors.Emerald else MrColors.Amber)
                }
            }
            Spacer(Modifier.height(16.dp))
            BigButton("Grant All & Activate", Modifier.fillMaxWidth(), onClick = onGrant)
        }
    }
}
