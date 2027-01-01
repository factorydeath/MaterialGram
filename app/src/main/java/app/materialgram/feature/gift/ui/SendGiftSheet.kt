@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.gift.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import app.materialgram.core.ui.component.ExpressiveCheckbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TelegramStar
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.error.UserError
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.GiftCatalogItem
import app.materialgram.feature.gift.data.GiftRepository

/**
 * Нижняя панель отправки подарка: каталог с явными остатками,
 * блокировкой распроданных подарков и живым превью выбора.
 */
@Composable
fun SendGiftSheet(
    recipientTitle: String,
    catalog: List<GiftCatalogItem>,
    loading: Boolean,
    sending: Boolean,
    chatRepository: ChatRepository,
    onSend: (GiftCatalogItem, note: String, hideName: Boolean, payUpgrade: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit = {},
    error: UserError? = null,
    giftRepository: GiftRepository? = null,
) {
    var selected by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var sendBlockReason by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var hideName by remember { mutableStateOf(false) }
    var payUpgrade by remember { mutableStateOf(false) }

    LaunchedEffect(catalog) {
        val current = selected
        selected = if (current != null && catalog.any { it.id == current.id && !it.isSoldOut }) {
            catalog.first { it.id == current.id }
        } else {
            catalog.firstOrNull { !it.isSoldOut }
        }
    }
    LaunchedEffect(selected?.id) { payUpgrade = false }
    // canSendGift: серверная причина, почему этот подарок сейчас отправить нельзя
    // (например, исчерпан дневной лимит). При ошибке проверки не блокируем: sendGift валидирует сам.
    LaunchedEffect(selected?.id, giftRepository) {
        val gift = selected
        sendBlockReason = if (gift == null || giftRepository == null) null
        else runCatching { giftRepository.canSendGift(gift.id) }.getOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = { if (!sending) onDismiss() },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(GiftSheetHeightFraction)
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (recipientTitle.isBlank()) {
                            tr("Отправить подарок")
                        } else {
                            tr("Подарок для «{0}»", recipientTitle)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        tr("Выберите подарок за Telegram Stars"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = { if (!sending) onDismiss() }) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"))
                }
            }

            when {
                loading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(9) { GiftSkeletonCard() }
                    }
                }
                error != null -> {
                    Box(
                        Modifier.fillMaxWidth().weight(1f).padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        InlineErrorCard(error = error, onRetry = onRetry)
                    }
                }
                catalog.isEmpty() -> {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        GiftEmptyState(
                            icon = Icons.Filled.CardGiftcard,
                            title = tr("Каталог пуст"),
                            subtitle = tr("Не удалось загрузить доступные подарки"),
                            actionLabel = tr("Обновить"),
                            onAction = onRetry,
                        )
                    }
                }
                else -> {
                    val picked = selected
                    Column(Modifier.fillMaxWidth().weight(1f)) {
                        // Превью фиксировано над сеткой: при выборе другого подарка мгновенно
                        // заменяется на месте, а не уезжает вверх скроллящейся ленты.
                        Box(Modifier.fillMaxWidth().animateContentSize()) {
                            if (picked != null) {
                                key(picked.id) { SelectedGiftPreview(picked, chatRepository) }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 92.dp),
                                ) {
                                    Box(Modifier.padding(12.dp), contentAlignment = Alignment.CenterStart) {
                                        Text(
                                            tr("Все подарки в каталоге распроданы"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 8.dp),
                        ) {
                            items(catalog, key = { it.id }, contentType = { "send-gift" }) { item ->
                                GiftSendCard(
                                    item = item,
                                    fileState = chatRepository::fileState,
                                    download = chatRepository::download,
                                    selected = picked?.id == item.id,
                                    onClick = { if (!item.isSoldOut && !sending) selected = item },
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        ) {
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { if (it.length <= 128) note = it },
                                    enabled = !sending,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    placeholder = { Text(tr("Подпись к подарку (необязательно)")) },
                                )
                                Row(
                                    Modifier.fillMaxWidth().clickable(enabled = !sending) { hideName = !hideName },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ExpressiveCheckbox(checked = hideName, onCheckedChange = { if (!sending) hideName = it })
                                    Text(tr("Скрыть моё имя"), style = MaterialTheme.typography.bodySmall)
                                }
                                if (picked != null && picked.upgradeStarCount > 0L) {
                                    Row(
                                        Modifier.fillMaxWidth().clickable(enabled = !sending) { payUpgrade = !payUpgrade },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ExpressiveCheckbox(checked = payUpgrade, onCheckedChange = { if (!sending) payUpgrade = it })
                                        TelegramStarText(
                                            tr("Оплатить улучшение (+{0} ⭐)", formatStars(picked.upgradeStarCount)),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                val totalStars = (picked?.starCount ?: 0L) +
                                    if (payUpgrade) (picked?.upgradeStarCount ?: 0L) else 0L
                                sendBlockReason?.let { reason ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        picked?.let { onSend(it, note, hideName, payUpgrade && it.upgradeStarCount > 0L) }
                                    },
                                    enabled = !sending && picked != null && !picked.isSoldOut && sendBlockReason == null,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                                ) {
                                    if (sending) {
                                        LoadingIndicator(Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(tr("Отправка…"))
                                    } else if (picked == null) {
                                        Text(tr("Выберите подарок"))
                                    } else {
                                        TelegramStarText(tr("Отправить · ⭐ {0}", formatStars(totalStars)))
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedGiftPreview(item: GiftCatalogItem, chatRepository: ChatRepository) {
    val tier = rememberDeviceTier()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GiftStickerPreview(
                sticker = item.sticker,
                fileState = chatRepository::fileState,
                download = chatRepository::download,
                modifier = Modifier.size(68.dp),
                animate = tier == DeviceTier.High,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    item.title.ifBlank { tr("Подарок") },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TelegramStar(Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        formatStars(item.starCount),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            item.remainingCount == null -> tr("Без лимита")
                            item.remainingCount > 0 -> tr("Осталось {0}", item.remainingCount)
                            else -> tr("Распродано")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.upgradeStarCount > 0L) {
                    TelegramStarText(
                        tr("Улучшение до NFT: +⭐ {0}", formatStars(item.upgradeStarCount)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}
