package com.venice.btbreaker

object LinkProbe {

    fun classify(t: Throwable): LinkResult {
        val m = (t.message ?: "").lowercase()
        return when {
            t is SecurityException -> LinkResult.Refused(-1)
            m.contains("busy") || m.contains("in use") -> LinkResult.StackBusy
            m.contains("timeout") || m.contains("timed out") -> LinkResult.Timeout
            m.contains("closed") || m.contains("reset") -> LinkResult.Rejected
            m.contains("refused") -> LinkResult.Refused(-4)
            else -> LinkResult.Refused(-9)
        }
    }

    fun classifyGatt(status: Int): LinkResult = when (status) {
        0 -> LinkResult.Aborted
        8, 62 -> LinkResult.Timeout
        19 -> LinkResult.Rejected
        22, 133 -> LinkResult.StackBusy
        else -> LinkResult.Refused(status)
    }
}
