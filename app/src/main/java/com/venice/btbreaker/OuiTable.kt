package com.venice.btbreaker

object OuiTable {

    private data class Entry(val vendor: String, val risk: Risk)

    private val table: Map<Int, Entry> = buildMap {
        fun put(hex: String, vendor: String, risk: Risk) {
            put(hex.replace(":", "").toInt(16), Entry(vendor, risk))
        }

        listOf("00:1B:66", "00:2C:2C", "0C:8B:FD", "00:11:67", "FC:A8:9A",
            "AC:12:2F", "D0:3E:DE", "E4:5E:1B", "70:5A:0F", "A8:5E:45")
            .forEach { put(it, "JieLi/Bluetrum-class", Risk.HIGH) }

        listOf("00:1E:7C", "00:0E:6D", "00:1F:20", "5C:51:88", "98:B6:E9")
            .forEach { put(it, "Edifier/Bestechnic", Risk.HIGH) }

        listOf("00:9E:C8", "0C:1D:AF", "14:F6:5A", "20:82:C0", "28:6C:07",
            "34:CE:00", "50:8F:4C", "64:B4:73", "74:23:44", "78:11:DC",
            "8C:BE:BE", "A4:DA:22", "C4:0B:CB", "F0:B4:29", "F8:A4:5F")
            .forEach { put(it, "Xiaomi", Risk.MID) }

        listOf("00:18:82", "00:E0:FC", "08:19:A6", "20:F3:A3", "48:DB:50",
            "5C:7D:5E", "78:F5:FD", "8C:34:FD", "A0:8C:F8", "D0:7A:B5",
            "E0:24:7F", "F4:9F:F3").forEach { put(it, "Huawei/Honor", Risk.MID) }

        listOf("00:13:EF", "08:9E:08", "2C:BE:08", "68:9E:19", "7C:9E:BD", "A4:7B:9D")
            .forEach { put(it, "Anker/Soundcore", Risk.MID) }

        listOf("00:03:93", "00:0A:27", "00:0A:95", "00:17:F2", "00:1E:C2",
            "00:25:00", "3C:07:54", "40:6C:8F", "68:AB:1E", "70:11:24",
            "84:FC:FE", "88:63:DF", "8C:85:90", "98:01:A7", "A4:C3:61",
            "AC:BC:32", "B8:E8:56", "D0:81:7A", "DC:2B:2A", "F0:18:98", "F4:F1:5A")
            .forEach { put(it, "Apple", Risk.LOW) }

        listOf("00:12:FB", "00:15:99", "00:16:32", "00:1D:25", "08:37:3D",
            "28:39:5E", "34:23:BA", "38:AA:3C", "5C:0A:5B", "78:1F:DB",
            "84:25:DB", "A0:21:95", "C8:19:F7", "D8:57:EF", "E8:50:8B", "F4:9F:54")
            .forEach { put(it, "Samsung", Risk.LOW) }

        listOf("00:13:A9", "00:1D:BA", "00:24:BE", "30:F9:ED", "54:42:49", "78:84:3C", "FC:0F:E6")
            .forEach { put(it, "Sony", Risk.LOW) }

        listOf("00:0C:8A", "04:52:C7", "38:18:4C", "68:54:FD", "9C:28:EF")
            .forEach { put(it, "Bose", Risk.LOW) }

        listOf("00:1D:DF", "30:21:09", "78:5E:7C", "98:52:3D")
            .forEach { put(it, "JBL/Harman", Risk.MID) }

        listOf("00:1B:DC", "1C:7B:21", "50:1A:A5", "70:BF:92")
            .forEach { put(it, "Jabra/GN", Risk.MID) }

        listOf("00:04:76", "00:0B:E9", "04:8C:9A", "48:87:2D", "7C:1E:52")
            .forEach { put(it, "Poly/Plantronics", Risk.MID) }

        listOf("04:0D:8E", "2C:8A:72", "6C:8D:C1", "84:AD:8D")
            .forEach { put(it, "Beats", Risk.LOW) }
    }

    fun vendor(oui: Int): String? = table[oui]?.vendor
    fun risk(oui: Int): Risk = table[oui]?.risk ?: Risk.LOW

    fun ouiOf(mac: String): Int? = runCatching {
        val p = mac.split(":")
        (p[0].toInt(16) shl 16) or (p[1].toInt(16) shl 8) or p[2].toInt(16)
    }.getOrNull()
}
