package app.materialgram.feature.chatlist.data

import androidx.core.content.edit

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Одноразовая плашка «Возникли вопросы?» над списком чатов.
 *
 * Факт закрытия хранится в отдельном файле настроек, который не очищается кнопкой
 * «Сбросить настройки»: после нажатия на крестик плашка больше не появляется.
 */
class SupportBannerStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("materialgram_support_banner", Context.MODE_PRIVATE)

    private val _dismissed = MutableStateFlow(prefs.getBoolean(KEY_DISMISSED, false))
    val dismissed: StateFlow<Boolean> = _dismissed.asStateFlow()

    fun dismiss() {
        if (_dismissed.value) return
        prefs.edit { putBoolean(KEY_DISMISSED, true) }
        _dismissed.value = true
    }

    companion object {
        private const val KEY_DISMISSED = "support_banner_dismissed_v1"

        @Volatile private var instance: SupportBannerStore? = null

        fun get(context: Context): SupportBannerStore =
            instance ?: synchronized(this) {
                instance ?: SupportBannerStore(context.applicationContext).also { instance = it }
            }
    }
}
