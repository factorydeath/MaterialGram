package app.materialgram.feature.splash.ui

import androidx.core.content.edit

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

/** Вид падающих частиц в верхней панели и на фонах. */
enum class ParticleStyle { HALLOWEEN, SNOW }

/**
 * Праздничное оформление и падающие частицы.
 * Хэллоуинское оформление идёт с 1 октября до 23:59:59 31 октября 2026 и выключается
 * в настройках; вне этого периода вместо тыкв рисуется снег. Падающие частицы
 * включаются отдельным переключателем и не зависят от хэллоуинского оформления.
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

    /** Идёт ли хэллоуинский период по датам (без учёта настройки). */
    fun isInPeriod(now: LocalDateTime = LocalDateTime.now()): Boolean =
        !now.isBefore(Start) && !now.isAfter(End)

    /** Нужно ли сейчас рисовать хэллоуинское оформление: период идёт и оно не выключено. */
    fun isActive(now: LocalDateTime = LocalDateTime.now()): Boolean =
        themingEnabled && isInPeriod(now)

    /** Какие частицы рисовать: в хэллоуинский период — тыквы, в остальное время — снег. */
    fun particleStyle(now: LocalDateTime = LocalDateTime.now()): ParticleStyle =
        if (isInPeriod(now)) ParticleStyle.HALLOWEEN else ParticleStyle.SNOW

    /** Нужно ли рисовать падающий снег/частицы в шапке и на заставках. */
    fun shouldDrawParticles(now: LocalDateTime = LocalDateTime.now()): Boolean =
        particlesEnabled
}
