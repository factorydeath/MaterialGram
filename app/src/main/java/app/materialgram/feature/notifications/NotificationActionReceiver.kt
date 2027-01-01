package app.materialgram.feature.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import app.materialgram.MaterialGramApp
import app.materialgram.core.logging.AppLog
import kotlinx.coroutines.CancellationException

/** Действия из уведомления: «Ответить», «Прочитано» и смахивание. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        AppLog.section("NotificationAction", "received action=$action")
        try {
            val center = (context.applicationContext as MaterialGramApp).container.notificationCenter
            if (!center.accepts(intent)) return
            val chatId = intent.getLongExtra(NotificationCenter.EXTRA_CHAT_ID, 0L)
            val groupId = intent.getIntExtra(NotificationCenter.EXTRA_GROUP_ID, 0)
            val messageId = intent.getLongExtra(NotificationCenter.EXTRA_MESSAGE_ID, 0L)
            val maxId = intent.getIntExtra(NotificationCenter.EXTRA_MAX_NOTIFICATION, 0)
            val text = RemoteInput.getResultsFromIntent(intent)
                ?.getCharSequence(NotificationCenter.KEY_REPLY)?.toString().orEmpty()
            val pending = goAsync()
            val job = center.launch {
                if (!center.accepts(intent)) return@launch
                try {
                    when (action) {
                        NotificationCenter.ACTION_REPLY -> center.reply(chatId, groupId, messageId, text)
                        NotificationCenter.ACTION_READ -> center.markRead(chatId, groupId, messageId)
                        NotificationCenter.ACTION_DISMISS -> center.dismissed(groupId, maxId)
                        else -> AppLog.w(TAG, "unknown notification action: $action")
                    }
                    AppLog.i(TAG, "action=$action handled")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    AppLog.e(TAG, "action=$action failed", e)
                }
            }
            // Если appScope уже отменён (перезагрузка контейнера), invokeOnCompletion сработает сразу,
            // гарантируя вызов pending.finish() даже если тело корутины не запустилось.
            job.invokeOnCompletion { pending.finish() }
        } catch (e: Throwable) {
            AppLog.e(TAG, "cannot handle notification action=$action", e)
        }
    }

    private companion object {
        const val TAG = "NotificationActionReceiver"
    }
}
