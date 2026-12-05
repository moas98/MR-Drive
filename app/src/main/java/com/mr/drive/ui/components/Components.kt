package com.mr.drive.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.R
import com.mr.drive.core.LinkState
import com.mr.drive.ui.theme.MrColors

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.clip(shape).background(MrColors.Surface).border(1.dp, MrColors.Hairline, shape).padding(20.dp),
        content = content
    )
}

@Composable
fun BigButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MrColors.Cyan,
    contentColor: Color = MrColors.Obsidian,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColor)
    ) { Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MrColors.TextLo, fontSize = 16.sp)
        Text(value, color = MrColors.TextHi, fontWeight = FontWeight.Medium, fontSize = 16.sp)
    }
}

@Composable
fun ConnectionRadar(state: LinkState, modifier: Modifier = Modifier) {
    val accent = when (state) {
        LinkState.STREAMING, LinkState.WIFI -> MrColors.Emerald
        LinkState.USB, LinkState.AOAP -> MrColors.Amber
        LinkState.ERROR -> MrColors.Danger
        else -> MrColors.Cyan
    }
    val t = rememberInfiniteTransition(label = "radar")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "p")
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2
            for (i in 0..2) {
                val f = (p + i / 3f) % 1f
                drawCircle(accent.copy(alpha = (1f - f) * 0.5f), radius = maxR * f, style = Stroke(3.dp.toPx()))
            }
            drawCircle(accent.copy(alpha = 0.12f), radius = maxR * 0.4f)
            drawCircle(accent, radius = maxR * 0.4f, style = Stroke(2.dp.toPx()))
        }
        Image(painterResource(R.drawable.mr_drive_logo), "MR-Drive", Modifier.fillMaxSize(0.55f))
    }
}

@Composable
fun ChoiceButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MrColors.Cyan else MrColors.Hairline,
            contentColor = if (selected) MrColors.Obsidian else MrColors.TextHi
        )
    ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}
