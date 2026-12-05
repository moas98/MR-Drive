package com.mr.drive.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.R
import com.mr.drive.core.LinkState
import com.mr.drive.ui.theme.MrColors
import kotlinx.coroutines.delay

@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val shift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "shift")
    Box(
        modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MrColors.BgTop, MrColors.Obsidian)))
            .drawBehind {
                val r = size.maxDimension * 0.6f
                val c = Offset(size.width * (0.15f + 0.5f * shift), size.height * 0.1f)
                drawCircle(Brush.radialGradient(listOf(MrColors.Cyan.copy(alpha = 0.10f), Color.Transparent), center = c, radius = r), radius = r, center = c)
            },
        content = content
    )
}

@Composable
private fun rememberPressScale(src: MutableInteractionSource): Float {
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press"
    )
    return s
}

/** Fades and slides content in after a small per-index delay. */
@Composable
fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(70L * index); show = true }
    AnimatedVisibility(show, enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 6 }) { content() }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(MrColors.Surface2, MrColors.Surface)))
            .border(1.dp, MrColors.Hairline, shape)
            .padding(20.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MrColors.TextLo, letterSpacing = 1.2.sp)
}

@Composable
fun BigButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MrColors.Cyan,
    contentColor: Color = MrColors.Obsidian,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val sc = rememberPressScale(src)
    Button(
        onClick = onClick,
        interactionSource = src,
        modifier = modifier.heightIn(min = 64.dp).graphicsLayer { scaleX = sc; scaleY = sc },
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColor)
    ) { Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(MrColors.Emerald, MrColors.Cyan),
    pulse: Boolean = false,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val sc = rememberPressScale(src)
    val t = rememberInfiniteTransition(label = "glow")
    val glow by t.animateFloat(0.2f, 1f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.heightIn(min = 72.dp)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .shadow(if (pulse) (8 + 16 * glow).dp else 6.dp, shape, ambientColor = colors.first(), spotColor = colors.first())
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = MrColors.Obsidian, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun PhoneCard(title: String, subtitle: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val sc = rememberPressScale(src)
    val border by animateColorAsState(if (selected) MrColors.Cyan else MrColors.Hairline, tween(300), label = "b")
    val bg by animateColorAsState(if (selected) MrColors.Cyan.copy(alpha = 0.14f) else MrColors.Surface, tween(300), label = "bg")
    val tint by animateColorAsState(if (selected) MrColors.Cyan else MrColors.TextLo, tween(300), label = "t")
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(shape).background(bg)
            .border(if (selected) 2.dp else 1.dp, border, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(14.dp).heightIn(min = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Phone, null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi, textAlign = TextAlign.Center)
        Text(subtitle, fontSize = 12.sp, color = MrColors.TextLo, textAlign = TextAlign.Center)
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    BoxWithConstraints(modifier.fillMaxWidth().height(64.dp).clip(shape).background(MrColors.Surface2).border(1.dp, MrColors.Hairline, shape)) {
        val seg = maxWidth / options.size
        val x by animateDpAsState(seg * selected, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium), label = "seg")
        Box(
            Modifier.offset(x = x).width(seg).fillMaxHeight().padding(5.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(MrColors.Cyan, MrColors.Violet)))
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                val c by animateColorAsState(if (i == selected) MrColors.Obsidian else MrColors.TextHi, tween(250), label = "sc$i")
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) { Text(label, color = c, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
            }
        }
    }
}

@Composable
fun StepIndicator(steps: List<String>, current: Int, failed: Boolean, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(current.coerceIn(0, steps.size).toFloat() / steps.size, tween(600), label = "prog")
    Column(modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = if (failed) MrColors.Danger else MrColors.Emerald,
            trackColor = MrColors.Hairline
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            steps.forEachIndexed { i, label ->
                val done = i < current
                val active = i == current
                val color by animateColorAsState(
                    when {
                        failed && active -> MrColors.Danger
                        done -> MrColors.Emerald
                        active -> MrColors.Cyan
                        else -> MrColors.Hairline
                    }, tween(400), label = "step$i"
                )
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                        if (done) Icon(Icons.Default.Check, null, tint = MrColors.Obsidian, modifier = Modifier.size(20.dp))
                        else Text("${i + 1}", color = if (active) MrColors.Obsidian else MrColors.TextLo, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label, fontSize = 12.sp, color = if (done || active) MrColors.TextHi else MrColors.TextLo, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun StatusBanner(title: String, body: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(color.copy(alpha = 0.12f)).border(1.dp, color.copy(alpha = 0.6f), shape).padding(16.dp)
    ) {
        Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Text(body, color = MrColors.TextHi, fontSize = 14.sp)
    }
}

@Composable
fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape).background(MrColors.Surface).border(1.dp, MrColors.Hairline, shape).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MrColors.Cyan)
        Text(label, fontSize = 12.sp, color = MrColors.TextLo)
    }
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
    val target = when (state) {
        LinkState.STREAMING, LinkState.WIFI -> MrColors.Emerald
        LinkState.USB, LinkState.AOAP, LinkState.NEGOTIATING -> MrColors.Amber
        LinkState.ERROR -> MrColors.Danger
        else -> MrColors.Cyan
    }
    val accent by animateColorAsState(target, tween(600), label = "accent")
    val t = rememberInfiniteTransition(label = "radar")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "p")
    val breathe by t.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "br")
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2
            for (i in 0..2) {
                val f = (p + i / 3f) % 1f
                drawCircle(accent.copy(alpha = (1f - f) * 0.5f), radius = maxR * f, style = Stroke(3.dp.toPx()))
            }
            drawCircle(accent.copy(alpha = 0.14f), radius = maxR * 0.42f * breathe)
            drawCircle(accent, radius = maxR * 0.42f * breathe, style = Stroke(2.dp.toPx()))
        }
        Image(painterResource(R.drawable.mr_drive_logo), "MR-Drive", Modifier.fillMaxSize(0.55f))
    }
}

@Composable
fun ChoiceButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) MrColors.Cyan else MrColors.Hairline, tween(250), label = "cb")
    val fg by animateColorAsState(if (selected) MrColors.Obsidian else MrColors.TextHi, tween(250), label = "cf")
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg)
    ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}
