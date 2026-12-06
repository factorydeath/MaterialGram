package app.materialgram.feature.settings

import app.materialgram.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.di.AppContainer
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.rememberBackdropState
import app.materialgram.core.ui.shape.LocalShapeBag
import app.materialgram.core.ui.shape.ShapeBag
import app.materialgram.feature.settings.about.UpdateGlassBar
import app.materialgram.feature.settings.player.MusicPlayerHost
import app.materialgram.feature.settings.player.MusicPlayerSheetState
import app.materialgram.feature.settings.player.rememberMusicMiniInset
import app.materialgram.feature.main.ui.BottomBarHeight
import app.materialgram.feature.main.ui.BottomBarMargin
import app.materialgram.feature.main.ui.PluginsGlassBar
import app.materialgram.feature.settings.extras.PluginStoreTopBar

/**
 * Страница настроек в правой панели планшета: заголовок со стрелкой «назад» (если есть куда вернуться)
 * и само содержимое. Колонка по центру не шире 640dp, чтобы настройки не растягивались на всю панель.
 */
@Composable
fun SettingsDetailPane(
    page: SettingsPage,
    canGoBack: Boolean,
    container: AppContainer,
    onBack: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    val backdrop = rememberBackdropState()
    val glass by container.settings.glass.collectAsState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isAssistant = page == SettingsPage.Assistant
    val isPluginStore = page == SettingsPage.Plugins || page == SettingsPage.PluginsNew
    val isPluginBar = isPluginStore || page == SettingsPage.PluginManager
    val isUpdate = page == SettingsPage.Update
    val showMiniPlayer = !isAssistant
    val musicMiniInset = rememberMusicMiniInset(showMiniPlayer)
    val musicPlayer = rememberSaveable(saver = MusicPlayerSheetState.Saver) { MusicPlayerSheetState() }
    androidx.compose.runtime.LaunchedEffect(page) {
        if (page != SettingsPage.Music) app.materialgram.feature.settings.player.MusicUi.reset()
    }

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            if (isAssistant) {
                app.materialgram.feature.assistant.ui.AssistantTopBar(
                    assistant = container.assistant,
                    backdrop = backdrop,
                    glass = glass,
                    topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    onBack = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(app.materialgram.core.ui.glass.TopBarShape)
                        .background(app.materialgram.core.ui.glass.barTint()),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (canGoBack) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                            }
                        } else {
                            Box(Modifier.padding(start = 12.dp))
                        }
                        Text(
                            page.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (page == SettingsPage.Plugins) {
                            IconButton(onClick = { onNavigate(SettingsPage.PluginManager) }) {
                                Icon(Icons.Filled.Extension, contentDescription = tr("Менеджер плагинов"))
                            }
                        }
                    }
                    if (isPluginStore) {
                        PluginStoreTopBar()
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().backdropSource(backdrop)) {
                val shapeBag = remember(page) { ShapeBag() }
                CompositionLocalProvider(LocalShapeBag provides shapeBag) {
                    val bottomExtra = when {
                        isUpdate -> 128.dp
                        isPluginBar -> BottomBarHeight + 24.dp
                        page == SettingsPage.Music -> 16.dp
                        else -> 8.dp
                    }
                    SettingsPageContent(
                        page = page,
                        container = container,
                        contentPadding = PaddingValues(bottom = navBottom + bottomExtra + musicMiniInset),
                        onNavigate = onNavigate,
                        onOpenChat = onOpenChat,
                    )
                }
            }
        }
        MusicPlayerHost(
            state = musicPlayer,
            sectionVisible = showMiniPlayer,
            backdrop = backdrop,
            glass = glass,
            bottomOffset = navBottom,
            modifier = Modifier.align(Alignment.BottomCenter),
            collapsedMaxWidth = 640.dp,
            horizontalMargin = 0.dp,
            bottomBarReserve = when {
                isUpdate -> 124.dp
                isPluginBar -> BottomBarHeight + BottomBarMargin
                else -> 0.dp
            },
        )
        if (isPluginBar) {
            PluginsGlassBar(
                selected = page,
                onSelect = onNavigate,
                backdrop = backdrop,
                glass = glass,
                bottomInset = navBottom,
                progress = { 1f },
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp),
            )
        }
        if (isUpdate) {
            UpdateGlassBar(
                updater = container.updater,
                backdrop = backdrop,
                glass = glass,
                bottomInset = navBottom,
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp),
            )
        }
    }
}