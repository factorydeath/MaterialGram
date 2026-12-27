package app.materialgram.core.logging

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import app.materialgram.BuildConfig
import java.io.InputStreamReader
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Обнаружение и учёт аварийных завершений:
 *  - перехват необработанных исключений с синхронной записью подробного отчёта;
 *  - чтение истории выходов процесса (API 30+) для нативных падений, ANR и ошибок инициализации,
 *    когда обработчик исключений не вызывается;
 *  - состояние для показа пользователю диалога с предложением отправить лог.
 */
object CrashCenter {
    data class CrashNotice(
        val id: String,
        val title: String,
        val summary: String,
        val detail: String,
        val kind: String,
        val timeMillis: Long,
    )

    private const val PREFS = "materialgram_diagnostics"
    private const val KEY_LAST_EXIT_CHECK = "last_exit_check_ms"
    private const val KEY_LAST_HANDLED_CRASH = "last_handled_crash_ms"
    private const val DEDUPE_HANDLED_MS = 15_000L
    private const val MAX_TRACE_CHARS = 32_000
    private const val MAX_LOG_TAIL_CHARS = 8_000

    private val handlerInstalled = AtomicBoolean(false)
    private val writeLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var store: CrashStore? = null

    private val _pendingNotice = MutableStateFlow<CrashNotice?>(null)
    val pendingNotice: StateFlow<CrashNotice?> = _pendingNotice.asStateFlow()

    /** Вызывается один раз при старте процесса после [AppLog.init]. */
    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        val crashStore = CrashStore(DiagnosticsPaths.crashesDir(app))
        crashStore.ensureDir()
        store = crashStore
        // Отчёты о прошлых запусках проверяет только основной процесс: именно его Activity
        // показывает диалог. Вспомогательный `:restart` не должен «съедать» отметку времени.
        if (DiagnosticsInfo.processName() == app.packageName) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ExitHistory.detect(app, crashStore)
                }
            }.onFailure { AppLog.w("CrashCenter", "exit reason check failed", it) }
            refreshPending(crashStore)
        }
    }

    /** Устанавливает глобальный обработчик необработанных исключений, сохраняя предыдущий. */
    fun installUncaughtHandler() {
        if (!handlerInstalled.compareAndSet(false, true)) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (thread != null) {
                runCatching { recordUncaught(thread.name, throwable) }
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    /** Пользователь закрыл уведомление о прошлом падении: больше не показываем эти отчёты. */
    fun dismissPending() {
        val crashStore = store ?: return
        crashStore.markAllSeen()
        _pendingNotice.value = null
    }

    /** Записывает отчёт о необработанном исключении. Потокобезопасно, синхронно. */
    private fun recordUncaught(threadName: String, throwable: Throwable) {
        val app = appContext ?: return
        val crashStore = store ?: return
        val now = System.currentTimeMillis()
        val stack = runCatching { throwable.stackTraceToString().take(MAX_TRACE_CHARS) }
            .getOrDefault(throwable::class.java.name)
        val summary = buildString {
            append(throwable::class.java.name)
            throwable.message?.takeIf { it.isNotBlank() }?.let { append(": ").append(it) }
        }.replace('\n', ' ').take(500)

        synchronized(writeLock) {
            // Синхронная запись в файл лога, чтобы последние строки попали и в tail, и в экспорт.
            runCatching {
                AppLog.appendCrashLine("FATAL EXCEPTION thread=$threadName: $summary\n$stack")
                AppLog.flushNow(250L)
            }
            val report = CrashReport.format(
                timeMillis = now,
                kind = CrashReport.KIND_UNCAUGHT,
                threadName = threadName,
                summary = summary,
                stackTrace = stack,
                recentLogs = AppLog.tail(MAX_LOG_TAIL_CHARS),
                processName = DiagnosticsInfo.processName(),
                appVersion = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                device = DiagnosticsInfo.deviceSummary(),
            )
            if (crashStore.write(report, now) != null) {
                runCatching {
                    // Процесс сейчас завершится: обычный apply() может не успеть записаться на диск.
                    app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putLong(KEY_LAST_HANDLED_CRASH, now)
                        .commit()
                }
            } else {
                AppLog.e("CrashCenter", "cannot write crash report")
            }
        }
    }

    private fun refreshPending(crashStore: CrashStore) {
        val file: File = crashStore.pendingReports().firstOrNull() ?: run {
            _pendingNotice.value = null
            return
        }
        val header = runCatching {
            CrashReport.parseHeader(file.readText(Charsets.UTF_8).take(4096))
        }.getOrDefault(CrashReport.Header(0L, "unknown", ""))
        _pendingNotice.value = CrashNotice(
            id = file.name,
            title = "Приложение аварийно завершилось",
            summary = CrashReport.kindTitle(header.kind),
            detail = header.summary,
            kind = header.kind,
            timeMillis = header.timeMillis,
        )
    }

    /**
     * Работа с журналом выходов процесса. Вынесено в отдельный объект, чтобы на Android 10
     * (API 29) классы ApplicationExitInfo загружались только внутри проверки версии.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private object ExitHistory {
        private val crashReasons = setOf(
            ApplicationExitInfo.REASON_CRASH,
            ApplicationExitInfo.REASON_CRASH_NATIVE,
            ApplicationExitInfo.REASON_ANR,
            ApplicationExitInfo.REASON_INITIALIZATION_FAILURE,
        )

        fun detect(app: Context, crashStore: CrashStore) {
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastCheck = prefs.getLong(KEY_LAST_EXIT_CHECK, 0L)
            if (lastCheck == 0L) {
                // Первый запуск: не показываем старые системные записи, только будущие падения.
                prefs.edit().putLong(KEY_LAST_EXIT_CHECK, now).commit()
                return
            }
            val manager = app.getSystemService(ActivityManager::class.java) ?: return
            val exits = runCatching {
                manager.getHistoricalProcessExitReasons(app.packageName, 0, 12)
            }.getOrNull().orEmpty()
            val lastHandled = prefs.getLong(KEY_LAST_HANDLED_CRASH, 0L)

            val relevant = exits
                .filter { it.reason in crashReasons }
                .filter { it.timestamp > lastCheck && it.timestamp <= now + 5_000L }
                .sortedBy { it.timestamp }

            for (exit in relevant) {
                val kind = when (exit.reason) {
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> CrashReport.KIND_NATIVE
                    ApplicationExitInfo.REASON_ANR -> CrashReport.KIND_ANR
                    ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> CrashReport.KIND_INIT
                    else -> CrashReport.KIND_UNCAUGHT
                }
                // Java-падение уже сохранено нашим обработчиком — не дублируем.
                if (exit.reason == ApplicationExitInfo.REASON_CRASH && lastHandled > 0L &&
                    abs(exit.timestamp - lastHandled) <= DEDUPE_HANDLED_MS
                ) {
                    continue
                }
                val description = exit.description?.trim().orEmpty().take(300)
                val summary = buildString {
                    append("reason=").append(exit.reason)
                    if (description.isNotEmpty()) append(", ").append(description)
                    append(", process=").append(exit.processName.orEmpty().ifBlank { "?" })
                    append(", importance=").append(exit.importance)
                    if (exit.status != 0) append(", status=").append(exit.status)
                }
                val trace = readTrace(exit)
                val report = CrashReport.format(
                    timeMillis = exit.timestamp,
                    kind = kind,
                    threadName = null,
                    summary = summary,
                    stackTrace = if (trace.isBlank()) {
                        "(системный отчёт без стек-трейса: процесс завершён системой)"
                    } else {
                        trace
                    },
                    recentLogs = AppLog.tail(MAX_LOG_TAIL_CHARS),
                    processName = exit.processName.orEmpty().ifBlank { DiagnosticsInfo.processName() },
                    appVersion = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    device = DiagnosticsInfo.deviceSummary(),
                )
                val file = crashStore.write(report, exit.timestamp)
                if (file != null) {
                    AppLog.w("CrashCenter", "previous ${CrashReport.kindTitle(kind)} detected: $summary")
                }
            }
            prefs.edit().putLong(KEY_LAST_EXIT_CHECK, now).commit()
        }

        private fun readTrace(exit: ApplicationExitInfo): String = runCatching {
            val stream = exit.traceInputStream ?: return ""
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                val buffer = CharArray(4096)
                val out = StringBuilder()
                while (out.length < MAX_TRACE_CHARS) {
                    val read = reader.read(buffer, 0, minOf(buffer.size, MAX_TRACE_CHARS - out.length))
                    if (read <= 0) break
                    out.append(buffer, 0, read)
                }
                out.toString().trim()
            }
        }.getOrDefault("")
    }
}
