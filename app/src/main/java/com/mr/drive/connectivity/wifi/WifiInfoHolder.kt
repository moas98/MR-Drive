package com.mr.drive.connectivity.wifi

/** Credentials of the head-unit Wi-Fi group, sent to the phone over Bluetooth. */
object WifiInfoHolder {
    @Volatile var ssid: String = ""
    @Volatile var key: String = ""
    @Volatile var bssid: String = "00:00:00:00:00:00"
    @Volatile var ip: String = "192.168.49.1"
}
