package com.venice.btbreaker

import kotlinx.coroutines.delay

/** Dwell-and-wait. Pressure ticks keep page scan warm; strikes on the drop. */
class Dwell(
    private val page: suspend () -> LinkResult,
    private val onTick: (Long) -> Unit
) {
    suspend fun hold(windowMs: Long, pressureMs: Long = 3_000, isDown: () -> Boolean): Boolean {
        val start = System.currentTimeMillis()
        var next = start + pressureMs

        while (true) {
            val elapsed = System.currentTimeMillis() - start
            if (elapsed >= windowMs) return false
            onTick((windowMs - elapsed).coerceAtLeast(0))
            if (isDown()) return true

            val now = System.currentTimeMillis()
            if (now >= next) {
                page()
                next = now + pressureMs
            }
            delay(110)
        }
    }
}
