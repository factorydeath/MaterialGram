package app.materialgram.feature.auth.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.core.content.edit

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.materialgram.core.i18n.Text
import app.materialgram.feature.auth.data.PhoneAuthSettingsFactory

/**
 * Порт начала `LoginActivity.PhoneView.onNextPressed`: перед отправкой номера один раз объясняем, зачем нужны
 * разрешения на звонки, и запрашиваем их. Что бы пользователь ни ответил, вход продолжается ([onReady]):
 * без разрешений просто не будет доступна доставка кода звонком, остаются Telegram и SMS.
 *
 * Использование: `val gate = rememberCallPermissionGate(onReady = viewModel::submitPhone)`,
 * поле номера отправляет через `gate.request(phone)`, а где-нибудь в дереве вызывается `gate.Dialog()`.
 */
@Stable
class CallPermissionGate internal constructor(
    private val context: Context,
    /** Состояние хранится снаружи в rememberSaveable и переживает пересоздание Activity. */
    private val pending: () -> String?,
    private val setPending: (String?) -> Unit,
    private val explaining: () -> Boolean,
    private val setExplaining: (Boolean) -> Unit,
    private val onReady: (String) -> Unit,
) {
    internal var launcher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>? = null

    fun request(phone: String) {
        val missing = PhoneAuthSettingsFactory.missingPermissions(context)
        if (missing.isEmpty()) {
            onReady(phone)
            return
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val firstTime = prefs.getBoolean(KEY_FIRST_LOGIN, true)
        val activity = context.findActivity()
        val shouldExplain = activity != null && missing.any { activity.shouldShowRequestPermissionRationale(it) }
        if (firstTime || shouldExplain) {
            prefs.edit { putBoolean(KEY_FIRST_LOGIN, false) }
            setPending(phone)
            setExplaining(true)
        } else {
            launch(phone, missing)
        }
    }

    private fun launch(phone: String, permissions: List<String>) {
        val l = launcher
        if (l == null || permissions.isEmpty()) {
            setPending(null)
            setExplaining(false)
            onReady(phone)
            return
        }
        setPending(phone)
        setExplaining(false)
        try {
            l.launch(permissions.toTypedArray())
        } catch (e: Exception) {
            setPending(null)
            onReady(phone)
        }
    }

    internal fun onResult() {
        val phone = pending() ?: return
        setPending(null)
        setExplaining(false)
        onReady(phone)
    }

    @Composable
    fun Dialog() {
        if (!explaining()) return
        val phone = pending() ?: return
        // Как в оригинале: закрытие диалога любым способом ведёт к системному запросу разрешений.
        val proceed = {
            launch(phone, PhoneAuthSettingsFactory.missingPermissions(context))
        }
        AppDialog(
            onDismissRequest = proceed,
            title = { Text("Код подтверждения") },
            text = {
                Text(
                    "Telegram может отправить код пропущенным звонком. Для этого разрешите MaterialGram доступ к состоянию " +
                        "телефона. Если откажетесь — код придёт в приложение Telegram или SMS.",
                )
            },
            confirmButton = { DialogActionButton(text = "Далее", onClick = proceed) },
        )
    }

    private companion object {
        const val PREFS = "materialgram_auth_ui"
        const val KEY_FIRST_LOGIN = "firstlogin"
    }
}

@Composable
fun rememberCallPermissionGate(onReady: (String) -> Unit): CallPermissionGate {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onReady)
    var pendingPhone by rememberSaveable { mutableStateOf<String?>(null) }
    var explaining by rememberSaveable { mutableStateOf(false) }
    val gate = remember(context) {
        CallPermissionGate(
            context = context,
            pending = { pendingPhone },
            setPending = { pendingPhone = it },
            explaining = { explaining },
            setExplaining = { explaining = it },
            onReady = { phone -> latest(phone) },
        )
    }
    gate.launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { gate.onResult() }
    return gate
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
