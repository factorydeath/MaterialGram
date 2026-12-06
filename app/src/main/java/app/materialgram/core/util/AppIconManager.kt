package app.materialgram.core.util

import android.content.Context

/** Иконка приложения. Единая, без расцветок и вариантов. */
enum class AppIcon(val title: String, val subtitle: String) {
    Classic("MaterialGram", "Единая иконка приложения"),
}

object AppIconManager {
    /** Единая иконка. */
    fun current(@Suppress("UNUSED_PARAMETER") context: Context): AppIcon = AppIcon.Classic

    /** Без вариантов — ничего не переключаем. */
    fun set(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") icon: AppIcon) = Unit
}
