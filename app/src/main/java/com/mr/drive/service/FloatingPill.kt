package com.mr.drive.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.mr.drive.MainActivity

/** Tiny always-on-top "MR" pill that returns to the app. Requires the overlay permission. */
class FloatingPill(private val ctx: Context) {
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: TextView? = null

    fun show() {
        if (view != null || !Settings.canDrawOverlays(ctx)) return
        val d = ctx.resources.displayMetrics.density
        val tv = TextView(ctx).apply {
            text = "MR"
            textSize = 20f
            setTextColor(0xFF090C12.toInt())
            gravity = Gravity.CENTER
            minimumHeight = (64 * d).toInt()
            minimumWidth = (96 * d).toInt()
            background = GradientDrawable().apply { cornerRadius = 200f; setColor(0xFF00E5FF.toInt()) }
            setOnClickListener {
                ctx.startActivity(Intent(ctx, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
            }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = (24 * d).toInt() }
        runCatching { wm.addView(tv, lp); view = tv }
    }

    fun hide() {
        view?.let { runCatching { wm.removeView(it) } }
        view = null
    }
}
