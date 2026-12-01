package com.mr.drive.protocol

import java.util.concurrent.atomic.AtomicReference

/** Holds the one active projection session. Lock-free to avoid deadlocks with session shutdown. */
object SessionManager {
    private val current = AtomicReference<ProjectionSession?>(null)

    fun begin(s: ProjectionSession) {
        current.getAndSet(s)?.stop("replaced by new connection")
        s.start()
    }
    fun onEnded(s: ProjectionSession) { current.compareAndSet(s, null) }
    fun stop(reason: String) { current.get()?.stop(reason) }
    fun touch(action: Int, x: Float, y: Float) { current.get()?.sendTouch(action, x, y) }
}
