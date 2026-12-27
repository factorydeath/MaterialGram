package app.materialgram.core.logging

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import android.util.Log
import app.materialgram.BuildConfig
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Единая точка фонового логирования MaterialGram.
 *
 * Запись в файл идёт через ограниченную очередь в отдельном потоке, поэтому вызовы
 * из UI, корутин, сервисов и фоновых задач не блокируют основной поток. Логи
 * ротируются по размеру и переживают перезапуск процесса. Дублируются в logcat.
 */
object AppLog {
    enum class Level(val label: String) {
        VERBOSE("V"),
        DEBUG("D"),
        INFO("I"),
        WARN("W"),
        ERROR("E"),
    }

    private sealed interface Item {
        data class Line(val text: String) : Item
        class Flush(val latch: CountDownLatch) : Item
    }

    private const val QUEUE_CAPACITY = 4096
    private val queue = LinkedBlockingQueue<Item>(QUEUE_CAPACITY)
    private val dropped = AtomicLong(0)
    private val initialized = AtomicBoolean(false)
    private val initLock = Any()

    @Volatile
    private var store: LogStore? = null

    private val formatter = ThreadLocal.withInitial {
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    }

    fun init(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        synchronized(initLock) {
            val appContext = context.applicationContext
            val processName = runCatching { Application.getProcessName() }.getOrNull().orEmpty()
            val logStore = LogStore(
                DiagnosticsPaths.logsDir(appContext),
                filePrefix = processLogPrefix(processName),
            )
            logStore.ensureDir()
            store = logStore
            startWriter(logStore)
            val device = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            i(
                "AppLog",
                "session started pid=${Process.myPid()} process=$processName " +
                    "version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) " +
                    "type=${BuildConfig.RELEASE_TYPE} device=$device",
            )
        }
    }

    private fun startWriter(logStore: LogStore) {
        Thread({
            while (true) {
                val first = try {
                    queue.take()
                } catch (_: InterruptedException) {
                    continue
                }
                val items = ArrayList<Item>(128)
                items += first
                queue.drainTo(items, 127)
                val lines = ArrayList<String>(items.size + 1)
                val latches = ArrayList<CountDownLatch>(2)
                val lost = dropped.getAndSet(0)
                if (lost > 0) {
                    lines += "${timestamp()} [W] [AppLog] dropped $lost log entries (queue overflow)"
                }
                for (item in items) {
                    when (item) {
                        is Item.Line -> lines += item.text
                        is Item.Flush -> latches += item.latch
                    }
                }
                if (lines.isNotEmpty() && !logStore.appendBatch(lines)) {
                    runCatching { Log.w("AppLog", "cannot write persistent log") }
                }
                latches.forEach { it.countDown() }
            }
        }, "MaterialGram-LogWriter").apply {
            isDaemon = true
            start()
        }
    }

    fun v(tag: String, message: String, throwable: Throwable? = null) = log(Level.VERBOSE, tag, message, throwable)
    fun d(tag: String, message: String, throwable: Throwable? = null) = log(Level.DEBUG, tag, message, throwable)
    fun i(tag: String, message: String, throwable: Throwable? = null) = log(Level.INFO, tag, message, throwable)
    fun w(tag: String, message: String, throwable: Throwable? = null) = log(Level.WARN, tag, message, throwable)
    fun e(tag: String, message: String, throwable: Throwable? = null) = log(Level.ERROR, tag, message, throwable)

    /** Событие раздела: единый тег Section/<раздел>, удобно фильтровать в экспорте. */
    fun section(section: String, event: String) = i("Section/$section", event)

    private fun log(level: Level, tag: String, message: String, throwable: Throwable?) {
        val body = if (throwable == null) {
            message
        } else {
            if (message.isBlank()) throwable.stackTraceToString().trimEnd()
            else message + "\n" + throwable.stackTraceToString().trimEnd()
        }
        val line = "${timestamp()} [${level.label}] [${Thread.currentThread().name}] $tag: $body"
        try {
            when (level) {
                Level.VERBOSE -> if (throwable != null) Log.v(tag, message, throwable) else Log.v(tag, message)
                Level.DEBUG -> if (throwable != null) Log.d(tag, message, throwable) else Log.d(tag, message)
                Level.INFO -> if (throwable != null) Log.i(tag, message, throwable) else Log.i(tag, message)
                Level.WARN -> if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
                Level.ERROR -> if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
            }
        } catch (_: Throwable) {
            // logcat может быть недоступен в тестовом окружении — файл всё равно пишем.
        }
        if (initialized.get()) enqueue(Item.Line(line))
    }

    private fun enqueue(item: Item) {
        if (queue.offer(item)) return
        dropped.incrementAndGet()
        queue.poll()
        if (!queue.offer(item)) dropped.incrementAndGet()
    }

    /** Дожидается записи уже поставленных в очередь строк (для экспорта и тестов). */
    fun flushNow(timeoutMs: Long = 750L): Boolean {
        if (!initialized.get()) return false
        val latch = CountDownLatch(1)
        val item = Item.Flush(latch)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (queue.offer(item)) {
                return try {
                    latch.await((deadline - System.currentTimeMillis()).coerceAtLeast(1L), TimeUnit.MILLISECONDS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    false
                }
            }
            try {
                Thread.sleep(5)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        return false
    }

    fun logFiles(): List<File> = store?.filesInOrder().orEmpty()

    fun tail(maxChars: Int): String = store?.tail(maxChars).orEmpty()

    /** Синхронно пишет строку краша в лог и logcat; вызывается из обработчика падения. */
    fun appendCrashLine(message: String) {
        val line = "${timestamp()} [CRASH] [${Thread.currentThread().name}] MaterialGramCrash: $message"
        runCatching { Log.e("MaterialGramCrash", message) }
        store?.appendNow(line)
    }

    private fun timestamp(nowMillis: Long = System.currentTimeMillis()): String {
        val time = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
        return time.format(formatter.get())
    }

    /** У каждого процесса свой файл, чтобы `:restart` и основной процесс не писали в один файл одновременно. */
    private fun processLogPrefix(processName: String): String {
        val suffix = processName.substringAfter(':', "").replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
        return if (suffix.isEmpty()) "app" else "app_$suffix"
    }
}
