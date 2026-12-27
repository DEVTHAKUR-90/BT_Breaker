package com.venice.btbreaker

import android.bluetooth.BluetoothClass

object Classifier {

    private const val RSSI_WINDOW = 5
    private const val PATH_LOSS_INDOOR = 2.5
    private const val DEFAULT_TX = -59
    const val CONFIDENCE_FLOOR = 0.45f

    private val hints: Map<DeviceKind, List<String>> = mapOf(
        DeviceKind.HEADSET to listOf("buds", "airpod", "headset", "headphone", "earbud", "freebuds", "tws", "beats", "jabra", "wh-", "wf-"),
        DeviceKind.SPEAKER to listOf("speaker", "soundbar", "boom", "flip", "charge", "jbl", "sonos", "echo", "homepod"),
        DeviceKind.KEYBOARD to listOf("keyboard", "kbd"),
        DeviceKind.MOUSE to listOf("mouse", "trackpad"),
        DeviceKind.WEARABLE to listOf("watch", "band", "amazfit", "gtr"),
        DeviceKind.PHONE to listOf("phone", "pixel", "galaxy", "redmi", "iphone"),
        DeviceKind.TV to listOf("tv", "bravia", "roku", "chromecast"),
        DeviceKind.CAR to listOf("car", "sync", "uconnect", "tesla"),
        DeviceKind.PRINTER to listOf("printer", "brother", "epson")
    )

    fun isRandomized(mac: String): Boolean {
        val first = mac.split(":").firstOrNull()?.toIntOrNull(16) ?: return false
        return first and 0x02 != 0
    }

    fun classify(
        mac: String, name: String?, cod: Int?, appearance: Int?,
        rssiHistory: List<Int>, txPower: Int?, sdpAnswered: Boolean
    ): Target {
        val randomized = isRandomized(mac)
        val oui = if (randomized) null else OuiTable.ouiOf(mac)
        val risk = oui?.let { OuiTable.risk(it) } ?: Risk.LOW

        var score = 0f
        var kind = DeviceKind.UNKNOWN

        AppearanceTable.kindOf(appearance)?.let {
            kind = it
            score += AppearanceTable.weight(it) * 0.45f
        }

        cod?.let { c ->
            val major = (c shr 8) and 0x1F
            val minor = (c shr 2) and 0x3F
            val audio = (c and BluetoothClass.Service.AUDIO) != 0
            if (kind == DeviceKind.UNKNOWN) {
                kind = when (major) {
                    BluetoothClass.Device.Major.PERIPHERAL -> when (minor) {
                        0x20 -> DeviceKind.MOUSE
                        0x30, 0x40 -> DeviceKind.GAMEPAD
                        0x10 -> DeviceKind.KEYBOARD
                        else -> DeviceKind.UNKNOWN
                    }
                    BluetoothClass.Device.Major.AUDIO_VIDEO -> when {
                        audio -> DeviceKind.HEADSET
                        minor == 0x01 || minor == 0x02 -> DeviceKind.WEARABLE
                        else -> DeviceKind.SPEAKER
                    }
                    BluetoothClass.Device.Major.WEARABLE -> DeviceKind.WEARABLE
                    BluetoothClass.Device.Major.PHONE -> DeviceKind.PHONE
                    BluetoothClass.Device.Major.COMPUTER -> DeviceKind.COMPUTER
                    BluetoothClass.Device.Major.IMAGING -> DeviceKind.PRINTER
                    BluetoothClass.Device.Major.TOY -> DeviceKind.GAMEPAD
                    else -> DeviceKind.UNKNOWN
                }
            }
            if (kind != DeviceKind.UNKNOWN) score += 0.30f
        }

        name?.lowercase()?.let { n ->
            for ((k, list) in hints) {
                if (list.any { n.contains(it) }) {
                    if (kind == DeviceKind.UNKNOWN) kind = k
                    score += 0.15f
                    break
                }
            }
        }

        if (sdpAnswered) score += 0.10f
        if (risk == Risk.HIGH) score += 0.08f
        if (randomized) score -= 0.12f

        val filtered = median(rssiHistory)
        val distance = if (filtered.isNaN()) Double.NaN
        else Math.pow(10.0, ((txPower ?: DEFAULT_TX) - filtered) / (10.0 * PATH_LOSS_INDOOR))

        return Target(
            mac = mac, name = name, cod = cod, appearance = appearance,
            oui = oui, vendor = oui?.let { OuiTable.vendor(it) }, vendorRisk = risk,
            kind = kind, rssi = rssiHistory.lastOrNull() ?: -127,
            rssiFiltered = filtered, distanceM = distance,
            randomized = randomized, confidence = score.coerceIn(0f, 1f)
        )
    }

    private fun median(v: List<Int>): Double {
        val w = v.takeLast(RSSI_WINDOW)
        if (w.isEmpty()) return Double.NaN
        val s = w.sorted()
        return if (s.size % 2 == 1) s[s.size / 2].toDouble()
        else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
    }

    fun plan(t: Target): List<Vector> = when {
        t.randomized -> listOf(Vector.GATT, Vector.PAGE)
        t.kind == DeviceKind.KEYBOARD || t.kind == DeviceKind.MOUSE || t.kind == DeviceKind.GAMEPAD ->
            listOf(Vector.HID, Vector.BOND, Vector.PAGE)
        t.tier == Tier.OWNED -> when (t.kind) {
            DeviceKind.HEADSET, DeviceKind.SPEAKER ->
                listOf(Vector.SLOT, Vector.AVRCP, Vector.PAGE)
            else -> listOf(Vector.PAGE, Vector.SDP)
        }
        t.tier == Tier.STRANGER_PAIRABLE && t.vendorRisk == Risk.HIGH ->
            listOf(Vector.BOND, Vector.PAGE, Vector.SDP, Vector.GATT)
        t.tier == Tier.STRANGER_PAIRABLE ->
            listOf(Vector.PAGE, Vector.BOND, Vector.SDP, Vector.RFCOMM)
        else -> listOf(Vector.PAGE, Vector.GATT, Vector.RFCOMM, Vector.SDP)
    }
}
