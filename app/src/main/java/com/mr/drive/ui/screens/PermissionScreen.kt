package com.mr.drive.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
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
import com.mr.drive.ui.components.GlassCard
import com.mr.drive.ui.components.GradientButton
import com.mr.drive.ui.components.StaggerIn
import com.mr.drive.ui.theme.MrColors

@Composable
fun PermissionScreen(missing: List<String>, onGrant: () -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(painterResource(R.drawable.mr_drive_logo), "logo", Modifier.size(96.dp))
            Text("Let us get ready", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi)
            Text("MR-Drive needs a few permissions to find and talk to your phone.", fontSize = 15.sp, color = MrColors.TextLo)
            GlassCard(Modifier.fillMaxWidth()) {
                PermissionManager.groups().forEachIndexed { i, (name, perms) ->
                    val ok = perms.none { it in missing }
                    StaggerIn(i) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(name, fontSize = 18.sp, color = MrColors.TextHi)
                            Icon(if (ok) Icons.Default.Check else Icons.Default.Lock, null,
                                tint = if (ok) MrColors.Emerald else MrColors.Amber, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
            GradientButton("Grant all and start", Modifier.fillMaxWidth(), pulse = true, onClick = onGrant)
        }
    }
}
