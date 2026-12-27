package com.venice.btbreaker

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class Persisted(
    val version: Int = 5,
    val targets: List<Target> = emptyList(),
    val watchlist: Set<String> = emptySet(),
    val priors: Map<String, Prior> = emptyMap()
)

class Store(private val ctx: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(ctx.filesDir, "state.json")

    fun load(): Persisted = runCatching {
        if (!file.exists()) Persisted() else json.decodeFromString<Persisted>(file.readText())
    }.getOrDefault(Persisted())

    fun save(s: Persisted) = runCatching { file.writeText(json.encodeToString(s)) }.let { }

    fun clear() = runCatching { file.delete() }.let { }
}
