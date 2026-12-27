package app.materialgram.feature.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.materialgram.MaterialGramApp
import app.materialgram.core.bypass.BypassService
import app.materialgram.core.logging.AppLog

/** После перезагрузки поднимает фоновое соединение, если оно включено в настройках. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        AppLog.section("BootReceiver", "boot completed")
        try {
            val container = (context.applicationContext as MaterialGramApp).container
            if (container.settings.notifications.value.backgroundConnection) {
                AppLog.i(TAG, "starting background connection after boot")
                ConnectionService.start(context)
            }
            if (container.settings.bypass.value.enabled) {
                AppLog.i(TAG, "starting bypass after boot")
                BypassService.start(context)
            }
        } catch (e: Throwable) {
            AppLog.e(TAG, "boot handling failed", e)
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
