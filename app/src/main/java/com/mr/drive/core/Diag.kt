package com.mr.drive.core

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ring-buffer log shown in the Diagnostics console. Thread-safe. */
object Diag {
    private const val MAX = 400
    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines

    fun log(tag: String, msg: String) {
        Log.i("MRDrive/$tag", msg)
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        _lines.update { (it + "$ts [$tag] $msg").takeLast(MAX) }
    }

    fun clear() { _lines.value = emptyList() }
}
