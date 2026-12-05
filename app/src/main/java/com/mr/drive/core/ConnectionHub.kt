package com.mr.drive.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

enum class LinkState(val label: String) {
    IDLE("Ready to connect"),
    BLUETOOTH("Bluetooth connected"),
    WIFI("Wi-Fi link up"),
    USB("USB device found"),
    AOAP("Preparing your phone"),
    NEGOTIATING("Securing connection"),
    STREAMING("Projecting"),
    ERROR("Recovering")
}

data class Snapshot(
    val state: LinkState = LinkState.IDLE,
    val transport: String = "-",
    val device: String = "-",
    val detail: String = "Choose your phone and press Connect now",
    val packets: Long = 0,
    val bytes: Long = 0,
    val fps: Int = 0,
    val codec: String = "-",
    val serviceRunning: Boolean = false,
    val lastError: String? = null
)

/** Single source of truth for the UI. Every transition funnels through here. */
object ConnectionHub {
    private val _state = MutableStateFlow(Snapshot())
    val state: StateFlow<Snapshot> = _state

    fun update(f: (Snapshot) -> Snapshot) = _state.update(f)

    fun reset(reason: String, isError: Boolean = false) {
        Diag.log("HUB", "reset -> IDLE ($reason)")
        _state.update {
            // On failure, keep the headline short and put the full detail only in the
            // error banner so the two never render the same sentence on top of each other.
            Snapshot(
                serviceRunning = it.serviceRunning,
                detail = if (isError) "Connection failed, see details below" else reason,
                lastError = if (isError) reason else null
            )
        }
    }
}
