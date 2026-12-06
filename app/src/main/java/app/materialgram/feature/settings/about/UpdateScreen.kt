package app.materialgram.feature.settings.about

import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SystemUpdate
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.LinearWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialgram.BuildConfig
import app.materialgram.core.settings.GlassSettings
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.ui.glass.BackdropState
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.format.MarkdownContent
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.splash.ui.HalloweenEvent
import app.materialgram.ota.AppUpdater
import app.materialgram.ota.UpdateChannel
import app.materialgram.ota.UpdateInfo
import app.materialgram.ota.UpdateState
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.OptionValueString

/** Баннер «О приложении»: используется и на экране «О приложении», и на экране обновления. */
@Composable
internal fun MaterialGramAboutBanner(modifier: Modifier = Modifier) {
    // Пока включено оформление под ивенты и ивент идёт — отдельный праздничный баннер.
    if (HalloweenEvent.isActive()) {
        HalloweenAboutBanner(modifier)
        return
    }
    // Баннер нарисован кодом: см. CodeBanners.kt (картинка about_banner больше не нужна).
    MaterialGramCodeBanner(modifier)
}

/**
 * Баннер обновления 1000×400 — картинка banner.png/jpg/webp, приложенная к релизу (приходит с сервера обновлений).
 * Пока грузится — заглушка того же размера; если баннера в релизе нет или он не загрузился — OTA-баннер, нарисованный кодом (см. [MaterialGramOtaBanner]).
 */
@Composable
private fun UpdateReleaseBanner(updater: AppUpdater, url: String?) {
    if (url == null) {
        MaterialGramOtaBanner()
        return
    }
    val loaded by produceState<Pair<Boolean, ImageBitmap?>>(false to null, url) {
        value = true to updater.loadBanner(url)?.asImageBitmap()
    }
    val (done, bitmap) = loaded
    if (done && bitmap == null) {
        MaterialGramOtaBanner()
        return
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1000f / 400f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = tr("Баннер обновления"),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/**
 * Страница «Обновление клиента" — обычная страница настроек с общими верхней и нижней панелями.
 * Сверху версия и список изменений (если есть обновление), ниже версия клиента, версия API и номер сборки.
 * Кнопка действия («Скачать» → прогресс → «Установить», а если обновления нет — «Проверить») закреплена
 * внизу на стеклянной панели — см. [UpdateGlassBar], её рисует MainScreen вместо нижней навигации.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(
    updater: AppUpdater,
    client: TdlClient,
    contentPadding: PaddingValues,
) {
    val state by updater.state.collectAsState()
    val tdlibVersion by produceState("…", client) {
        value = runCatching {
            (client.getOption(name = "version").getOrThrow() as? OptionValueString)?.value
        }.getOrNull() ?: "—"
    }

    // Информация о версии нужна и при ошибке скачивания — запоминаем последнюю.
    var lastInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    LaunchedEffect(state) {
        when (val s = state) {
            is UpdateState.Available -> lastInfo = s.info
            is UpdateState.Downloading -> lastInfo = s.info
            is UpdateState.Ready -> lastInfo = s.info
            is UpdateState.UpToDate -> lastInfo = null
            else -> Unit
        }
    }
    val hasUpdate = state is UpdateState.Available || state is UpdateState.Downloading ||
        state is UpdateState.Ready || state is UpdateState.Error
    val info = lastInfo.takeIf { hasUpdate }

    // Снизу страницу закрывает стеклянная панель с кнопкой: оставляем под неё место.
    val padding = PaddingValues(
        top = contentPadding.calculateTopPadding(),
        bottom = contentPadding.calculateBottomPadding() + UpdateBarExtraPadding,
    )
    SettingsPageColumn(padding) {
        if (info != null) UpdateReleaseBanner(updater, info.bannerUrl) else MaterialGramAboutBanner()

        if (info != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
                Text(
                    tr("Доступна версия {0}", info.versionName) + if (info.beta > 0) " (бета ${info.beta})" else "",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    tr("Сейчас установлена v{0}", BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (info.notes.isNotBlank()) {
                SectionLabel("Что нового")
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    MarkdownContent(
                        markdown = info.notes,
                        bodyStyle = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
            }
        } else {
            // Обновления нет (или ещё проверяем / ошибка).
            val (text, isError) = when (val s = state) {
                UpdateState.Idle, UpdateState.Checking -> "Проверка обновлений…" to false
                UpdateState.UpToDate -> "Установлена последняя версия" to false
                is UpdateState.Error -> s.message to true
                else -> "" to false
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        val channel by updater.channel.collectAsState()
        SectionLabel("Канал обновлений")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val channels = UpdateChannel.entries
            channels.forEachIndexed { i, c ->
                SegmentedButton(
                    selected = c == channel,
                    onClick = { updater.setChannel(c) },
                    shape = SegmentedButtonDefaults.itemShape(i, channels.size),
                    enabled = state !is UpdateState.Downloading,
                ) { Text(if (c == UpdateChannel.Release) "Релиз" else "Бета") }
            }
        }
        Text(
            if (channel == UpdateChannel.Beta) "Ранние сборки с новыми функциями, возможны ошибки"
            else "Только стабильные версии",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        SectionLabel("О клиенте")
        SettingGroup {
            item {
                SettingRow(
                    title = "Версия клиента",
                    icon = Icons.Filled.Info,
                    value = BuildConfig.VERSION_NAME,
                )
            }
            item {
                SettingRow(
                    title = "Версия API",
                    subtitle = "Telegram API (TDLib)",
                    icon = Icons.Filled.Info,
                    value = tdlibVersion,
                )
            }
            item {
                SettingRow(
                    title = "Номер сборки",
                    icon = Icons.Filled.Build,
                    value = BuildConfig.VERSION_CODE.toString(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Дополнительный нижний отступ страницы под панель с кнопкой (поверх отступа под обычную нижнюю панель). */
private val UpdateBarExtraPadding = 40.dp

/**
 * Нижняя панель страницы обновления: тот же «стеклянный» стиль с размытием, что у остальных панелей клиента.
 * В MainScreen показывается вместо нижней навигации, пока открыта страница «Обновление».
 */
@Composable
fun UpdateGlassBar(
    updater: AppUpdater,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    val state by updater.state.collectAsState()
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = bottomInset + 8.dp)
            .glass(backdrop, glass, RoundedCornerShape(32.dp))
            .padding(12.dp),
    ) {
        UpdateActions(updater, state)
    }
}

/** Прогресс загрузки (если качаем) и большая кнопка действия. */
@Composable
private fun UpdateActions(updater: AppUpdater, s: UpdateState) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (s is UpdateState.Downloading) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Загрузка…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(s.progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            LinearWavyProgressIndicator(
                progress = { s.progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val label = when (s) {
            is UpdateState.Available -> "Скачать"
            is UpdateState.Downloading -> "Загрузка…"
            is UpdateState.Ready -> "Установить"
            UpdateState.Checking, UpdateState.Idle -> "Проверка…"
            UpdateState.UpToDate, is UpdateState.Error -> "Проверить"
        }
        Button(
            onClick = {
                when (s) {
                    is UpdateState.Available -> updater.download()
                    is UpdateState.Ready -> if (!updater.install()) {
                        Toast.makeText(context, tr("Разрешите установку из этого приложения и нажмите снова"), Toast.LENGTH_LONG).show()
                    }
                    UpdateState.UpToDate, is UpdateState.Error -> updater.check()
                    else -> Unit
                }
            },
            enabled = s !is UpdateState.Downloading && s !is UpdateState.Checking && s !is UpdateState.Idle,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) { Text(label, style = MaterialTheme.typography.titleMedium) }
    }
}