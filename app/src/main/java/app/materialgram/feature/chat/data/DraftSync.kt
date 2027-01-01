package app.materialgram.feature.chat.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Только отложенные записи можно отменять. Отправленный запрос TDLib завершается до очистки. */
internal class DraftSync(private val scope: CoroutineScope, private val delayMs: Long) {
    private val pending = mutableMapOf<Long, Job>()
    private val requests = Mutex()

    fun schedule(chatId: Long, write: suspend () -> Unit) {
        val job = scope.launch(start = CoroutineStart.LAZY) {
            delay(delayMs)
            requests.withLock {
                val mine = coroutineContext[Job]
                val selected = synchronized(pending) {
                    if (pending[chatId] == mine) pending.remove(chatId) else null
                }
                if (selected != null) write()
            }
        }
        synchronized(pending) { pending.put(chatId, job) }?.cancel()
        job.start()
    }

    fun cancel(chatId: Long) {
        synchronized(pending) { pending.remove(chatId) }?.cancel()
    }

    suspend fun clearAll(clear: suspend () -> Unit) = requests.withLock {
        val stale = synchronized(pending) { pending.values.toList().also { pending.clear() } }
        stale.forEach { it.cancel() }
        clear()
    }
}
