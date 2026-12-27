package com.venice.btbreaker

import kotlinx.serialization.Serializable

enum class Transport { CLASSIC, LE }
enum class Vector { PAGE, SDP, BOND, SLOT, HID, GATT, RFCOMM, AVRCP, SPOOF }
enum class Outcome { OK, REFUSED, TIMEOUT, STACK_BUSY, REJECTED, UNSUPPORTED, ABORTED }
enum class Phase {
    IDLE, PROBE, PAGE_STORM, SDP_FLOOD, BOND_CHURN, SLOT_SATURATE,
    GATT_PROBE, RFCOMM_PROBE, HID_STEAL, AVRCP_HAMMER, CAMP,
    DWELL, HOLD, COOLDOWN, ABORT
}
enum class Tier { OWNED, STRANGER_PAIRABLE, STRANGER_LOCKED }
enum class Risk { HIGH, MID, LOW }
enum class DeviceKind {
    HEADSET, SPEAKER, WEARABLE, KEYBOARD, MOUSE, GAMEPAD, PHONE,
    COMPUTER, TV, CAR, PRINTER, BEACON, SENSOR, UNKNOWN
}

sealed interface LinkResult {
    data class Ok(val detail: String) : LinkResult
    data class Refused(val code: Int) : LinkResult
    data object Timeout : LinkResult
    data object StackBusy : LinkResult
    data object Rejected : LinkResult
    data object Unsupported : LinkResult
    data object Aborted : LinkResult

    val isOk get() = this is Ok
}

@Serializable
data class Target(
    val mac: String,
    val name: String? = null,
    val cod: Int? = null,
    val appearance: Int? = null,
    val oui: Int? = null,
    val vendor: String? = null,
    val vendorRisk: Risk = Risk.LOW,
    val kind: DeviceKind = DeviceKind.UNKNOWN,
    val transport: Transport = Transport.CLASSIC,
    val rssi: Int = -127,
    val rssiFiltered: Double = -127.0,
    val distanceM: Double = Double.NaN,
    val randomized: Boolean = false,
    val confidence: Float = 0f,
    val bonded: Boolean = false,
    val connected: Boolean = false,
    val pairable: Boolean = false,
    val occupied: Boolean = false,
    val onWatchlist: Boolean = false,
    val firstSeen: Long = 0L,
    val lastSeen: Long = 0L,
    val attempts: Int = 0,
    val successes: Int = 0
) {
    val tier: Tier
        get() = when {
            bonded -> Tier.OWNED
            pairable -> Tier.STRANGER_PAIRABLE
            else -> Tier.STRANGER_LOCKED
        }

    val successRate: Float get() = if (attempts == 0) 0f else successes.toFloat() / attempts
    val label: String get() = name?.takeIf { it.isNotBlank() } ?: mac

    val distanceText: String
        get() = when {
            distanceM.isNaN() -> "—"
            distanceM < 10 -> String.format("%.1fm", distanceM)
            else -> "${distanceM.toInt()}m"
        }

    val sortKey: Float
        get() = confidence * (1f / ((if (distanceM.isNaN()) 12.0 else distanceM).toFloat() + 1f))
}

data class Session(
    val mac: String,
    var phase: Phase = Phase.IDLE,
    var strikes: Int = 0,
    var resumeRequested: Boolean = false,
    var stopped: Boolean = false
)

data class Stats(val discovered: Int = 0, val owned: Int = 0, val held: Int = 0, val taken: Int = 0)

data class LogLine(val at: Long, val mac: String, val vector: Vector, val outcome: Outcome, val note: String)

data class BreakerState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val luring: Boolean = false,
    val phaseLabel: String = "idle",
    val targets: List<Target> = emptyList(),
    val stats: Stats = Stats(),
    val watchlist: Set<String> = emptySet(),
    val log: List<LogLine> = emptyList(),
    val aggression: Int = 2,
    val maxRange: Double = 25.0
)
