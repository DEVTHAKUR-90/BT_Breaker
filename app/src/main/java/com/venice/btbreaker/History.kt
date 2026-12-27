package com.venice.btbreaker

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object History {

    private const val SCHEMA = 5

    private fun esc(s: String) = s.replace("\"", "'").replace("\n", " ")

    fun append(ctx: Context, l: LogLine, t: Target?) = runCatching {
        File(ctx.filesDir, "attempts.jsonl").appendText(
            """{"v":$SCHEMA,"t":${l.at},"mac":"${l.mac}","kind":"${t?.kind}","vendor":"${esc(t?.vendor ?: "")}","rssi":${t?.rssi ?: 0},"conf":${t?.confidence ?: 0f},"vector":"${l.vector}","outcome":"${l.outcome}","note":"${esc(l.note)}"}""" + "\n"
        )
    }.let { }

    fun export(ctx: Context, log: List<LogLine>, targets: List<Target>): File? = runCatching {
        val byMac = targets.associateBy { it.mac }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val out = File(dir, "btbreaker-$stamp.csv")

        fun cell(v: String) = if (v.contains(',') || v.contains('"')) "\"${v.replace("\"", "\"\"")}\"" else v

        out.bufferedWriter().use { w ->
            w.write("schema,epoch_ms,mac,kind,vendor,risk,rssi,confidence,randomized,transport,vector,outcome,note\n")
            log.forEach { l ->
                val t = byMac[l.mac]
                w.write(listOf(
                    SCHEMA.toString(), l.at.toString(), l.mac,
                    t?.kind?.name ?: "UNKNOWN", cell(t?.vendor ?: ""), t?.vendorRisk?.name ?: "LOW",
                    (t?.rssi ?: 0).toString(), (t?.confidence ?: 0f).toString(),
                    (t?.randomized ?: false).toString(), t?.transport?.name ?: "CLASSIC",
                    l.vector.name, l.outcome.name, cell(l.note)
                ).joinToString(","))
                w.write("\n")
            }
        }
        out
    }.getOrNull()

    fun share(ctx: Context, f: File) = runCatching {
        ctx.startActivity(
            Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Export attempts").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.let { }
}
