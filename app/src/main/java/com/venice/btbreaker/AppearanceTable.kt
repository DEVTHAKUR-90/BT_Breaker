package com.venice.btbreaker

object AppearanceTable {

    fun kindOf(appearance: Int?): DeviceKind? {
        if (appearance == null || appearance == 0) return null
        return when (appearance ushr 6) {
            0x03 -> when (appearance and 0x3F) {
                0x02 -> DeviceKind.MOUSE
                0x03, 0x04 -> DeviceKind.GAMEPAD
                else -> DeviceKind.KEYBOARD
            }
            0x04 -> DeviceKind.TV
            0x05 -> DeviceKind.BEACON
            0x06 -> DeviceKind.SENSOR
            0x0C -> when (appearance and 0x3F) {
                0x04 -> DeviceKind.CAR
                0x03 -> DeviceKind.SPEAKER
                else -> DeviceKind.HEADSET
            }
            else -> null
        }
    }

    fun weight(kind: DeviceKind): Float = when (kind) {
        DeviceKind.KEYBOARD, DeviceKind.MOUSE, DeviceKind.GAMEPAD -> 1.0f
        DeviceKind.HEADSET, DeviceKind.SPEAKER -> 0.8f
        DeviceKind.WEARABLE, DeviceKind.PHONE -> 0.6f
        else -> 0.35f
    }
}
