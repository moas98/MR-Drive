package com.mr.drive

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.LinkState
import com.mr.drive.permissions.PermissionManager
import com.mr.drive.protocol.SessionManager
import com.mr.drive.service.ServiceController
import com.mr.drive.settings.SettingsRepository
import com.mr.drive.ui.components.BigButton
import com.mr.drive.ui.screens.*
import com.mr.drive.ui.theme.MrColors
import com.mr.drive.ui.theme.MrDriveTheme

private enum class Screen { HOME, SETTINGS, DIAG }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { MrDriveTheme { MrDriveApp() } }
    }
}

@Composable
private fun MrDriveApp() {
    val ctx = LocalContext.current
    val snap by ConnectionHub.state.collectAsState()
    val repo = remember { SettingsRepository.get(ctx) }
    val settings by repo.state.collectAsState()
    var missing by remember { mutableStateOf(PermissionManager.missing(ctx)) }
    var screen by remember { mutableStateOf(Screen.HOME) }

    val overlayLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        missing = PermissionManager.missing(ctx)
        // Overlay is optional (only the floating pill needs it); some AOSP head units lack the settings page.
        if (!PermissionManager.overlayGranted(ctx)) runCatching { overlayLauncher.launch(PermissionManager.overlayIntent(ctx)) }
    }

    LaunchedEffect(missing, settings.floatingPill) { if (missing.isEmpty()) ServiceController.start(ctx) }
    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    // Custom DPI slider rescales the app UI (icon sizing on large panels).
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(settings.dpi / 160f, base.fontScale)) {
        Surface(Modifier.fillMaxSize(), color = MrColors.Obsidian, contentColor = MrColors.TextHi) {
            when {
                missing.isNotEmpty() -> PermissionScreen(missing) { permLauncher.launch(missing.toTypedArray()) }
                snap.state == LinkState.STREAMING -> Box(Modifier.fillMaxSize()) {
                    ProjectionSurface(Modifier.fillMaxSize())
                    BigButton("Exit", Modifier.align(Alignment.TopEnd).padding(12.dp)) { SessionManager.stop("Disconnected by user") }
                }
                else -> when (screen) {
                    Screen.HOME -> HomeScreen(snap, settings, { repo.update(it) }, { ServiceController.connectNow(ctx) },
                        { screen = Screen.SETTINGS }, { screen = Screen.DIAG },
                        { SessionManager.stop("Disconnected by user") })
                    Screen.SETTINGS -> SettingsScreen(settings, { repo.update(it) }, { screen = Screen.HOME })
                    Screen.DIAG -> DiagnosticsScreen { screen = Screen.HOME }
                }
            }
        }
    }
}
