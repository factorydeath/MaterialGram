package app.materialgram

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.core.content.IntentCompat
import app.materialgram.core.logging.AppLog

/**
 * Перезапуск приложения без вылета. Живёт в отдельном процессе ":restart", поэтому основной процесс
 * можно завершить сразу, а эта активность запускает MainActivity уже в новом процессе
 * (с TDLib-клиентом выбранного аккаунта).
 */
class RestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val next = IntentCompat.getParcelableExtra(intent, EXTRA_INTENT, Intent::class.java)
        AppLog.section("RestartActivity", "restart requested hasNext=${next != null}")
        if (next != null) {
            runCatching { startActivity(next) }
                .onFailure { AppLog.e("RestartActivity", "cannot launch restarted activity", it) }
        }
        finish()
        // Не завершаем процесс через Runtime.exit(): startActivity асинхронен для целевого процесса,
        // а этот процесс всё равно пуст (MaterialGramApp не поднимает TDLib в :restart).
    }

    companion object {
        const val EXTRA_INTENT = "app.materialgram.restart_intent"
    }
}