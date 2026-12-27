package app.materialgram.feature.settings.about

import app.materialgram.core.ui.component.DialogActionButton
import androidx.core.content.edit


import app.materialgram.core.i18n.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.materialgram.BuildConfig
import app.materialgram.R
import app.materialgram.core.logging.AppLog
import app.materialgram.core.logging.LogExporter
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.feature.account.data.AccountManager
import app.materialgram.feature.settings.SettingsPage
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.settings.extras.PrimeEasterEgg
import app.materialgram.ota.AppUpdater
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.OptionValueString
import kotlinx.coroutines.launch

private const val SOURCE_URL = "https://github.com/factorydeath/MaterialGram"
private const val CHANNEL_URL = "https://t.me/materialgramclient"
private const val FORK_CHAT_URL = "https://t.me/materialgramfork"
private const val DISCORD_URL = "https://discord.gg/xzd2mpJWU"
private const val TIKTOK_URL = "https://www.tiktok.com/@julfiy0"

private data class Credit(
    val name: String,
    val role: String,
    val url: String,
    /** Локальная аватарка; null — рисуется иконка человека. */
    val avatar: Int? = null,
)

private val credits = listOf(
    Credit(
        name = "factorydeath",
        role = "Разработчик MaterialGram",
        url = "https://github.com/factorydeath",
        avatar = R.drawable.ava_factorydeath,
    ),
    Credit("julfy", "Разработка", "tg://user?id=5558165896"),
)

private enum class DebugConfirm { ExportLogs, ResetSettings, ClearDatabase }

/** Настройки, которые стирает «Сбросить настройки». Личные данные и аккаунты сюда не входят. */
private val RESET_PREFS = listOf(
    "materialgram_settings",
    "materialgram_themes",
    "materialgram_wallpaper",
    "materialgram_wallpaper_sync",
    "materialgram_chat_plates",
    "materialgram_plates",
    "materialgram_promo",
    "materialgram_misc",
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    updater: AppUpdater,
    client: TdlClient,
    accounts: AccountManager,
    onNavigate: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var showDebug by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<DebugConfirm?>(null) }
    val openDebug = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showDebug = true
    }
    val update by updater.state.collectAsState()
    LaunchedEffect(Unit) { updater.check() }
    val tdlibVersion by produceState("…", client) {
        value = runCatching {
            (client.getOption(name = "version").getOrThrow() as? OptionValueString)?.value
        }.getOrNull() ?: "—"
    }
    val openUrl = LocalOpenLink.current

    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0L) }
    var showPrime by remember { mutableStateOf(false) }

    SettingsPageColumn(contentPadding) {
        // Баннер (долгое нажатие — отладка)
        MaterialGramAboutBanner(Modifier.combinedClickable(onClick = {}, onLongClick = openDebug))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = {}, onLongClick = openDebug)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "MaterialGram",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr("MaterialGram v{0} · на базе TDLib {1}", BuildConfig.VERSION_NAME, tdlibVersion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Современный и быстрый клиент Telegram для Android",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.outline,
            )
        }

        SectionLabel("Информация")
        SettingGroup {
            item {
                SettingRow(
                    title = "Версия MaterialGram",
                    subtitle = "Текущий релиз",
                    value = BuildConfig.VERSION_NAME,
                    icon = Icons.Filled.Info,
                )
            }
            item {
                val isRelease = BuildConfig.RELEASE_TYPE == "release"
                SettingRow(
                    title = "Тип релиза",
                    subtitle = if (isRelease) tr("Стабильная сборка") else tr("Тестовая сборка, возможны ошибки"),
                    value = if (isRelease) tr("Релиз") else tr("Бета"),
                    icon = Icons.Filled.Info,
                )
            }
            item {
                SettingRow(
                    title = "Версия API",
                    subtitle = "Telegram API (TDLib)",
                    value = tdlibVersion,
                    icon = Icons.Filled.Info,
                )
            }
            item {
                SettingRow(
                    title = "Сборка",
                    subtitle = tr("Код версии: {0}", BuildConfig.VERSION_CODE),
                    value = "v${BuildConfig.VERSION_NAME}",
                    icon = Icons.Filled.Build,
                    onClick = {
                        val now = SystemClock.uptimeMillis()
                        // Серия тапов обрывается, если пауза больше 1.5 секунд.
                        taps = if (now - lastTap > 1500) 1 else taps + 1
                        lastTap = now
                        if (taps >= 5) {
                            taps = 0
                            showPrime = true
                        }
                    },
                )
            }
        }

        SectionLabel("Ссылки")
        SettingGroup {
            item {
                SettingRow(
                    title = "Вопросы о Telegram",
                    icon = Icons.Filled.QuestionMark,
                    onClick = { openUrl("https://telegram.org/faq") },
                )
            }
            item {
                SettingRow(
                    title = "Политика конфиденциальности",
                    icon = Icons.Filled.VerifiedUser,
                    onClick = { openUrl("https://telegram.org/privacy") },
                )
            }
        }

        SectionLabel("Проект")
        SettingGroup {
            item {
                SettingRow(
                    title = "Исходный код",
                    subtitle = "Открытый код на GitHub",
                    icon = Icons.Filled.Code,
                    onClick = { openUrl(SOURCE_URL) },
                )
            }
            item {
                SettingRow(
                    title = "Официальный канал",
                    subtitle = "Новости, опросы и релизы",
                    icon = Icons.Filled.Campaign,
                    onClick = { openUrl(CHANNEL_URL) },
                )
            }
            item {
                SettingRow(
                    title = "Чат разработчика форка",
                    subtitle = "Поддержка, вопросы и обсуждение MaterialGram",
                    icon = Icons.Filled.Forum,
                    onClick = { openUrl(FORK_CHAT_URL) },
                )
            }
            item {
                SettingRow(
                    title = "Discord",
                    subtitle = "Сообщество и поддержка",
                    icon = Icons.Filled.Forum,
                    onClick = { openUrl(DISCORD_URL) },
                )
            }
            item {
                SettingRow(
                    title = "TikTok",
                    subtitle = "Видео и новости проекта",
                    icon = Icons.Filled.MusicNote,
                    onClick = { openUrl(TIKTOK_URL) },
                )
            }
        }

        SectionLabel("Разработчики и благодарности")
        SettingGroup {
            credits.forEach { c ->
                item {
                    SettingRow(
                        title = c.name,
                        subtitle = c.role,
                        icon = if (c.avatar == null) Icons.Filled.Person else null,
                        iconImage = c.avatar?.let { ImageBitmap.imageResource(it) },
                        onClick = { openUrl(c.url) },
                    )
                }
            }
            item {
                SettingRow(
                    title = "TDLib",
                    subtitle = "Telegram Database Library",
                    icon = Icons.Filled.Favorite,
                    onClick = { openUrl("https://core.telegram.org/tdlib") },
                )
            }
        }

    }

    if (showPrime) PrimeEasterEgg(onDismiss = { showPrime = false })

    if (showDebug) {
        ModalBottomSheet(onDismissRequest = { showDebug = false }) {
            Column(Modifier.padding(bottom = 24.dp)) {
                Text(
                    "Отладка",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                SettingRow(
                    title = "Экспорт логов",
                    subtitle = "Отправить разработчику при сбоях",
                    icon = Icons.Filled.Share,
                    onClick = { showDebug = false; confirm = DebugConfirm.ExportLogs },
                )
                SettingRow(
                    title = "Перезапустить приложение",
                    icon = Icons.Filled.RestartAlt,
                    onClick = { showDebug = false; accounts.restartApp() },
                )
                SettingRow(
                    title = "Сбросить настройки",
                    subtitle = "Тема, плашки, уведомления и т.д.",
                    icon = Icons.Filled.SettingsBackupRestore,
                    onClick = { showDebug = false; confirm = DebugConfirm.ResetSettings },
                )
                SettingRow(
                    title = "Очистить внутреннюю базу данных",
                    subtitle = "Удалит кэш TDLib активного аккаунта",
                    icon = Icons.Filled.DeleteForever,
                    onClick = { showDebug = false; confirm = DebugConfirm.ClearDatabase },
                )
            }
        }
    }

    confirm?.let { action ->
        val (title, text) = when (action) {
            DebugConfirm.ExportLogs ->
                "Экспортировать логи?" to
                    "Будут собраны подробные фоновые логи всех разделов, отчёты о падениях (включая ANR " +
                    "и нативные сбои), текущий logcat, сведения об устройстве и версиях. В файл всё равно " +
                    "могут попасть имена чатов и тексты сообщений — проверьте его перед отправкой. " +
                    "Номера, e-mail, длинные hex-значения и строки с токенами/паролями маскируются автоматически."
            DebugConfirm.ResetSettings ->
                "Сбросить настройки?" to
                    "Сбросятся тема, оформление, плашки, уведомления, прокси и другие настройки интерфейса. " +
                    "Аккаунты, блокировка, скрытые чаты и черновики останутся. Приложение перезапустится."
            DebugConfirm.ClearDatabase ->
                "Очистить базу данных?" to "Локальная база и файлы активного аккаунта будут удалены, потребуется войти заново. Приложение перезапустится."
        }
        AppDialog(
            onDismissRequest = { confirm = null },
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = {
                DialogActionButton(text = "Подтвердить", onClick = {
                    confirm = null
                    when (action) {
                        DebugConfirm.ExportLogs -> scope.launch {
                            AppLog.i("About", "manual diagnostics export requested")
                            val uri = LogExporter.export(context, tdlibVersion)
                            if (uri == null) {
                                Toast.makeText(context, tr("Не удалось собрать логи"), Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching { context.startActivity(LogExporter.chooser(context, uri)) }
                                    .onFailure {
                                        AppLog.w("About", "cannot open share sheet", it)
                                        Toast.makeText(context, tr("Не удалось открыть меню «Поделиться»"), Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }
                        DebugConfirm.ResetSettings -> {
                            // Настройки интерфейса/поведения. Аккаунты, ключи входа, блокировка,
                            // скрытые чаты и черновики — это данные, их сброс не должен происходить молча.
                            RESET_PREFS.forEach { name ->
                                context.getSharedPreferences(name, Context.MODE_PRIVATE).edit(commit = true) { clear() }
                            }
                            accounts.restartApp()
                        }
                        DebugConfirm.ClearDatabase -> {
                            // Удаляем только после остановки TDLib и на IO-потоке (см. AccountManager):
                            // рекурсивное удаление живой базы на главном потоке даёт ANR и гонку с TDLib.
                            accounts.wipeActiveAccountDataAndReload()
                        }
                    }
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirm = null }, primary = false) },
        )
    }
}
