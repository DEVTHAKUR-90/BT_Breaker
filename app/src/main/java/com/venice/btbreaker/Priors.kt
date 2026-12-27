package com.venice.btbreaker

import kotlinx.serialization.Serializable
import kotlin.math.ln
import kotlin.math.sqrt

@Serializable
data class Prior(val alpha: Double = 1.0, val beta: Double = 1.0) {
    val mean: Double get() = alpha / (alpha + beta)
    val trials: Double get() = alpha + beta - 2.0
}

class Priors(initial: Map<String, Prior> = emptyMap()) {

    private val map = HashMap<String, Prior>(initial)
    private var total = 1.0

    private fun key(k: DeviceKind, v: Vector) = "${k.name}|${v.name}"

    fun score(k: DeviceKind, v: Vector): Double {
        val p = map[key(k, v)] ?: Prior()
        if (p.trials <= 0.0) return 0.55
        return p.mean + sqrt(2.0 * ln(total.coerceAtLeast(2.0)) / p.trials)
    }

    fun record(k: DeviceKind, v: Vector, ok: Boolean) {
        val kk = key(k, v)
        val p = map[kk] ?: Prior()
        map[kk] = if (ok) p.copy(alpha = p.alpha + 1) else p.copy(beta = p.beta + 1)
        total += 1
    }

    fun winRate(k: DeviceKind, v: Vector): Float = (map[key(k, v)] ?: Prior()).mean.toFloat()

    fun snapshot(): Map<String, Prior> = map.toMap()

    fun decay(f: Double = 0.985) = map.replaceAll { _, p ->
        Prior((p.alpha * f).coerceAtLeast(0.5), (p.beta * f).coerceAtLeast(0.5))
    }

    fun rank(t: Target, plan: List<Vector>): List<Vector> = plan.sortedByDescending { score(t.kind, it) }
}
