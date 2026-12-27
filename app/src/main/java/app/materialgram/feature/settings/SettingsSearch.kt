@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.materialgram.feature.settings

import app.materialgram.core.i18n.Localization
import app.materialgram.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.icon.PremiumStarIcon
import app.materialgram.core.ui.icon.StarsCoinIcon
import app.materialgram.core.ui.icon.TelegramPlaneIcon
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow

private class SearchEntry(
    val title: String,
    val subtitle: String?,
    val icon: ImageVector,
    val page: SettingsPage,
    /** Дополнительные слова для поиска (через пробел). */
    val keywords: String = "",
)

/** Все страницы настроек, по которым ищет кнопка поиска, когда открыта вкладка «Настройки». */
private val searchEntries = listOf(
    SearchEntry("Внешний вид и чаты", "Тема, панели, чаты, обои, баннер и значок, папки", Icons.Filled.Tune, SettingsPage.Appearance,
        "внешний вид шрифт шрифты жирность курсив навбар заголовки тема цвет акцент размытие блюр плотность панели стекло плашки иконка значок лаунчер неон классическая голубая зелёная чаты размер текста анимации пузыри обои баннер профиля значок бейдж бейджик метка хеллоуин тыква поиск сверху папки"),
    SearchEntry("Настройки клиента", "Призрак, шпион, фильтры и др.", Icons.Filled.VisibilityOff, SettingsPage.Extras,
        "режим призрака шпион удалённые сообщения архив клиент фильтры"),
    SearchEntry(SettingsPage.Ghost.title, null, Icons.Filled.VisibilityOff, SettingsPage.Ghost, "призрак скрытность"),
    SearchEntry(SettingsPage.Spy.title, null, Icons.Filled.VisibilityOff, SettingsPage.Spy, "шпион архив удалённые"),
    SearchEntry(SettingsPage.HiddenChats.title, null, Icons.Filled.VisibilityOff, SettingsPage.HiddenChats, "скрытые чаты спрятать секретные код пароль"),
    SearchEntry(SettingsPage.MessageNotes.title, null, Icons.Filled.VisibilityOff, SettingsPage.MessageNotes, "заметки закладки сообщения пометки"),
    SearchEntry(SettingsPage.AutoReply.title, null, Icons.Filled.VisibilityOff, SettingsPage.AutoReply, "автоответчик автоответ ответ отсутствую"),
    SearchEntry(SettingsPage.MessageFilters.title, null, Icons.Filled.VisibilityOff, SettingsPage.MessageFilters, "фильтр сообщений"),
    SearchEntry(SettingsPage.SharedFilters.title, null, Icons.Filled.VisibilityOff, SettingsPage.SharedFilters, "фильтр общие"),
    SearchEntry(SettingsPage.ShadowBan.title, null, Icons.Filled.VisibilityOff, SettingsPage.ShadowBan, "бан теневой"),
    SearchEntry(SettingsPage.Bypass.title, "Встроенный прокси для Telegram", Icons.Filled.Shield, SettingsPage.Bypass,
        "обход блокировок прокси впн vpn тг ws proxy cloudflare заблокирован не работает телеграм"),
    SearchEntry("Плагины", "Оформление, безопасность и т.д.", Icons.Filled.Extension, SettingsPage.Plugins, "плагин модуль расширение ygplugin"),
    SearchEntry(SettingsPage.PluginManager.title, "Установленные нативные плагины", Icons.Filled.Extension, SettingsPage.PluginManager, "менеджер плагинов .so c++"),
    SearchEntry("Музыка", "Треки, плейлисты и плеер", Icons.Filled.MusicNote, SettingsPage.Music, "музыка аудио плеер треки плейлист"),
    SearchEntry("ИИ-ассистент", "Помощь по настройкам и приложению", Icons.Filled.AutoAwesome, SettingsPage.Assistant, "ии ассистент нейросеть ai помощник"),
    SearchEntry(SettingsPage.Stickers.title, "Наборы стикеров и быстрая реакция", Icons.Filled.EmojiEmotions, SettingsPage.Stickers, "стикеры быстрая реакция"),
    SearchEntry("Энергосбережение", "Экономия заряда", Icons.Filled.BatterySaver, SettingsPage.PowerSaving, "батарея заряд"),
    SearchEntry("Аккаунт", "Номер телефона, имя пользователя", Icons.Filled.Person, SettingsPage.Account, "телефон имя username профиль аватар"),
    SearchEntry("Безопасность", "Пин-код, отпечаток, кто видит ваши данные", Icons.Filled.Lock, SettingsPage.Privacy, "приватность видимость номер пароль пин код биометрия отпечаток двухфакторная безопасность конфиденциальность"),
    SearchEntry(SettingsPage.Blocked.title, null, Icons.Filled.Block, SettingsPage.Blocked, "заблокированные блок"),
    SearchEntry(SettingsPage.Passkeys.title, null, Icons.Filled.Key, SettingsPage.Passkeys, "passkey пароль биометрия вход отпечаток"),
    SearchEntry(SettingsPage.Websites.title, null, Icons.Filled.Language, SettingsPage.Websites, "сайты вход авторизация"),
    SearchEntry("Устройства", "Активные сеансы", Icons.Filled.Laptop, SettingsPage.Devices, "сеансы сессии"),
    SearchEntry(SettingsPage.CreateHub.title, "Группа, канал, аккаунт", Icons.Filled.Add, SettingsPage.CreateHub, "создать добавить аккаунт группа канал"),
    SearchEntry(SettingsPage.SystemHub.title, "Данные и память, язык, энергосбережение", Icons.Filled.Settings, SettingsPage.SystemHub, "система данные язык энергосбережение"),
    SearchEntry("Создать группу", "Новая группа с участниками", Icons.Filled.Group, SettingsPage.CreateGroup, "создать группа чат участники новая"),
    SearchEntry("Создать канал", "Публичный или приватный", Icons.Filled.Campaign, SettingsPage.CreateChannel, "создать канал новый паблик подписчики"),
    SearchEntry("Архивы", "Архивные чаты", Icons.Filled.Archive, SettingsPage.Archive, "архив архивные чаты"),
    SearchEntry("Уведомления", "Звуки, сигналы, бейджи", Icons.Filled.Notifications, SettingsPage.Notifications, "звук сигнал бейдж вибрация"),
    SearchEntry(SettingsPage.NotificationExceptions.title, "Чаты со своими настройками уведомлений", Icons.Filled.NotificationsOff, SettingsPage.NotificationExceptions, "исключения уведомления"),
    SearchEntry("Данные и память", "Кэш, автозагрузка медиа", Icons.Filled.PieChart, SettingsPage.DataStorage, "кэш память автозагрузка медиа трафик"),
    SearchEntry(SettingsPage.NetworkUsage.title, "Статистика трафика", Icons.Filled.PieChart, SettingsPage.NetworkUsage, "трафик сеть байты"),
    SearchEntry("Язык", null, Icons.Filled.Language, SettingsPage.Language, "язык локализация"),
    SearchEntry(SettingsPage.Premium.title, null, PremiumStarIcon, SettingsPage.Premium, "премиум premium"),
    SearchEntry(SettingsPage.Stars.title, null, StarsCoinIcon, SettingsPage.Stars, "звёзды stars"),
    SearchEntry(SettingsPage.Business.title, null, Icons.Filled.Storefront, SettingsPage.Business, "бизнес"),
    SearchEntry("Telegram", "Premium, Звёзды, Бизнес, подарки, помощь", TelegramPlaneIcon, SettingsPage.TelegramHub, "помощь поддержка подарок"),
    SearchEntry("О приложении", "Версия, баннер, информация", Icons.Filled.Info, SettingsPage.About, "версия обновление update ота github"),
)

/** Результаты поиска по настройкам: показываются поверх вкладки, пока в панели введён запрос. */
@Composable
fun SettingsSearchResults(
    query: String,
    contentPadding: PaddingValues,
    onOpen: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = query.trim().lowercase()
    val lang = Localization.current
    val found = remember(q, lang) {
        searchEntries.filter {
            it.title.lowercase().contains(q) || tr(it.title).lowercase().contains(q) ||
                    it.subtitle?.lowercase()?.contains(q) == true ||
                    it.subtitle?.let { s -> tr(s).lowercase().contains(q) } == true ||
                    it.keywords.contains(q) || tr(it.keywords).lowercase().contains(q)
        }
    }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 12.dp),
    ) {
        if (found.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 48.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Text("Ничего не найдено", style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
                Text(
                    "Попробуйте другое слово, например «тема», «размытие» или «пин-код»",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            SectionLabel(tr("Найдено: {0}", found.size))
            SettingGroup {
                found.forEach { e ->
                    item { SettingRow(e.title, subtitle = e.subtitle, icon = e.icon, onClick = { onOpen(e.page) }) }
                }
            }
        }
    }
}