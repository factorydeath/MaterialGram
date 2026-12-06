package app.materialgram.feature.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.ReportErrorEffect
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.materialgram.core.di.AppContainer
import app.materialgram.feature.settings.about.AboutScreen
import app.materialgram.feature.settings.about.UpdateScreen
import app.materialgram.feature.settings.extras.ExtrasScreen
import app.materialgram.feature.settings.extras.GhostModeScreen
import app.materialgram.feature.settings.extras.MessageFiltersScreen
import app.materialgram.feature.settings.extras.PluginsScreen
import app.materialgram.feature.settings.extras.PluginStoreScreen
import app.materialgram.feature.settings.extras.ShadowBanScreen
import app.materialgram.feature.settings.extras.SharedFiltersScreen
import app.materialgram.feature.settings.extras.SpyModeScreen
import app.materialgram.feature.settings.general.AccountScreen
import app.materialgram.feature.settings.general.ArchiveScreen
import app.materialgram.feature.settings.general.CreateChatScreen
import app.materialgram.feature.settings.general.BypassScreen
import app.materialgram.feature.settings.general.DataStorageScreen
import app.materialgram.feature.settings.general.LanguageScreen
import app.materialgram.feature.settings.general.NetworkUsageScreen
import app.materialgram.feature.settings.general.NotificationExceptionsScreen
import app.materialgram.feature.settings.general.NotificationsScreen
import app.materialgram.feature.settings.general.PowerSavingScreen
import app.materialgram.feature.settings.general.StickersScreen
import app.materialgram.feature.settings.hub.AppearanceChatsScreen
import app.materialgram.feature.settings.hub.CreateHubScreen
import app.materialgram.feature.settings.hub.SecurityPrivacyScreen
import app.materialgram.feature.settings.hub.SystemHubScreen
import app.materialgram.feature.settings.player.MusicScreen
import app.materialgram.feature.settings.privacy.BlockedScreen
import app.materialgram.feature.settings.privacy.PasskeysScreen
import app.materialgram.feature.settings.privacy.DevicesScreen
import app.materialgram.feature.settings.privacy.WebsitesScreen
import app.materialgram.feature.settings.telegram.BusinessScreen
import app.materialgram.feature.settings.telegram.GiftSheet
import app.materialgram.feature.settings.telegram.PremiumScreen
import app.materialgram.feature.settings.telegram.StarsScreen
import app.materialgram.feature.settings.telegram.TelegramHubScreen
import java.io.File

/** Выбирает, какой экран настроек показать для текущей страницы. */
@Composable
fun SettingsPageContent(
    page: SettingsPage,
    container: AppContainer,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    onOpenChat: (Long) -> Unit,
    onOpenProfile: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val details: SettingsDetailsViewModel = viewModel(
        factory = SettingsDetailsViewModel.factory(container.accountRepository, container.chatRepository),
    )
    val state by details.state.collectAsState()
    var showGift by remember { mutableStateOf(false) }
    LaunchedEffect(state.notice) {
        state.notice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            details.dismissNotice()
        }
    }
    ReportErrorEffect(
        error = state.error,
        onDismiss = details::dismissError,
        title = tr("Не удалось выполнить действие"),
    )

    when (page) {
        SettingsPage.Home -> SettingsHomeScreen(
            viewModel = viewModel<SettingsHomeViewModel>(factory = SettingsHomeViewModel.factory(container.chatRepository)),
            accountManager = container.accountManager,
            settings = container.settings,
            updater = container.updater,
            contentPadding = contentPadding,
            onNavigate = onNavigate,
            onOpenProfile = onOpenProfile,
        )
        SettingsPage.HomeLayoutEditor -> HomeLayoutEditorScreen(container.settings, contentPadding)
        SettingsPage.TelegramHub -> TelegramHubScreen(
            viewModel = viewModel<SettingsHomeViewModel>(factory = SettingsHomeViewModel.factory(container.chatRepository)),
            contentPadding = contentPadding,
            onNavigate = onNavigate,
            onOpenChat = onOpenChat,
            onGift = { showGift = true },
        )
        SettingsPage.Appearance -> AppearanceChatsScreen(container.settings, container.plates, details, contentPadding, onNavigate)
        SettingsPage.Music -> MusicScreen(container.chatRepository, contentPadding)
        SettingsPage.Account -> AccountScreen(details, container.accountManager, contentPadding, container.giftRepository)
        SettingsPage.Privacy -> SecurityPrivacyScreen(details, container.appLock, container.settings, contentPadding, onNavigate)
        SettingsPage.Blocked -> BlockedScreen(details, contentPadding)
        SettingsPage.Websites -> WebsitesScreen(details, contentPadding)
        SettingsPage.Passkeys -> PasskeysScreen(details, contentPadding)
        SettingsPage.Notifications -> NotificationsScreen(container.settings, container.telegram.client, contentPadding, onNavigate)
        SettingsPage.NotificationExceptions -> NotificationExceptionsScreen(container.chatRepository, container.telegram.client, contentPadding, onOpenChat)
        SettingsPage.DataStorage -> DataStorageScreen(
            details,
            container.settings,
            container.telegram.proxyError,
            container.telegram::clearProxyError,
            contentPadding,
        )
        SettingsPage.Stickers -> StickersScreen(container.telegram.client, contentPadding)
        SettingsPage.NetworkUsage -> NetworkUsageScreen(container.telegram.client, contentPadding)
        SettingsPage.Plugins -> PluginStoreScreen(container.plugins, contentPadding)
        SettingsPage.PluginsNew -> PluginStoreScreen(container.plugins, contentPadding, newOnly = true)
        SettingsPage.PluginManager -> PluginsScreen(container.plugins, contentPadding)
        SettingsPage.Archive -> ArchiveScreen(container.chatRepository, contentPadding, onOpenChat)
        SettingsPage.Devices -> DevicesScreen(details, contentPadding)
        SettingsPage.PowerSaving -> PowerSavingScreen(container.settings, contentPadding)
        SettingsPage.CreateGroup, SettingsPage.CreateChannel -> CreateChatScreen(
            channel = page == SettingsPage.CreateChannel,
            repository = container.chatRepository,
            contentPadding = contentPadding,
            onCreated = { id ->
                onNavigate(SettingsPage.Home)
                onOpenChat(id)
            },
        )
        SettingsPage.Language -> LanguageScreen(contentPadding)
        SettingsPage.About -> AboutScreen(contentPadding, container.updater, container.telegram.client, container.accountManager, onNavigate)
        SettingsPage.Update -> UpdateScreen(container.updater, container.telegram.client, contentPadding)
        SettingsPage.Assistant -> app.materialgram.feature.assistant.ui.AssistantScreen(container.assistant, container.settings, contentPadding, onNavigate, container.plugins)
        SettingsPage.Extras -> ExtrasScreen(container.settings, contentPadding, onNavigate)
        SettingsPage.Ghost -> GhostModeScreen(container.settings, contentPadding)
        SettingsPage.Spy -> SpyModeScreen(container.settings, container.spy, contentPadding)
        SettingsPage.HiddenChats -> app.materialgram.feature.settings.extras.HiddenChatsScreen(container.chatRepository, container.appLock, contentPadding, onOpenChat)
        SettingsPage.MessageNotes -> app.materialgram.feature.settings.extras.MessageNotesScreen(container.chatRepository, contentPadding, onOpenChat)
        SettingsPage.AutoReply -> app.materialgram.feature.settings.extras.AutoReplyScreen(contentPadding)
        SettingsPage.MessageFilters -> MessageFiltersScreen(container.settings, contentPadding, onNavigate)
        SettingsPage.SharedFilters -> SharedFiltersScreen(container.settings, contentPadding)
        SettingsPage.ShadowBan -> ShadowBanScreen(container.settings, contentPadding)
        SettingsPage.Premium -> {
            val real by produceState<Boolean?>(null) { value = container.chatRepository.isPremium() }
            val local by container.settings.localPremium.collectAsState()
            PremiumScreen(if (local) true else real, contentPadding)
        }
        SettingsPage.Stars -> StarsScreen(
            contentPadding = contentPadding,
            giftRepository = container.giftRepository,
            chatRepository = container.chatRepository,
            onGift = { showGift = true },
        )
        SettingsPage.Business -> BusinessScreen(contentPadding)
        SettingsPage.CreateHub -> CreateHubScreen(container.accountManager, contentPadding, onNavigate)
        SettingsPage.SystemHub -> SystemHubScreen(container.bypass, contentPadding, onNavigate)
        SettingsPage.Bypass -> BypassScreen(container.bypass, container.settings, contentPadding)
    }

    if (showGift) {
        GiftSheet(container.chatRepository, container.giftRepository, onOpenChat = onOpenChat, onDismiss = { showGift = false })
    }
}