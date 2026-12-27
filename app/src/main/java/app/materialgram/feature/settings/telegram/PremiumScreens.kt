package app.materialgram.feature.settings.telegram

import androidx.core.net.toUri

import app.materialgram.core.i18n.tr
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LooksTwo
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.materialgram.core.ui.component.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import app.materialgram.core.i18n.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.component.TelegramStar
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.icon.PremiumStarIcon
import app.materialgram.core.ui.icon.StarsCoinIcon
import app.materialgram.core.ui.icon.isMultiColorIcon
import app.materialgram.core.ui.format.formatStars
import app.materialgram.feature.gift.data.GiftRepository
import app.materialgram.feature.gift.data.StarTransactionUi
import app.materialgram.feature.gift.ui.GiftMarketplaceSheet
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.ContactItem
import app.materialgram.feature.chat.data.ProfileItem
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import kotlinx.coroutines.launch
import app.materialgram.core.ui.animateItemSmooth
import app.materialgram.core.ui.error.UiErrorReporter

/** Официальный бот Telegram: оформление Premium и покупка звёзд проходят там, а не в приложении. */
private const val PREMIUM_BOT = "https://t.me/PremiumBot"
private const val STARS_DOCS = "https://core.telegram.org/bots/payments-stars"

internal fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, tr("Не удалось открыть ссылку"), Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun Hero(icon: ImageVector, title: String, subtitle: String, star: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val multiColor = icon.isMultiColorIcon()
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(
                if (multiColor) scheme.surfaceContainerHigh else scheme.primaryContainer,
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (star) {
                TelegramStar(Modifier.size(52.dp))
            } else {
                Icon(
                    icon,
                    null,
                    Modifier.size(if (multiColor) 64.dp else 52.dp),
                    tint = if (multiColor) Color.Unspecified else scheme.onPrimaryContainer,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle,
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Карточка баланса звёзд: золотой градиент, крупное число и мягкий блик. */
@Composable
private fun StarBalanceCard(balance: Long?, loading: Boolean) {
    val shape = RoundedCornerShape(26.dp)
    val ink = Color(0xFF3A2A00)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFFFFCE54), Color(0xFFFF9F1C))))
            .border(1.dp, Color.White.copy(alpha = 0.38f), shape),
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(70.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent))),
        )
        TelegramStar(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 2.dp)
                .size(108.dp)
                .alpha(0.18f),
        )
        Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text(
                tr("Баланс звёзд"),
                style = MaterialTheme.typography.labelLarge,
                color = ink.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TelegramStar(Modifier.size(26.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    balance?.let { formatStars(it) } ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                when {
                    balance != null -> tr("Для подарков, подписок и оплаты в ботах")
                    loading -> tr("Загрузка баланса…")
                    else -> tr("Баланс недоступен — проверьте соединение")
                },
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.68f),
            )
        }
    }
}

/** Строка истории звёзд: направление операции цветом и суммой, дата — вторичным текстом. */
@Composable
private fun StarTransactionRow(tx: StarTransactionUi, fmt: DateFormat) {
    val incoming = tx.stars >= 0L
    val accent = if (incoming) Color(0xFF2E9E5B) else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (incoming) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accent,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                TelegramStarText(
                    tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    fmt.format(Date(tx.date * 1000L)) + if (tx.isRefund) tr(" · возврат") else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (incoming) "+" else "") + formatStars(tx.stars),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Spacer(Modifier.width(2.dp))
                TelegramStar(Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun PremiumStatusCard(isPremium: Boolean?) {
    val scheme = MaterialTheme.colorScheme
    val active = isPremium == true
    val shape = RoundedCornerShape(28.dp)
    val ink = Color(0xFF3A2500)
    val background = if (active) {
        Brush.linearGradient(listOf(Color(0xFFFFE99A), Color(0xFFFFC33F), Color(0xFFFF981A)))
    } else {
        Brush.linearGradient(listOf(scheme.surfaceContainerHigh, scheme.surfaceContainer))
    }
    val contentColor = if (active) ink else scheme.onSurface
    val subtitle = when (isPremium) {
        true -> tr("У вас уже подключён Telegram Premium — спасибо за поддержку!")
        else -> tr("Выходите за лимиты и получайте эксклюзивные возможности с подпиской Telegram Premium.")
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(
                1.dp,
                if (active) Color.White.copy(alpha = 0.42f) else scheme.outlineVariant.copy(alpha = 0.55f),
                shape,
            ),
    ) {
        if (active) {
            Icon(
                PremiumStarIcon,
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 2.dp)
                    .size(122.dp)
                    .alpha(0.24f),
            )
        }
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) Color.White.copy(alpha = 0.38f) else scheme.surfaceContainerHighest,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        PremiumStarIcon,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = Color.Unspecified,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Telegram Premium",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (active) ink else scheme.surfaceContainerHighest,
                        contentColor = if (active) Color(0xFFFFE08A) else scheme.onSurfaceVariant,
                    ) {
                        Text(
                            when (isPremium) {
                                true -> tr("Подписка активна")
                                false -> tr("Подписка не активна")
                                null -> tr("Проверяем статус…")
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (active) ink.copy(alpha = 0.78f) else scheme.onSurfaceVariant,
            )
        }
    }
}

private data class PremiumFeature(val icon: ImageVector, val title: String)

private val premiumFeatures = listOf(
    PremiumFeature(Icons.Filled.AutoStories, "Истории"),
    PremiumFeature(Icons.Filled.Cloud, "Неограниченное облачное хранилище"),
    PremiumFeature(Icons.Filled.LooksTwo, "Удвоение лимитов"),
    PremiumFeature(Icons.Filled.Speed, "Скорость загрузки"),
    PremiumFeature(Icons.Filled.Mic, "Голос в текст"),
    PremiumFeature(Icons.Filled.Block, "Без рекламы"),
    PremiumFeature(Icons.Filled.EmojiEmotions, "Эмодзи и реакции"),
)

@Composable
private fun PremiumFeatureTile(feature: PremiumFeature, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.heightIn(min = 112.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    feature.icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                tr(feature.title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PremiumScreen(isPremium: Boolean?, contentPadding: PaddingValues) {
    val openLink = LocalOpenLink.current
    SettingsPageColumn(contentPadding) {
        PremiumStatusCard(isPremium)
        SectionLabel("Возможности Premium")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            premiumFeatures.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { feature -> PremiumFeatureTile(feature, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Button(
            onClick = { openLink(PREMIUM_BOT) },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            Text(if (isPremium == true) tr("Управление подпиской") else tr("Подписаться"))
        }
        SettingsFootnote("Стоимость зависит от региона. Подписка оформляется через официальный бот Telegram.")
    }
}

@Composable
fun StarsScreen(
    contentPadding: PaddingValues,
    giftRepository: GiftRepository? = null,
    chatRepository: ChatRepository? = null,
    onGift: () -> Unit,
) {
    val openLink = LocalOpenLink.current
    val balanceState = giftRepository?.starBalance?.collectAsState()?.value
    var filterIncoming by remember { mutableStateOf<Boolean?>(null) }
    var transactions by remember { mutableStateOf<List<StarTransactionUi>>(emptyList()) }
    var loadingTx by remember { mutableStateOf(false) }
    var txError by remember { mutableStateOf(false) }
    var balanceSettled by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }
    var showMarket by remember { mutableStateOf(false) }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    LaunchedEffect(giftRepository, filterIncoming, retryToken) {
        val repo = giftRepository
        if (repo == null) {
            balanceSettled = true
            transactions = emptyList()
            loadingTx = false
            txError = false
            return@LaunchedEffect
        }
        loadingTx = true
        txError = false
        runCatching { repo.starTransactions(incomingOnly = filterIncoming) }
            .onSuccess { page -> transactions = page.transactions }
            .onFailure { txError = true }
        loadingTx = false
        balanceSettled = true
    }

    SettingsPageColumn(contentPadding) {
        Hero(
            StarsCoinIcon,
            tr("Звёзды Telegram"),
            tr("Покупайте звёзды, отправляйте подарки и покупайте коллекционные NFT на маркете."),
        )
        StarBalanceCard(balanceState, loading = !balanceSettled)
        Button(onClick = { showMarket = true }, enabled = giftRepository != null && chatRepository != null, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Storefront, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Маркет подарков и NFT")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { openLink(PREMIUM_BOT) }, modifier = Modifier.weight(1f)) {
                Text(tr("Купить звёзды"))
            }
            OutlinedButton(onClick = onGift, modifier = Modifier.weight(1f)) {
                Text(tr("Подарить звёзды"))
            }
        }
        SettingGroup {
            item {
                SettingRow(
                    "Заработать звёзды",
                    subtitle = "Делитесь ссылками на мини-приложения и получайте часть их дохода в звёздах.",
                    icon = Icons.Filled.Share,
                    value = "NEW",
                    onClick = { openLink(STARS_DOCS) },
                )
            }
        }
        Text(
            tr("История операций"),
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = filterIncoming == null, onClick = { filterIncoming = null }, label = { Text(tr("Все операции")) })
            FilterChip(selected = filterIncoming == true, onClick = { filterIncoming = true }, label = { Text(tr("Пополнения")) })
            FilterChip(selected = filterIncoming == false, onClick = { filterIncoming = false }, label = { Text(tr("Списания")) })
        }
        when {
            loadingTx -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.size(28.dp))
            }
            txError -> Column(Modifier.fillMaxWidth()) {
                SettingsFootnote("Не удалось загрузить историю операций. Проверьте соединение.")
                TextButton(onClick = { retryToken++ }) { Text(tr("Повторить")) }
            }
            transactions.isEmpty() -> SettingsFootnote("История операций в Telegram Stars пока пуста.")
            else -> Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                transactions.forEach { tx -> StarTransactionRow(tx, fmt) }
            }
        }
    }

    if (showMarket && giftRepository != null && chatRepository != null) {
        GiftMarketplaceSheet(
            giftRepository = giftRepository,
            chatRepository = chatRepository,
            onDismiss = { showMarket = false },
        )
    }
}

@Composable
fun BusinessScreen(contentPadding: PaddingValues) {
    val openLink = LocalOpenLink.current
    SettingsPageColumn(contentPadding) {
        Hero(
            Icons.Filled.Storefront,
            "Telegram для бизнеса",
            "Превратите аккаунт в бизнес-страницу с дополнительными возможностями. Telegram Premium временно включает в себя преимущества Telegram для бизнеса.",
        )
        SettingGroup {
            item { SettingRow("Адрес", subtitle = "Местоположение и адрес вашего бизнеса в профиле.", icon = Icons.Filled.LocationOn) }
            item { SettingRow("Часы работы", subtitle = "График работы для удобства клиентов.", icon = Icons.Filled.Schedule) }
            item { SettingRow("Быстрые ответы", subtitle = "Заготовленные ответы с форматированным текстом и медиафайлами.", icon = Icons.Filled.Bolt) }
            item { SettingRow("Приветствие и автоответ", subtitle = "Автоматические сообщения для новых клиентов и в нерабочее время.", icon = Icons.Filled.Forum) }
            item { SettingRow("Чат-боты", subtitle = "Подключайте ботов, которые отвечают клиентам от вашего имени.", icon = Icons.Filled.SmartToy) }
        }
        SettingsFootnote("Функции бизнес-аккаунта настраиваются в официальном приложении Telegram; здесь они пока недоступны.")
        Button(onClick = { openLink(PREMIUM_BOT) }, modifier = Modifier.fillMaxWidth()) {
            Text("Подписаться")
        }
    }
}

/** Нижняя панель «Отправить подарок»: маркет NFT или выбор адресата для подарка. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftSheet(
    repository: ChatRepository,
    giftRepository: GiftRepository? = null,
    onOpenChat: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showMarket by remember { mutableStateOf(false) }
    val me by produceState<ProfileItem?>(null) { value = runCatching { repository.loadProfile() }.getOrNull() }
    val contacts by produceState<List<ContactItem>>(emptyList()) { value = runCatching { repository.loadContacts() }.getOrDefault(emptyList()) }
    val shown = contacts.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }

    fun open(userId: Long) {
        scope.launch {
            try {
                onOpenChat(repository.openPrivateChat(userId))
                onDismiss()
            } catch (e: Exception) {
                UiErrorReporter.report(e, tr("Не удалось открыть чат"))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Text("Подарки и NFT", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
        if (giftRepository != null) {
            Button(
                onClick = { showMarket = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Filled.Storefront, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Открыть маркет подарков и NFT")
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text("Поиск людей для отправки подарка…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
        )
        LazyColumn(Modifier.heightIn(max = 480.dp)) {
            val profile = me
            if (profile != null && query.isBlank()) {
                item { GiftSection("Это вы") }
                item {
                    GiftPerson(profile.name, "приобретите себе подарок", profile.avatarFileId, repository) { open(profile.id) }
                }
            }
            if (shown.isNotEmpty()) item { GiftSection("Контакты") }
            items(shown, key = { it.id }, contentType = { "gift-person" }) { c ->
                Box(animateItemSmooth()) {
                    GiftPerson(c.name, c.statusText, c.avatarFileId, repository) { open(c.id) }
                }
            }
        }
    }
    if (showMarket && giftRepository != null) {
        GiftMarketplaceSheet(
            giftRepository = giftRepository,
            chatRepository = repository,
            onDismiss = { showMarket = false },
        )
    }
}

@Composable
private fun GiftSection(text: String) {
    Text(
        text,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun GiftPerson(name: String, subtitle: String, avatarFileId: Int?, repository: ChatRepository, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileAvatar(title = name, fileId = avatarFileId, fileState = repository::fileState)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
