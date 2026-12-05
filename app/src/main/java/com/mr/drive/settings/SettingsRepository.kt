package com.mr.drive.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Resolution(val label: String, val w: Int, val h: Int) {
    AUTO("Auto Native", 0, 0),
    FHD("1920x1080 Full HD", 1920, 1080),
    HD("1280x720 HD", 1280, 720)
}

enum class Protocol(val label: String) { AUTO("Auto (by phone)"), ANDROID_AUTO("Android Auto"), CARPLAY("Apple CarPlay") }
enum class Link(val label: String) { BLUETOOTH("Bluetooth"), USB("USB cable") }

data class DriveSettings(
    val resolution: Resolution = Resolution.AUTO,
    val fps: Int = 60,
    val dpi: Int = 240,
    val autoLaunch: Boolean = true,
    val floatingPill: Boolean = false,
    val protocol: Protocol = Protocol.AUTO,
    val link: Link = Link.USB
)

class SettingsRepository private constructor(ctx: Context) {
    private val app = ctx.applicationContext
    private val prefs = app.getSharedPreferences("mr_drive", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<DriveSettings> = _state

    private fun load() = DriveSettings(
        resolution = runCatching { Resolution.valueOf(prefs.getString("res", "AUTO")!!) }.getOrDefault(Resolution.AUTO),
        fps = prefs.getInt("fps", 60),
        dpi = prefs.getInt("dpi", app.resources.displayMetrics.densityDpi.coerceIn(120, 400)),
        autoLaunch = prefs.getBoolean("auto", true),
        floatingPill = prefs.getBoolean("pill", false),
        protocol = runCatching { Protocol.valueOf(prefs.getString("proto", "AUTO")!!) }.getOrDefault(Protocol.AUTO),
        link = runCatching { Link.valueOf(prefs.getString("link", "USB")!!) }.getOrDefault(Link.USB)
    )

    fun update(f: (DriveSettings) -> DriveSettings) {
        val n = f(_state.value)
        _state.value = n
        prefs.edit().putString("res", n.resolution.name).putInt("fps", n.fps).putInt("dpi", n.dpi)
            .putBoolean("auto", n.autoLaunch).putBoolean("pill", n.floatingPill)
            .putString("proto", n.protocol.name).putString("link", n.link.name).apply()
    }

    companion object {
        @Volatile private var inst: SettingsRepository? = null
        fun get(ctx: Context): SettingsRepository =
            inst ?: synchronized(this) { inst ?: SettingsRepository(ctx).also { inst = it } }
    }
}
