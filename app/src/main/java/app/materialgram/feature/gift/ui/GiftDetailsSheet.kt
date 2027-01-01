@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.gift.ui

import app.materialgram.core.ui.component.DialogActionButton
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.ExpressiveCheckbox
import app.materialgram.core.ui.component.TelegramStar
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.format.formatThousands
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.FilledTonalButton
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.core.ui.component.OutlinedButton
import app.materialgram.core.ui.error.toUserError
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.gift.data.GiftRepository
import app.materialgram.feature.gift.data.ProfileGiftUi
import app.materialgram.feature.gift.data.UpgradedAttributeUi
import app.materialgram.feature.gift.data.UpgradedGiftDetails
import app.materialgram.feature.gift.data.UpgradedGiftValueUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import app.materialgram.core.ui.error.UiErrorReporter

/**
 * Страница подарка/NFT: выезжает снизу на всю высоту, как в Telegram.
 * Внутри — крупное превью, редкость, характеристики, оценка и действия владельца.
 */
@Composable
fun GiftDetailsFullDialog(
    profileGift: ProfileGiftUi? = null,
    standaloneUpgraded: UpgradedGiftDetails? = null,
    canManage: Boolean = false,
    isSelf: Boolean = false,
    ownerChatId: Long = 0L,
    pinnedIds: List<String> = emptyList(),
    giftRepository: GiftRepository,
    chatRepository: ChatRepository,
    onMutated: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var busy by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        dragHandle = null,
    ) {
        GiftDetailsContent(
            profileGift = profileGift,
            standaloneUpgraded = standaloneUpgraded,
            canManage = canManage,
            isSelf = isSelf,
            ownerChatId = ownerChatId,
            pinnedIds = pinnedIds,
            giftRepository = giftRepository,
            chatRepository = chatRepository,
            onMutated = onMutated,
            onClose = onDismiss,
            busy = busy,
            onBusyChange = { busy = it },
            modifier = Modifier.fillMaxWidth().fillMaxHeight(GiftSheetHeightFraction),
        )
    }
}

/** Содержимое страницы подарка. Используется и внутри маркета без вложенной панели. */
@Composable
internal fun GiftDetailsContent(
    giftRepository: GiftRepository,
    chatRepository: ChatRepository,
    modifier: Modifier = Modifier,
    profileGift: ProfileGiftUi? = null,
    standaloneUpgraded: UpgradedGiftDetails? = null,
    canManage: Boolean = false,
    isSelf: Boolean = false,
    ownerChatId: Long = 0L,
    pinnedIds: List<String> = emptyList(),
    onMutated: () -> Unit = {},
    onClose: () -> Unit = {},
    busy: Boolean = false,
    onBusyChange: (Boolean) -> Unit = {},
    showBack: Boolean = false,
) {
    val context = LocalContext.current
    val openLink = LocalOpenLink.current
    val scope = rememberCoroutineScope()
    val up = profileGift?.upgraded ?: standaloneUpgraded
    val scheme = MaterialTheme.colorScheme
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    var valueInfo by remember(up?.slug) { mutableStateOf<UpgradedGiftValueUi?>(null) }
    var valueLoaded by remember(up?.slug) { mutableStateOf(up?.slug.isNullOrBlank()) }
    var valueError by remember(up?.slug) { mutableStateOf<String?>(null) }
    var valueTick by remember(up?.slug) { mutableIntStateOf(0) }
    var showSellResaleDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showTransferPicker by remember { mutableStateOf(false) }
    var showBuyTargetPicker by remember { mutableStateOf(false) }
    var showBuyCurrencyDialog by remember { mutableStateOf(false) }
    var buyWithTon by remember(up?.slug) { mutableStateOf(up?.toncoinOnly == true) }
    var showUpgradeConfirm by remember { mutableStateOf(false) }
    var keepOriginalOnUpgrade by remember { mutableStateOf(true) }

    LaunchedEffect(up?.slug, valueTick) {
        val slug = up?.slug.orEmpty()
        if (slug.isBlank()) {
            valueInfo = null
            valueError = null
            valueLoaded = true
            return@LaunchedEffect
        }
        valueLoaded = false
        valueError = null
        try {
            valueInfo = giftRepository.upgradedGiftValue(slug)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            valueInfo = null
            valueError = e.toUserError(tr("Не удалось получить цену")).message
        }
        valueLoaded = true
    }

    fun runAction(successToast: String, closeAfter: Boolean = false, block: suspend () -> Unit) {
        if (busy) return
        onBusyChange(true)
        scope.launch {
            try {
                block()
                Toast.makeText(context, successToast.replace("⭐ ", ""), Toast.LENGTH_SHORT).show()
                onMutated()
                onBusyChange(false)
                if (closeAfter) onClose()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiErrorReporter.report(e, tr("Не удалось выполнить действие"))
                onBusyChange(false)
            }
        }
    }

    val titleLine = when {
        up != null -> "${up.title} #${up.number}"
        profileGift != null && profileGift.number > 0 -> "${profileGift.title} #${profileGift.number}"
        profileGift != null -> profileGift.title
        else -> tr("Подарок")
    }
    val onSale = up?.let { it.resaleStars != null || it.resaleTonCents != null } == true
    val priceLabel = when {
        up == null -> ""
        up.resaleStars != null && !up.toncoinOnly -> "⭐ ${formatStars(up.resaleStars)}"
        up.resaleTonCents != null -> formatTon(up.resaleTonCents)
        else -> ""
    }
    // Цена именно в выбранной валюте покупки (для заголовка пикера получателя).
    val buyPriceLabel = if (buyWithTon) up?.resaleTonCents?.let { formatTon(it) } ?: priceLabel else priceLabel
    val buy: () -> Unit = {
        if (up != null) {
            val hasStars = up.resaleStars != null
            val hasTon = up.resaleTonCents != null
            when {
                // TON-only лот или цены в звёздах нет: покупка в TON внутри приложения.
                up.toncoinOnly || !hasStars -> {
                    buyWithTon = true
                    showBuyTargetPicker = true
                }
                // Доступны обе валюты: даём выбрать, как в официальном клиенте.
                hasTon -> showBuyCurrencyDialog = true
                else -> {
                    buyWithTon = false
                    showBuyTargetPicker = true
                }
            }
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (!busy) onClose() }) {
                Icon(
                    if (showBack) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.Close,
                    contentDescription = if (showBack) tr("Назад") else tr("Закрыть"),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (up != null) tr("Коллекционный подарок") else tr("Подарок"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    titleLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (up?.slug?.isNotBlank() == true) {
                IconButton(onClick = { openLink("https://fragment.com/gift/${up.slug}") }) {
                    Icon(Icons.Filled.Diamond, contentDescription = "Fragment", tint = scheme.primary)
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") {
                GiftHero(
                    up = up,
                    profileGift = profileGift,
                    chatRepository = chatRepository,
                    onCopy = { copyClip(context, it) },
                )
            }

            if (up != null) {
                item(key = "attributes") {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UpgradedAttributeChip(tr("Модель"), up.model)
                        UpgradedAttributeChip(tr("Узор"), up.symbol)
                        UpgradedAttributeChip(tr("Фон"), up.backdrop)
                    }
                }
            }

            if (up != null) {
                item(key = "value") {
                    Column(
                        Modifier.animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val err = valueError
                        when {
                            !valueLoaded -> GiftLoadingBox(Modifier.height(84.dp))
                            err != null -> InlineErrorCard(
                                error = err.toUserError(tr("Не удалось получить цену")),
                                onRetry = { valueTick++ },
                            )
                            else -> {
                                val info = valueInfo
                                if (info != null && (info.value > 0L || info.minimumPrice > 0L || info.averageSalePrice > 0L || info.telegramListedCount + info.fragmentListedCount > 0)) {
                                    MarketValueSection(info)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "details") {
                val sender = profileGift?.let {
                    when {
                        it.isPrivate -> tr("Скрытый отправитель")
                        it.senderName != null -> it.senderName
                        else -> null
                    }
                }
                if (up != null) {
                    AttributeTable(
                        rows = buildList {
                            up.ownerName?.let { add(tr("Владелец") to it) }
                            sender?.let { add(tr("Отправитель") to it) }
                            add(tr("Модель") to "${up.model.name} (${up.model.rarityLabel})")
                            add(tr("Узор") to "${up.symbol.name} (${up.symbol.rarityLabel})")
                            add(tr("Фон") to "${up.backdrop.name} (${up.backdrop.rarityLabel})")
                            up.resaleStars?.let { add(tr("Цена на маркете") to "⭐ ${formatStars(it)}") }
                            up.resaleTonCents?.let { add(tr("Цена (TON)") to formatTon(it)) }
                            up.giftAddress?.let { add(tr("TON-адрес") to "${it.take(8)}…${it.takeLast(6)}") }
                            if (up.originalDate > 0) add(tr("Создан") to fmt.format(Date(up.originalDate * 1000L)))
                        },
                        copyable = buildMap { up.giftAddress?.let { put(tr("TON-адрес"), it) } },
                        onCopy = { copyClip(context, it) },
                    )
                } else if (profileGift != null) {
                    AttributeTable(
                        rows = buildList {
                            sender?.let { add(tr("Отправитель") to it) }
                            if (profileGift.starCount > 0L) add(tr("Стоимость") to "⭐ ${formatStars(profileGift.starCount)}")
                            if (profileGift.sellStarCount > 0L) add(tr("Обмен на звёзды") to "⭐ ${formatStars(profileGift.sellStarCount)}")
                            if (profileGift.date > 0) add(tr("Дата") to fmt.format(Date(profileGift.date * 1000L)))
                        },
                    )
                }
            }

            val note = profileGift?.text.orEmpty().ifBlank { up?.originalText.orEmpty() }
            if (note.isNotBlank()) {
                item(key = "note") {
                    NoteCard(note)
                }
            }

            if (canManage && profileGift != null) {
                item(key = "manage") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp), tint = scheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr("Управление подарком"),
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (up != null) {
                                if (isSelf) {
                                    FilledTonalButton(
                                        onClick = { runAction(tr("Установлен как эмодзи-статус")) { giftRepository.wearAsEmojiStatus(up) } },
                                        enabled = !busy,
                                    ) {
                                        Icon(Icons.Filled.Face, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("В статус"))
                                    }
                                    if (up.colorsId != 0L) {
                                        FilledTonalButton(
                                            onClick = { runAction(tr("Цвета профиля обновлены")) { giftRepository.wearProfileColors(up.colorsId) } },
                                            enabled = !busy,
                                        ) {
                                            Icon(Icons.Filled.Palette, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("Цвета"))
                                        }
                                    }
                                }
                                if (profileGift.canBeTransferred) {
                                    FilledTonalButton(
                                        onClick = { showTransferPicker = true },
                                        enabled = !busy,
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Передать"))
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (onSale) {
                                            runAction(tr("Подарок снят с продажи")) {
                                                giftRepository.setResalePrice(profileGift.receivedGiftId, null)
                                            }
                                        } else {
                                            showSellResaleDialog = true
                                        }
                                    },
                                    enabled = !busy,
                                ) {
                                    Icon(Icons.Filled.Sell, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (onSale) tr("Снять с продажи") else tr("На маркет"))
                                }
                                if (profileGift.dropOriginalDetailsStarCount > 0L &&
                                    (up.originalSender != null || up.originalText != null)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runAction(
                                                tr("Исходные детали скрыты"),
                                            ) {
                                                giftRepository.dropOriginalDetails(
                                                    profileGift.receivedGiftId,
                                                    profileGift.dropOriginalDetailsStarCount,
                                                )
                                            }
                                        },
                                        enabled = !busy,
                                    ) {
                                        Icon(Icons.Filled.VisibilityOff, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        TelegramStarText(
                                            tr("Скрыть детали · ⭐ {0}", formatStars(profileGift.dropOriginalDetailsStarCount)),
                                        )
                                    }
                                }
                                if (isSelf) {
                                    OutlinedButton(
                                        onClick = { showWithdrawDialog = true },
                                        enabled = !busy,
                                    ) {
                                        Icon(Icons.Filled.Diamond, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Вывести на Fragment"))
                                    }
                                }
                            } else {
                                if (profileGift.canBeUpgraded) {
                                    Button(
                                        onClick = { showUpgradeConfirm = true },
                                        enabled = !busy,
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        TelegramStarText(
                                            if (profileGift.upgradeStarCount > 0L) tr("Улучшить до NFT · ⭐ {0}", formatStars(profileGift.upgradeStarCount))
                                            else tr("Улучшить до NFT"),
                                        )
                                    }
                                }
                                if (profileGift.sellStarCount > 0L) {
                                    OutlinedButton(
                                        onClick = {
                                            runAction(tr("Подарок обменян на ⭐ {0}", formatStars(profileGift.sellStarCount)), closeAfter = true) {
                                                giftRepository.sellGift(profileGift.receivedGiftId)
                                            }
                                        },
                                        enabled = !busy,
                                    ) {
                                        TelegramStar(Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        TelegramStarText(tr("Обменять · ⭐ {0}", formatStars(profileGift.sellStarCount)))
                                    }
                                }
                            }

                            val isPinned = profileGift.isPinned || profileGift.receivedGiftId in pinnedIds
                            OutlinedButton(
                                onClick = {
                                    val nextPinned = if (isPinned) {
                                        pinnedIds - profileGift.receivedGiftId
                                    } else {
                                        (listOf(profileGift.receivedGiftId) + pinnedIds).take(6)
                                    }
                                    runAction(if (isPinned) tr("Откреплено") else tr("Закреплено в профиле")) {
                                        val targetChat = ownerChatId.takeIf { it != 0L } ?: chatRepository.loadProfile().id
                                        giftRepository.setPinned(targetChat, nextPinned)
                                    }
                                },
                                enabled = !busy,
                            ) {
                                Icon(Icons.Filled.PushPin, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isPinned) tr("Открепить") else tr("Закрепить"))
                            }

                            OutlinedButton(
                                onClick = {
                                    runAction(if (profileGift.isSaved) tr("Скрыто из профиля") else tr("Показано в профиле")) {
                                        giftRepository.toggleSaved(profileGift.receivedGiftId, !profileGift.isSaved)
                                    }
                                },
                                enabled = !busy,
                            ) {
                                Icon(
                                    if (profileGift.isSaved) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    null,
                                    Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (profileGift.isSaved) tr("Скрыть") else tr("Показать"))
                            }
                        }
                    }
                }
            }
        }

        if (up != null && onSale && !canManage) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainer,
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Цена на маркете"),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                        TelegramStarText(
                            priceLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Button(onClick = buy, enabled = !busy) {
                        Icon(Icons.Filled.Storefront, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Купить"))
                    }
                }
            }
        }
    }

    if (showUpgradeConfirm && profileGift != null) {
        AppDialog(
            onDismissRequest = { showUpgradeConfirm = false },
            title = { Text(tr("Улучшить подарок до NFT")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelegramStarText(
                        if (profileGift.upgradeStarCount > 0L) {
                            tr(
                                "Улучшение превратит подарок в уникальный коллекционный NFT с моделью, узором и фоном. Стоимость: ⭐ {0}.",
                                formatStars(profileGift.upgradeStarCount),
                            )
                        } else {
                            tr("Подарок будет преобразован в уникальный коллекционный NFT со случайной моделью, узором и фоном.")
                        },
                    )
                    Row(
                        Modifier.fillMaxWidth().clickable { keepOriginalOnUpgrade = !keepOriginalOnUpgrade },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveCheckbox(checked = keepOriginalOnUpgrade, onCheckedChange = { keepOriginalOnUpgrade = it })
                        Text(tr("Сохранить подпись и автора"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                DialogActionButton(text = tr("Улучшить"), onClick = {
                    showUpgradeConfirm = false
                    runAction(tr("Подарок улучшен до коллекционного NFT!"), closeAfter = true) {
                        giftRepository.upgradeGift(profileGift.receivedGiftId, keepOriginalOnUpgrade, profileGift.upgradeStarCount)
                    }
                })
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showUpgradeConfirm = false }, primary = false) },
        )
    }

    if (showSellResaleDialog && profileGift != null) {
        var starsText by remember { mutableStateOf((up?.resaleStars ?: 250L).toString()) }
        AppDialog(
            onDismissRequest = { showSellResaleDialog = false },
            title = { Text(tr("Выставить на маркет")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Укажите цену продажи в Telegram Stars. После продажи вы получите звёзды за вычетом комиссии Telegram."),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = starsText,
                        onValueChange = { starsText = it.filter(Char::isDigit) },
                        label = { TelegramStarText(tr("Цена в ⭐")) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                val price = starsText.toLongOrNull() ?: 0L
                DialogActionButton(text = tr("Выставить"), onClick = {
                        showSellResaleDialog = false
                        runAction(tr("Выставлено на маркет за ⭐ {0}", formatStars(price))) {
                            giftRepository.setResalePrice(profileGift.receivedGiftId, price)
                        }
                    }, enabled = price > 0L)
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showSellResaleDialog = false }, primary = false) },
        )
    }

    if (showWithdrawDialog && profileGift != null) {
        var password by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text(tr("Вывод подарка на Fragment")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Введите облачный пароль: по нему будет сформирована ссылка на вывод подарка на Fragment."),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(tr("Облачный пароль")) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Получить ссылку"),
                    onClick = {
                        showWithdrawDialog = false
                        runAction(tr("Ссылка на вывод открыта")) {
                            val url = giftRepository.upgradedGiftWithdrawalUrl(
                                profileGift.receivedGiftId,
                                password,
                            )
                            openLink(url)
                        }
                    },
                    enabled = password.isNotEmpty(),
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showWithdrawDialog = false }, primary = false) },
        )
    }

    if (showTransferPicker && profileGift != null) {
        RecipientPickerDialog(
            title = tr("Кому передать NFT"),
            subtitle = if (profileGift.transferStarCount > 0L) {
                tr("Комиссия передачи: ⭐ {0}", formatStars(profileGift.transferStarCount))
            } else {
                tr("Выберите получателя или канал")
            },
            chatRepository = chatRepository,
            includeSelf = false,
            onPickChat = { targetChatId ->
                showTransferPicker = false
                runAction(tr("NFT-подарок передан!"), closeAfter = true) {
                    giftRepository.transferGift(profileGift.receivedGiftId, targetChatId, profileGift.transferStarCount)
                }
            },
            onDismiss = { showTransferPicker = false },
        )
    }

    if (showBuyCurrencyDialog && up != null) {
        AppDialog(
            onDismissRequest = { showBuyCurrencyDialog = false },
            title = { Text(tr("Выберите валюту покупки")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            buyWithTon = false
                            showBuyCurrencyDialog = false
                            showBuyTargetPicker = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TelegramStarText(tr("Купить за ⭐ {0}", formatStars(up.resaleStars ?: 0L)))
                    }
                    OutlinedButton(
                        onClick = {
                            buyWithTon = true
                            showBuyCurrencyDialog = false
                            showBuyTargetPicker = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(tr("Купить за {0}", formatTon(up.resaleTonCents ?: 0L)))
                    }
                }
            },
            confirmButton = {},
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showBuyCurrencyDialog = false }, primary = false) },
        )
    }

    if (showBuyTargetPicker && up != null) {
        RecipientPickerDialog(
            title = tr("Купить NFT · {0}", buyPriceLabel),
            subtitle = tr("Кому отправить купленный с маркета подарок?"),
            chatRepository = chatRepository,
            includeSelf = true,
            onPickChat = { targetChatId ->
                showBuyTargetPicker = false
                runAction(tr("NFT успешно куплен с маркета!"), closeAfter = true) {
                    giftRepository.buyResoldGift(up.slug, targetChatId, up.resaleStars, up.resaleTonCents, useTon = buyWithTon)
                }
            },
            onDismiss = { showBuyTargetPicker = false },
        )
    }
}

@Composable
private fun GiftHero(
    up: UpgradedGiftDetails?,
    profileGift: ProfileGiftUi?,
    chatRepository: ChatRepository,
    onCopy: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val stickerScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.94f,
        animationSpec = tween(220),
        label = "giftHeroScale",
    )
    val stickerAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(220),
        label = "giftHeroAlpha",
    )
    val shape = RoundedCornerShape(28.dp)
    val center = tdRgbColor(up?.backdrop?.centerColor ?: 0, scheme.primaryContainer)
    val edge = tdRgbColor(up?.backdrop?.edgeColor ?: 0, scheme.surfaceContainerHigh)
    val bannerText = tdRgbColor(up?.backdrop?.textColor ?: 0, if (up != null) Color.White else scheme.onSurface)
    val sticker = up?.model?.sticker ?: profileGift?.sticker
    val title = when {
        up != null -> "${up.title} #${up.number}" +
            if (up.maxUpgraded > 0) " / ${up.maxUpgraded}" else if (up.totalUpgraded > 0) " (${up.totalUpgraded})" else ""
        profileGift != null && profileGift.number > 0 -> "${profileGift.title} #${profileGift.number}"
        profileGift != null -> profileGift.title
        else -> tr("Подарок")
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(if (up != null) 326.dp else 276.dp)
            .clip(shape)
            .background(
                if (up != null) {
                    Brush.radialGradient(listOf(center, edge))
                } else {
                    Brush.verticalGradient(listOf(scheme.primaryContainer, scheme.surfaceContainerHigh))
                },
            )
            .border(1.dp, Color.White.copy(alpha = if (up != null) 0.16f else 0f), shape),
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(140.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f)))),
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(238.dp)
                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape),
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(178.dp)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)), CircleShape),
        )

        if (up != null) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.30f),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Diamond, null, tint = Color(0xFFFFD76A), modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("NFT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            if (up.backdrop.rarityLabel.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.30f),
                    contentColor = Color(0xFFFFD76A),
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                ) {
                    Text(
                        up.backdrop.rarityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (sticker != null) {
            GiftStickerPreview(
                sticker = sticker,
                fileState = chatRepository::fileState,
                download = chatRepository::download,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (up != null) 58.dp else 34.dp)
                    .size(if (up != null) 168.dp else 132.dp)
                    .graphicsLayer {
                        scaleX = stickerScale
                        scaleY = stickerScale
                        alpha = stickerAlpha
                    },
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = bannerText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (up != null) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HeroChip(
                        icon = Icons.Filled.Diamond,
                        text = "#${up.number}",
                        onClick = { onCopy("#${up.number}") },
                    )
                    if (up.slug.isNotBlank()) {
                        HeroChip(
                            text = "t.me/nft/${up.slug}",
                            onClick = { onCopy("https://t.me/nft/${up.slug}") },
                        )
                    }
                }
            } else if (profileGift != null && profileGift.starCount > 0L) {
                HeroChip(star = true, text = formatStars(profileGift.starCount))
            }
        }
    }
}

@Composable
private fun HeroChip(
    text: String,
    icon: ImageVector? = null,
    star: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.30f),
        contentColor = Color.White,
        modifier = if (onClick != null) Modifier.clip(CircleShape).clickable(onClick = onClick) else Modifier,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (star) {
                TelegramStar(Modifier.size(11.dp))
                Spacer(Modifier.width(4.dp))
            } else if (icon != null) {
                Icon(icon, null, tint = Color(0xFFFFD76A), modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(4.dp))
            }
            TelegramStarText(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onClick != null) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = tr("Копировать"),
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

@Composable
private fun MarketValueSection(info: UpgradedGiftValueUi) {
    val listed = info.telegramListedCount + info.fragmentListedCount
    val tiles = buildList {
        if (info.value > 0L) {
            val label = if (info.isValueAverage) tr("Средняя оценка") else tr("Оценка")
            add(label to formatMarketPrice(info.currency, info.value))
        }
        if (info.minimumPrice > 0L) {
            add(tr("Минимум") to formatMarketPrice(info.currency, info.minimumPrice))
        }
        if (info.averageSalePrice > 0L) {
            add(tr("Средняя за месяц") to formatMarketPrice(info.currency, info.averageSalePrice))
        }
        add(tr("В продаже") to if (listed > 0) formatThousands(listed.toLong()) else "—")
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            tr("Оценка на маркете"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value) ->
                    MarketStatTile(label, value, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (info.lastSalePrice > 0L) {
            TelegramStarText(
                tr("Последняя продажа: {0}", formatMarketPrice(info.currency, info.lastSalePrice)) +
                    if (info.lastSaleDate > 0) " · " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(info.lastSaleDate * 1000L)) else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MarketStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TelegramStarText(
                value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NoteCard(note: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerHigh)
            .padding(12.dp),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(34.dp)
                .clip(CircleShape)
                .background(scheme.primary),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = scheme.onSurfaceVariant,
        )
    }
}

/** Компактная плашка атрибута NFT-подарка: модель, узор или фон с редкостью. */
@Composable
private fun UpgradedAttributeChip(label: String, attribute: UpgradedAttributeUi) {
    val shape = RoundedCornerShape(16.dp)
    val center = tdRgbColor(attribute.centerColor, Color.White.copy(alpha = 0.10f))
    val edge = tdRgbColor(attribute.edgeColor, Color.Black.copy(alpha = 0.25f))
    Box(
        Modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(center.copy(alpha = 0.62f), edge.copy(alpha = 0.82f))))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape),
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.68f),
            )
            Text(
                attribute.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (attribute.rarityLabel.isNotBlank()) {
                Text(
                    attribute.rarityLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color(0xFFFFD76A),
                )
            }
        }
    }
}

@Composable
internal fun AttributeTable(
    rows: List<Pair<String, String>>,
    /** Значения, которые можно скопировать по нажатию: подпись строки → полный текст. */
    copyable: Map<String, String> = emptyMap(),
    onCopy: ((String) -> Unit)? = null,
) {
    if (rows.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            rows.forEachIndexed { idx, (k, v) ->
                val copyValue = copyable[k]?.takeIf { onCopy != null }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (copyValue != null) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCopy?.invoke(copyValue) }
                            } else {
                                Modifier
                            },
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(k, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                        TelegramStarText(
                            v,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (copyValue != null) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = tr("Копировать"),
                                tint = scheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                if (idx != rows.lastIndex) HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}
