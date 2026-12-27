package com.venice.btbreaker

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.atomic.AtomicLong

class RadioWorker {

    companion object {
        const val P_PREEMPT = 0
        const val P_NORMAL = 5
        const val P_IDLE = 9
    }

    private class Op(val priority: Int, val seq: Long, val block: suspend () -> Unit)

    private val queue = PriorityBlockingQueue<Op>(64) { a, b ->
        if (a.priority != b.priority) a.priority - b.priority else a.seq.compareTo(b.seq)
    }
    private val seq = AtomicLong()
    private var scope: CoroutineScope? = null

    @Volatile private var running = false

    @Synchronized
    fun start() {
        if (running) return
        running = true
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = s
        s.launch(Dispatchers.IO) {
            while (running) {
                val op = runCatching { queue.take() }.getOrNull() ?: break
                runCatching { op.block() }
            }
        }
    }

    /** Clear first, then send the sentinel — clearing after would remove it. */
    @Synchronized
    fun stop() {
        running = false
        queue.clear()
        queue.offer(Op(P_PREEMPT, Long.MIN_VALUE) { })
        scope = null
    }

    suspend fun <T> run(priority: Int = P_NORMAL, block: suspend () -> T): T {
        val deferred = CompletableDeferred<Result<T>>()
        queue.offer(Op(priority, seq.incrementAndGet()) { deferred.complete(runCatching { block() }) })
        return deferred.await().getOrThrow()
    }
}
