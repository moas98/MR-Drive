package com.mr.drive

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.LinkState
import com.mr.drive.permissions.PermissionManager
import com.mr.drive.protocol.SessionManager
import com.mr.drive.service.ServiceController
import com.mr.drive.settings.SettingsRepository
import com.mr.drive.ui.components.AppBackground
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.screens.DiagnosticsScreen
import com.mr.drive.ui.screens.GuideScreen
import com.mr.drive.ui.screens.HomeScreen
import com.mr.drive.ui.screens.PermissionScreen
import com.mr.drive.ui.screens.ProjectionSurface
import com.mr.drive.ui.screens.SettingsScreen
import com.mr.drive.ui.theme.MrColors
import com.mr.drive.ui.theme.MrDriveTheme
import kotlinx.coroutines.delay

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    GUIDE("Guide", Icons.Default.Info),
    LOGS("Logs", Icons.Default.Menu),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { MrDriveTheme { MrDriveApp() } }
    }
}

@Composable
private fun IntroSplash() {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val s by animateFloatAsState(if (go) 1f else 0.6f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "s")
    val a by animateFloatAsState(if (go) 1f else 0f, tween(700), label = "a")
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.mr_drive_logo), null, Modifier.size(170.dp).graphicsLayer { scaleX = s; scaleY = s; alpha = a })
        Spacer(Modifier.height(16.dp))
        Text("MR-Drive", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MrColors.TextHi, modifier = Modifier.graphicsLayer { alpha = a })
        Text("Your phone, on your screen", fontSize = 16.sp, color = MrColors.TextLo, modifier = Modifier.graphicsLayer { alpha = a })
    }
}

@Composable
private fun Shell(tab: Tab, onTab: (Tab) -> Unit, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = maxWidth > maxHeight && maxWidth >= 640.dp
        val barColor = MrColors.Surface.copy(alpha = 0.92f)
        if (side) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(containerColor = barColor, contentColor = MrColors.TextHi) {
                    Spacer(Modifier.weight(1f))
                    Tab.values().forEach { t ->
                        NavigationRailItem(
                            selected = tab == t, onClick = { onTab(t) },
                            icon = { Icon(t.icon, t.label) }, label = { Text(t.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MrColors.Cyan, selectedTextColor = MrColors.Cyan,
                                indicatorColor = MrColors.Cyan.copy(alpha = 0.18f),
                                unselectedIconColor = MrColors.TextLo, unselectedTextColor = MrColors.TextLo
                            )
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                NavigationBar(containerColor = barColor, contentColor = MrColors.TextHi) {
                    Tab.values().forEach { t ->
                        NavigationBarItem(
                            selected = tab == t, onClick = { onTab(t) },
                            icon = { Icon(t.icon, t.label) }, label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MrColors.Cyan, selectedTextColor = MrColors.Cyan,
                                indicatorColor = MrColors.Cyan.copy(alpha = 0.18f),
                                unselectedIconColor = MrColors.TextLo, unselectedTextColor = MrColors.TextLo
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MrDriveApp() {
    val ctx = LocalContext.current
    val snap by ConnectionHub.state.collectAsState()
    val repo = remember { SettingsRepository.get(ctx) }
    val settings by repo.state.collectAsState()
    var missing by remember { mutableStateOf(PermissionManager.missing(ctx)) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var intro by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1400); intro = false }

    val overlayLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        missing = PermissionManager.missing(ctx)
        if (!PermissionManager.overlayGranted(ctx)) runCatching { overlayLauncher.launch(PermissionManager.overlayIntent(ctx)) }
    }

    LaunchedEffect(missing, settings.floatingPill) { if (missing.isEmpty()) ServiceController.start(ctx) }

    val stage = when {
        intro -> 0
        missing.isNotEmpty() -> 1
        snap.state == LinkState.STREAMING -> 2
        else -> 3
    }
    BackHandler(enabled = stage == 3 && tab != Tab.HOME) { tab = Tab.HOME }

    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(settings.dpi / 160f, base.fontScale)) {
        Surface(Modifier.fillMaxSize(), color = MrColors.Obsidian, contentColor = MrColors.TextHi) {
            AppBackground {
                AnimatedContent(stage, transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(300)) }, label = "stage") { st ->
                    when (st) {
                        0 -> IntroSplash()
                        1 -> PermissionScreen(missing) { permLauncher.launch(missing.toTypedArray()) }
                        2 -> Box(Modifier.fillMaxSize()) {
                            ProjectionSurface(Modifier.fillMaxSize())
                            BigButton("Exit", Modifier.align(Alignment.TopEnd).padding(12.dp)) { SessionManager.stop("Disconnected by user") }
                        }
                        else -> Shell(tab, { tab = it }) {
                            AnimatedContent(
                                tab,
                                transitionSpec = {
                                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                                    (slideInHorizontally(tween(380)) { it * dir / 5 } + fadeIn(tween(380))) togetherWith
                                        (slideOutHorizontally(tween(380)) { -it * dir / 5 } + fadeOut(tween(200)))
                                },
                                label = "tab"
                            ) { t ->
                                when (t) {
                                    Tab.HOME -> HomeScreen(
                                        snap, settings, { repo.update(it) },
                                        { ServiceController.connectNow(ctx) },
                                        { SessionManager.stop("Disconnected by user") }
                                    )
                                    Tab.GUIDE -> GuideScreen()
                                    Tab.LOGS -> DiagnosticsScreen()
                                    Tab.SETTINGS -> SettingsScreen(settings) { repo.update(it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
