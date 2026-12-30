package com.glasssky.app.data

/** What time it is, in seconds since 1970. Tests can make it any time they like. */
object Clock {
    @Volatile
    var stand: (() -> Long)? = null
    fun now(): Long = stand?.invoke() ?: (System.currentTimeMillis() / 1000)
}
