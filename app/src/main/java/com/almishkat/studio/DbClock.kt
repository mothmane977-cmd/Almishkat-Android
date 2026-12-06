package com.almishkat.studio

/** Injected persistence clock; timestamps must not be trusted from caller models. */
fun interface Clock { fun now(): Long }

object SystemDbClock : Clock {
    override fun now(): Long = System.currentTimeMillis()
}
