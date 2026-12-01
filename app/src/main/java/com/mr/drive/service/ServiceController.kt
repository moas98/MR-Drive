package com.mr.drive.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mr.drive.core.Diag

object ServiceController {
    fun start(ctx: Context) {
        try {
            ContextCompat.startForegroundService(ctx, Intent(ctx, ConnectionForegroundService::class.java))
        } catch (e: Exception) {
            Diag.log("SVC", "start failed: ${e.message}")
        }
    }
}
