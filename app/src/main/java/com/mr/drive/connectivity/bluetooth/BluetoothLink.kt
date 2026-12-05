package com.mr.drive.connectivity.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.Diag
import com.mr.drive.core.LinkState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID

/** RFCOMM listener + BLE advertiser. Always re-listens after a drop so reconnect is automatic. */
@SuppressLint("MissingPermission")
class BluetoothLink(private val ctx: Context, private val scope: CoroutineScope) {
    companion object { val SERVICE_UUID: UUID = UUID.fromString("4DE17A00-52CB-11E6-BDF4-0800200C9A66") }

    private val adapter: BluetoothAdapter? = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private var job: Job? = null
    @Volatile private var server: BluetoothServerSocket? = null
    @Volatile private var activeSock: BluetoothSocket? = null
    private val advCallback = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) { Diag.log("BLE", "advertise failed $errorCode") }
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) { Diag.log("BLE", "advertising") }
    }

    private fun granted(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    private fun canConnect() = Build.VERSION.SDK_INT < 31 || granted(Manifest.permission.BLUETOOTH_CONNECT)

    fun ensureAlive() { if (job?.isActive != true) start() }

    fun start() {
        val a = adapter ?: run { Diag.log("BT", "no Bluetooth adapter"); return }
        job = scope.launch(Dispatchers.IO) {
            startAdvertising(a)
            while (isActive) {
                try {
                    if (!a.isEnabled || !canConnect()) { delay(3000); continue }
                    val s = a.listenUsingRfcommWithServiceRecord("MR-Drive", SERVICE_UUID)
                    server = s
                    Diag.log("BT", "RFCOMM listening")
                    val sock = s.accept()
                    runCatching { s.close() }
                    handlePhone(sock)
                } catch (e: SecurityException) {
                    Diag.log("BT", "permission: ${e.message}"); delay(5000)
                } catch (e: IOException) {
                    if (isActive) delay(1000)
                }
            }
        }
    }

    private fun handlePhone(sock: BluetoothSocket) {
        activeSock = sock
        val name = runCatching { sock.remoteDevice.name ?: sock.remoteDevice.address }.getOrDefault("phone")
        Diag.log("BT", "phone connected: $name")
        ConnectionHub.update { it.copy(state = LinkState.BLUETOOTH, transport = "Bluetooth RFCOMM", device = name, detail = "Bluetooth connected, sending Wi-Fi details") }
        try {
            WirelessSetup.run(sock.inputStream, sock.outputStream)
        } catch (e: Exception) {
            Diag.log("BT", "link closed: ${e.message}")
        } finally {
            runCatching { sock.close() }
            activeSock = null
            if (ConnectionHub.state.value.state == LinkState.BLUETOOTH) ConnectionHub.reset("Bluetooth dropped, reconnecting")
        }
    }

    private fun startAdvertising(a: BluetoothAdapter) {
        if (Build.VERSION.SDK_INT >= 31 && !granted(Manifest.permission.BLUETOOTH_ADVERTISE)) return
        val adv = a.bluetoothLeAdvertiser ?: return
        val s = AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true).setTimeout(0).build()
        val data = AdvertiseData.Builder().setIncludeDeviceName(false).addServiceUuid(ParcelUuid(SERVICE_UUID)).build()
        val scan = AdvertiseData.Builder().setIncludeDeviceName(true).build()
        runCatching { adv.startAdvertising(s, data, scan, advCallback) }
    }

    fun stop() {
        job?.cancel()
        runCatching { server?.close() }
        runCatching { activeSock?.close() }
        runCatching { adapter?.bluetoothLeAdvertiser?.stopAdvertising(advCallback) }
    }
}
