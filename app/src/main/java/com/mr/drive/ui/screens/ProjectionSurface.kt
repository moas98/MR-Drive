package com.mr.drive.ui.screens

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.mr.drive.media.decoder.VideoDecoder
import com.mr.drive.protocol.SessionManager

/** Decoder output surface. Touches are forwarded as normalised single-touch events. */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun ProjectionSurface(modifier: Modifier = Modifier) {
    AndroidView(modifier = modifier, factory = { ctx ->
        SurfaceView(ctx).apply {
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(h: SurfaceHolder) { VideoDecoder.attachSurface(h.surface) }
                override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {}
                override fun surfaceDestroyed(h: SurfaceHolder) { VideoDecoder.attachSurface(null) }
            })
            setOnTouchListener { v, e ->
                val action = when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> 14
                    MotionEvent.ACTION_MOVE -> 15
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> 16
                    else -> -1
                }
                if (action >= 0 && v.width > 0 && v.height > 0)
                    SessionManager.touch(action, e.x / v.width, e.y / v.height)
                true
            }
        }
    })
}
