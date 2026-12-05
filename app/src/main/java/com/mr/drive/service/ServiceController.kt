package com.mr.drive.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mr.drive.core.Diag

object ServiceController {
    private fun launch(ctx: Context, action: String?) {
        try {
            val i = Intent(ctx, ConnectionForegroundService::class.java)
            if (action != null) i.action = action
            ContextCompat.startForegroundService(ctx, i)
        } catch (e: Exception) {
            Diag.log("SVC", "start failed: ${e.message}")
        }
    }

    fun start(ctx: Context) = launch(ctx, null)

    /** Drops any session and restarts discovery for the selected phone type and connection. */
    fun connectNow(ctx: Context) = launch(ctx, ConnectionForegroundService.ACTION_CONNECT_NOW)
}
