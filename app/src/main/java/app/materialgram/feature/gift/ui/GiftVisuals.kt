package app.materialgram.feature.gift.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TelegramStar
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.GiftCatalogItem
import app.materialgram.feature.chat.data.StickerItem
import app.materialgram.feature.gift.data.GiftCatalogEntry
import app.materialgram.feature.gift.data.ResaleGiftItem
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Подарок нельзя купить в каталоге Telegram, если лимит исчерпан. */
internal val GiftCatalogEntry.isSoldOut: Boolean get() = remainingCount == 0

/** То же для каталога отправки подарка из профиля. */
internal val GiftCatalogItem.isSoldOut: Boolean get() = remainingCount == 0

/** Единая высота всех шторок подарков: переход между каталогом, лотом и деталями не двигает верхний край. */
internal const val GiftSheetHeightFraction = 0.94f

internal fun formatTon(cents: Long): String =
    String.format(Locale.US, "%.2f TON", cents / 100.0)

/**
 * Цена из `UpgradedGiftValueInfo` приходит в минимальных единицах валюты:
 * XTR — звёзды, фиатные ISO 4217 — центы/копейки, TON — нанотоны.
 * Раньше эти числа показывались как «сырые» звёзды, из-за чего оценка маркета
 * выглядела сломанной и завышенной в сотни раз.
 */
internal fun formatMarketPrice(currency: String, smallestUnits: Long): String {
    if (smallestUnits <= 0L) return "—"
    val code = currency.trim().uppercase(Locale.ROOT)
    if (code.isEmpty()) return "⭐ ${formatStars(smallestUnits)}"
    return when (code) {
        "XTR", "STARS" -> "⭐ ${formatStars(smallestUnits)}"
        "TON", "GRAM" -> {
            val amount = BigDecimal.valueOf(smallestUnits).movePointLeft(9).stripTrailingZeros()
            "${amount.toPlainString()} $code"
        }
        else -> {
            val javaCurrency = runCatching { Currency.getInstance(code) }.getOrNull()
            if (javaCurrency == null) {
                "${formatStars(smallestUnits)} $code"
            } else {
                val digits = javaCurrency.defaultFractionDigits.coerceAtLeast(0)
                val amount = BigDecimal.valueOf(smallestUnits).movePointLeft(digits)
                NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
                    this.currency = javaCurrency
                    minimumFractionDigits = digits
                    maximumFractionDigits = digits
                }.format(amount)
            }
        }
    }
}

/**
 * Универсальная плитка подарка: градиент из TDLib, объёмный блик, стикер,
 * подписи и явное состояние «Распродано».
 */
@Composable
internal fun GiftTile(
    center: Color,
    edge: Color,
    sticker: StickerItem?,
    title: String,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    priceLabel: String? = null,
    priceIsStars: Boolean = true,
    radialBackdrop: Boolean = false,
    topStartIcon: ImageVector? = null,
    topStartText: String? = null,
    topEndText: String? = null,
    soldOut: Boolean = false,
    soldOutHint: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val deviceTier = rememberDeviceTier()
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
        label = "giftCardScale",
    )
    val ring = when {
        selected -> MaterialTheme.colorScheme.primary
        soldOut -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.18f)
    }

    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.78f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (radialBackdrop) {
                    Brush.radialGradient(listOf(center, edge))
                } else {
                    Brush.linearGradient(listOf(center, edge))
                },
            )
            .border(if (selected) 2.dp else 1.dp, ring, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // Верхний блик и мягкое свечение под стикером.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(68.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .size(104.dp)
                .background(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent)),
                    CircleShape,
                ),
        )
        if (sticker != null) {
            GiftStickerPreview(
                sticker = sticker,
                fileState = fileState,
                download = download,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
                    .size(64.dp)
                    .graphicsLayer { alpha = if (soldOut) 0.5f else 1f },
                animate = deviceTier == DeviceTier.High && !soldOut,
            )
        }

        if (topStartIcon != null || !topStartText.isNullOrBlank() || !topEndText.isNullOrBlank()) {
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (topStartIcon != null || !topStartText.isNullOrBlank()) {
                    GiftCardBadge(
                        icon = topStartIcon,
                        text = topStartText,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (!topEndText.isNullOrBlank()) {
                    Spacer(Modifier.width(4.dp))
                    GiftCardBadge(
                        text = topEndText,
                        accent = topEndText == "NFT",
                    )
                }
            }
        }

        // Нижний скрим: подписи читаются на любом цвете фона.
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                    ),
                )
                .padding(start = 9.dp, end = 9.dp, top = 28.dp, bottom = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (title.isNotBlank()) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            if (!priceLabel.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (priceIsStars) {
                        TelegramStar(Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        priceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (soldOut) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(top = 18.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.64f),
                contentColor = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            ) {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        tr("Распродано"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    if (!soldOutHint.isNullOrBlank()) {
                        Text(
                            soldOutHint,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }

        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(5.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f), CircleShape),
            )
        }
    }
}

/** Карточка коллекции в каталоге маркета. */
@Composable
fun GiftCatalogCard(
    item: GiftCatalogEntry,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val soldOut = item.isSoldOut
    val hasResale = item.resaleCount > 0
    val hasAuction = item.auctionId != null
    val enabled = !soldOut || hasResale || hasAuction
    val price = when {
        hasAuction -> tr("Ставка")
        hasResale -> tr("от {0}", formatStars(item.minResaleStarCount))
        else -> formatStars(item.starCount)
    }
    val startIcon = when {
        hasAuction -> Icons.Filled.Gavel
        hasResale -> Icons.Filled.Storefront
        else -> null
    }
    val startText = when {
        hasAuction -> tr("Аукцион")
        hasResale -> item.resaleCount.toString()
        else -> null
    }
    GiftTile(
        center = tdRgbColor(item.bgCenterColor, Color(0xFF3A3A44)),
        edge = tdRgbColor(item.bgEdgeColor, Color(0xFF1B1B22)),
        sticker = item.sticker,
        title = item.title.ifBlank { tr("Подарок") },
        fileState = fileState,
        download = download,
        modifier = modifier,
        priceLabel = price,
        priceIsStars = !hasAuction,
        radialBackdrop = item.bgCenterColor != 0 || item.bgEdgeColor != 0,
        topStartIcon = startIcon,
        topStartText = startText,
        topEndText = item.remainingCount?.takeIf { it > 0 }?.let { "×$it" },
        soldOut = soldOut,
        soldOutHint = if (hasResale) tr("Есть на маркете") else null,
        selected = selected,
        enabled = enabled,
        onClick = onClick,
    )
}

/** Карточка подарка в окне отправки: выбор, остаток и блокировка распроданного. */
@Composable
fun GiftSendCard(
    item: GiftCatalogItem,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    GiftTile(
        center = Color(0xFF4A3B63),
        edge = Color(0xFF221B31),
        sticker = item.sticker,
        title = item.title.ifBlank { tr("Подарок") },
        fileState = fileState,
        download = download,
        modifier = modifier,
        priceLabel = formatStars(item.starCount),
        topEndText = item.remainingCount?.takeIf { it > 0 }?.let { "×$it" },
        soldOut = item.isSoldOut,
        selected = selected,
        enabled = !item.isSoldOut,
        onClick = onClick,
    )
}

/** Лот маркета перепродажи: модель NFT, номер и цена. */
@Composable
fun GiftLotCard(
    lot: ResaleGiftItem,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val gift = lot.gift
    val price = when {
        gift.resaleStars != null && !gift.toncoinOnly -> formatStars(gift.resaleStars)
        gift.resaleTonCents != null -> formatTon(gift.resaleTonCents)
        else -> null
    }
    GiftTile(
        center = tdRgbColor(gift.backdrop.centerColor, Color(0xFF3A3A44)),
        edge = tdRgbColor(gift.backdrop.edgeColor, Color(0xFF1B1B22)),
        sticker = gift.model.sticker,
        title = gift.title.ifBlank { tr("NFT-подарок") },
        fileState = fileState,
        download = download,
        modifier = modifier,
        subtitle = gift.model.name.takeIf { it.isNotBlank() },
        priceLabel = price,
        priceIsStars = gift.resaleStars != null && !gift.toncoinOnly,
        radialBackdrop = gift.backdrop.centerColor != 0 || gift.backdrop.edgeColor != 0,
        topStartIcon = Icons.Filled.Diamond,
        topStartText = tr("NFT"),
        topEndText = "#${gift.number}",
        onClick = onClick,
    )
}

/** Скелетон карточки на время загрузки каталога или лотов. */
@Composable
fun GiftSkeletonCard(modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.78f)
            .clip(RoundedCornerShape(22.dp))
            .background(base)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .padding(top = 12.dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .fillMaxWidth(0.72f)
                .height(9.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Box(
            Modifier
                .fillMaxWidth(0.46f)
                .height(9.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
    }
}

/** Пустое состояние списка с необязательным действием. */
@Composable
fun GiftEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Компактный бейдж на карточке: иконка + подпись или только подпись. */
@Composable
private fun GiftCardBadge(
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    text: String? = null,
    accent: Boolean = false,
) {
    if (icon == null && text.isNullOrBlank()) return
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (accent) Color(0xFF6E4DC2).copy(alpha = 0.76f) else Color.Black.copy(alpha = 0.34f),
        contentColor = Color.White,
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Color(0xFFFFD76A),
                    modifier = Modifier.size(9.dp),
                )
                if (!text.isNullOrBlank()) Spacer(Modifier.width(3.dp))
            }
            if (!text.isNullOrBlank()) {
                Text(
                    text,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Общая загрузка для нижних панелей подарков. */
@Composable
fun GiftLoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(30.dp))
    }
}
