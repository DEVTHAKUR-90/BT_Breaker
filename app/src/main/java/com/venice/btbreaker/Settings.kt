package com.venice.btbreaker

import android.content.Context

class Settings(ctx: Context) {

    private val sp = ctx.getSharedPreferences("breaker", Context.MODE_PRIVATE)

    var autoAttack: Boolean
        get() = sp.getBoolean("auto", true)
        set(v) = sp.edit().putBoolean("auto", v).apply()

    var aggression: Int
        get() = sp.getInt("aggr", 2)
        set(v) = sp.edit().putInt("aggr", v.coerceIn(1, 3)).apply()

    var maxRange: Double
        get() = sp.getFloat("range", 25f).toDouble()
        set(v) = sp.edit().putFloat("range", v.toFloat()).apply()

    var dwell: Boolean
        get() = sp.getBoolean("dwell", true)
        set(v) = sp.edit().putBoolean("dwell", v).apply()

    val maxStrikes: Int get() = when (aggression) { 1 -> 4; 3 -> 9; else -> 6 }
    val bondCycles: Int get() = when (aggression) { 1 -> 2; 3 -> 5; else -> 3 }
    val maxConcurrent: Int get() = when (aggression) { 1 -> 2; 3 -> 6; else -> 4 }
    val cooldownMs: Long get() = when (aggression) { 1 -> 4_000L; 3 -> 800L; else -> 2_000L }
    val dwellMs: Long get() = when (aggression) { 1 -> 15_000L; 3 -> 60_000L; else -> 30_000L }
}
