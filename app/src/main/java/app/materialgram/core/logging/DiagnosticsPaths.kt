package app.materialgram.core.logging

import android.content.Context
import java.io.File

/** Внутренние пути диагностики: не попадают в резервные копии и чужие приложения напрямую. */
internal object DiagnosticsPaths {
    private val LOG_NAME = Regex("app(?:_[A-Za-z0-9_]+)?(?:\\.\\d+)?\\.log")

    fun logsDir(context: Context): File = File(context.filesDir, "diagnostics/logs")
    fun crashesDir(context: Context): File = File(context.filesDir, "diagnostics/crashes")

    /** Файл старого формата: оставляем для совместимости и включаем в экспорт. */
    fun legacyCrashFile(context: Context): File = File(context.filesDir, "crash_last.log")

    /**
     * Все файлы фоновых логов всех процессов приложения в хронологическом порядке:
     * ротированные файлы старше текущего, процессы с суффиксом (`app_restart.log`) не теряются.
     */
    fun logFiles(context: Context): List<File> =
        logsDir(context).listFiles { f -> f.isFile && LOG_NAME.matches(f.name) }
            ?.sortedWith(compareBy<File> { it.lastModified() }.thenBy { it.name })
            .orEmpty()
}
