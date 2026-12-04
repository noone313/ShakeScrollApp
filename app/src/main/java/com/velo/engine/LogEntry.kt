package com.velo.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A single shake/scroll event logged for the sandbox debug view. */
data class LogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val acceleration: Float,
    val isExecuted: Boolean,
    val reason: String,
    val packageName: String = ""
) {
    val formattedTime: String
        get() {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
}
