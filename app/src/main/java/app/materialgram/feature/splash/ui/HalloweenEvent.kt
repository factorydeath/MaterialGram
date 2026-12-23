package app.materialgram.feature.splash.ui

import androidx.core.content.edit

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

/**
 * Хэллоуинский ивент: идёт с 1 октября до 23:59:59 31 октября 2026.
 * Оформление под ивенты можно выключить в настройках (по умолчанию включено);
 * тогда [isActive] всегда false и приложение выглядит как обычный MaterialGram.
 */
object HalloweenEvent {
    val Start: LocalDateTime = LocalDateTime.of(2026, 10, 1, 0, 0, 0)
    val End: LocalDateTime = LocalDateTime.of(2026, 10, 31, 23, 59, 59)

    private const val Prefs = "materialgram_promo"
    private const val KeyEnabled = "events_enabled"
    private const val KeyParticles = "particles_enabled"

    /** Состояние Compose: при переключении всё оформление обновляется сразу. */
    var themingEnabled by mutableStateOf(true)
        private set

    /** Отдельное выключение падающих частиц («снега» / тыкв) в шапке и на фонах. */
    var particlesEnabled by mutableStateOf(true)
        private set

    /** Вызывается один раз при старте приложения. */
    fun init(context: Context) {
        val sp = context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
        themingEnabled = sp.getBoolean(KeyEnabled, true)
        particlesEnabled = sp.getBoolean(KeyParticles, true)
    }

    fun setThemingEnabled(context: Context, enabled: Boolean) {
        themingEnabled = enabled
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .edit { putBoolean(KeyEnabled, enabled) }
    }

    fun setParticlesEnabled(context: Context, enabled: Boolean) {
        particlesEnabled = enabled
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            .edit { putBoolean(KeyParticles, enabled) }
    }

    /** Идёт ли ивент по датам (без учёта настройки). */
    fun isInPeriod(now: LocalDateTime = LocalDateTime.now()): Boolean =
        !now.isBefore(Start) && !now.isAfter(End)

    /** Нужно ли сейчас рисовать ивентовое оформление: ивент идёт и оно не выключено в настройках. */
    fun isActive(now: LocalDateTime = LocalDateTime.now()): Boolean =
        themingEnabled && isInPeriod(now)

    /** Нужно ли рисовать падающий снег/частицы в шапке и на заставках. */
    fun shouldDrawParticles(now: LocalDateTime = LocalDateTime.now()): Boolean =
        particlesEnabled && isActive(now)
}
