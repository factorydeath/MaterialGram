package app.materialgram.core.logging

import android.app.Application
import android.os.Build

/** Короткая сводка об устройстве и процессе для заголовков диагностических отчётов. */
object DiagnosticsInfo {
    fun deviceSummary(): String = buildString {
        append(Build.MANUFACTURER.trim().takeIf { it.isNotEmpty() } ?: "Unknown")
        append(' ')
        append(Build.MODEL.trim().takeIf { it.isNotEmpty() } ?: "device")
        append(", Android ").append(Build.VERSION.RELEASE)
        append(" (API ").append(Build.VERSION.SDK_INT).append(')')
        val abi = Build.SUPPORTED_ABIS?.firstOrNull()
        if (!abi.isNullOrBlank()) append(", ").append(abi)
    }

    fun processName(): String =
        runCatching { Application.getProcessName() }.getOrNull().orEmpty().ifBlank { "unknown" }
}
