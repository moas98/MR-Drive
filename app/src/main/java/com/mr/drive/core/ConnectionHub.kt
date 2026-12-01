package com.mr.drive.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

enum class LinkState(val label: String) {
    IDLE("Scanning for phones"),
    BLUETOOTH("Bluetooth handshake"),
    WIFI("Wi-Fi link up"),
    USB("USB device attached"),
    AOAP("Switching to accessory mode"),
    NEGOTIATING("Negotiating protocol"),
    STREAMING("Streaming"),
    ERROR("Recovering")
}

data class Snapshot(
    val state: LinkState = LinkState.IDLE,
    val transport: String = "-",
    val device: String = "-",
    val detail: String = "Waiting for a phone",
    val packets: Long = 0,
    val bytes: Long = 0,
    val fps: Int = 0,
    val codec: String = "-",
    val serviceRunning: Boolean = false
)

/** Single source of truth for the UI. Every transition funnels through here. */
object ConnectionHub {
    private val _state = MutableStateFlow(Snapshot())
    val state: StateFlow<Snapshot> = _state

    fun update(f: (Snapshot) -> Snapshot) = _state.update(f)

    fun reset(reason: String) {
        Diag.log("HUB", "reset -> IDLE ($reason)")
        _state.update { Snapshot(serviceRunning = it.serviceRunning, detail = reason) }
    }
}
