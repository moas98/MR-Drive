package com.mr.drive.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mr.drive.permissions.PermissionManager
import com.mr.drive.settings.SettingsRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val a = i.action
        if (a == Intent.ACTION_BOOT_COMPLETED || a == "android.intent.action.QUICKBOOT_POWERON") {
            if (SettingsRepository.get(c).state.value.autoLaunch && PermissionManager.missing(c).isEmpty()) {
                ServiceController.start(c)
            }
        }
    }
}
