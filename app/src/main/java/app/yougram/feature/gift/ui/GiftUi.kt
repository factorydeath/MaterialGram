@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.yougram.feature.gift.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.FilledTonalButton
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.LocalOpenLink
import app.yougram.core.ui.component.OutlinedButton
import app.yougram.core.ui.component.TextButton
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.feature.chat.data.ChatItem
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.data.StickerItem
import app.yougram.feature.gift.data.AuctionInfoUi
import app.yougram.feature.gift.data.CollectibleDetails
import app.yougram.feature.gift.data.GiftCatalogEntry
import app.yougram.feature.gift.data.GiftRepository
import app.yougram.feature.gift.data.ProfileGiftUi
import app.yougram.feature.gift.data.ResaleFilterOption
import app.yougram.feature.gift.data.ResaleGiftItem
import app.yougram.feature.gift.data.UpgradedAttributeUi
import app.yougram.feature.gift.data.ResalePage
import app.yougram.feature.gift.data.ResaleSort
import app.yougram.feature.gift.data.UpgradedGiftDetails
import app.yougram.feature.gift.data.UpgradedGiftValueUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

internal fun tdRgbColor(rgb: Int, fallback: Color): Color =
    if (rgb == 0) fallback else Color(0xFF000000L or (rgb.toLong() and 0xFFFFFFL))

internal fun copyClip(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("text", text))
    Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
}

/** Отрисовка стикера подарка (TGS / WebM / статичный WebP) с запасным эмодзи. */
@Composable
fun GiftStickerPreview(
    sticker: StickerItem,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(sticker.fileId) { download(sticker.fileId, 16) }
    LaunchedEffect(sticker.thumbFileId) { sticker.thumbFileId?.let { download(it, 16) } }
    val full by remember(sticker.fileId) { fileState(sticker.fileId) }.collectAsState(FileState())
    val thumb by remember(sticker.thumbFileId) {
        sticker.thumbFileId?.let(fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    val stillPath = if (sticker.format == StickerFmt.STATIC) (full.path ?: thumb.path) else thumb.path
    val still = rememberFileBitmap(stillPath, 192)
    val animated = rememberDeviceTier() != DeviceTier.Low
    val path = full.path
    val showTgs = path != null && sticker.format == StickerFmt.TGS && (animated || still == null)
    val showWebm = path != null && sticker.format == StickerFmt.WEBM && animated
    Box(modifier, contentAlignment = Alignment.Center) {
        if (still != null && !showTgs && !showWebm) {
            Image(still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else if (!showTgs && !showWebm && sticker.emoji.isNotEmpty()) {
            Text(sticker.emoji, fontSize = 36.sp)
        }
        if (showTgs) {
            app.yougram.feature.chat.ui.TgsSticker(path, Modifier.fillMaxSize(), animate = animated)
        } else if (showWebm) {
            app.yougram.feature.chat.ui.LoopingVideo(path, Modifier.fillMaxSize(), crop = false)
        }
    }
}

/** Мини-карточка подарка в сетке профиля: градиент из TDLib, стикер и номер/цена, как в ленте подарков. */
@Composable
fun ProfileGiftGridCard(
    gift: ProfileGiftUi,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val hasBackdrop = gift.backdropCenter != 0 || gift.backdropEdge != 0
    val center = tdRgbColor(gift.backdropCenter, Color(0xFF3A3A44))
    val edge = tdRgbColor(gift.backdropEdge, Color(0xFF1B1B22))
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clip(shape)
            .background(if (hasBackdrop) Brush.radialGradient(listOf(center, edge)) else Brush.linearGradient(listOf(center, edge)))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
    ) {
        // Верхний блик и нижний скрим: карточка выглядит объёмной, а подписи читаются на любом фоне.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(64.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(58.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f)))),
        )
        GiftStickerPreview(
            gift.sticker,
            fileState,
            download,
            Modifier.align(Alignment.TopCenter).padding(top = 20.dp).size(66.dp),
        )
        if (gift.isUpgraded) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.32f),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Diamond,
                        contentDescription = null,
                        tint = Color(0xFFFFD76A),
                        modifier = Modifier.size(10.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("NFT", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (gift.isPinned) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.32f),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(20.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = tr("Закреплён"),
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        val badge = when {
            gift.isUpgraded && gift.number > 0 -> "#${gift.number}"
            gift.starCount > 0L -> "${gift.starCount}"
            else -> ""
        }
        if (badge.isNotEmpty()) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.34f),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 6.dp).padding(bottom = 7.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!gift.isUpgraded) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFD76A),
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Полноценная карточка подарка / коллекционного NFT:
 * характеристики, редкость, рыночная оценка, продажа на маркете, передача, апгрейд и ношение как статус.
 */
@Composable
fun GiftDetailsFullDialog(
    profileGift: ProfileGiftUi? = null,
    standaloneUpgraded: UpgradedGiftDetails? = null,
    canManage: Boolean = false,
    pinnedIds: List<String> = emptyList(),
    giftRepository: GiftRepository,
    chatRepository: ChatRepository,
    onMutated: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val openLink = LocalOpenLink.current
    val scope = rememberCoroutineScope()
    val up = profileGift?.upgraded ?: standaloneUpgraded
    val scheme = MaterialTheme.colorScheme
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    var busy by remember { mutableStateOf(false) }
    var valueInfo by remember(up?.slug) { mutableStateOf<UpgradedGiftValueUi?>(null) }
    var showSellResaleDialog by remember { mutableStateOf(false) }
    var showTransferPicker by remember { mutableStateOf(false) }
    var showBuyTargetPicker by remember { mutableStateOf(false) }
    var showUpgradeConfirm by remember { mutableStateOf(false) }
    var keepOriginalOnUpgrade by remember { mutableStateOf(true) }

    LaunchedEffect(up?.slug) {
        val slug = up?.slug.orEmpty()
        if (slug.isNotBlank()) {
            valueInfo = giftRepository.upgradedGiftValue(slug)
        }
    }

    fun runAction(successToast: String, closeAfter: Boolean = false, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            runCatching { block() }
                .onSuccess {
                    Toast.makeText(context, successToast, Toast.LENGTH_SHORT).show()
                    onMutated()
                    if (closeAfter) onDismiss()
                }
                .onFailure { e ->
                    Toast.makeText(context, e.message ?: tr("Не удалось выполнить действие"), Toast.LENGTH_LONG).show()
                }
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                when {
                    up != null -> "${up.title} #${up.number}"
                    profileGift != null && profileGift.number > 0 -> "${profileGift.title} #${profileGift.number}"
                    profileGift != null -> profileGift.title
                    else -> tr("Подарок")
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val center = tdRgbColor(up?.backdrop?.centerColor ?: 0, scheme.primaryContainer)
                val edge = tdRgbColor(up?.backdrop?.edgeColor ?: 0, scheme.surfaceContainerHigh)
                val bannerText = tdRgbColor(up?.backdrop?.textColor ?: 0, if (up != null) Color.White else scheme.onSurface)

                val heroShape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(
                            if (up != null) Brush.radialGradient(listOf(center, edge))
                            else Brush.verticalGradient(listOf(scheme.surfaceContainerHigh, scheme.surfaceContainer)),
                        )
                        .border(1.dp, Color.White.copy(alpha = if (up != null) 0.16f else 0f), heroShape),
                ) {
                    if (up != null) {
                        // Блик сверху и затемнение снизу — как у карточек подарков в профиле.
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(74.dp)
                                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent))),
                        )
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(86.dp)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.30f)))),
                        )
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        val sticker = up?.model?.sticker ?: profileGift?.sticker
                        if (sticker != null) {
                            GiftStickerPreview(
                                sticker = sticker,
                                fileState = chatRepository::fileState,
                                download = chatRepository::download,
                                modifier = Modifier.size(112.dp),
                            )
                        }
                        if (up != null) {
                            Text(
                                "${up.title} #${up.number}" + if (up.maxUpgraded > 0) " / ${up.maxUpgraded}" else if (up.totalUpgraded > 0) " (${up.totalUpgraded})" else "",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = bannerText,
                                textAlign = TextAlign.Center,
                            )
                            FlowRow(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    onClick = { copyClip(context, "#${up.number}") },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.28f),
                                    contentColor = Color.White,
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Filled.Diamond,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD76A),
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("#${up.number}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = tr("Копировать номер"),
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                                if (up.slug.isNotBlank()) {
                                    Surface(
                                        onClick = { copyClip(context, "https://t.me/nft/${up.slug}") },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.28f),
                                        contentColor = Color.White,
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("t.me/nft/${up.slug}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.Filled.ContentCopy,
                                                contentDescription = tr("Копировать ссылку"),
                                                tint = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            FlowRow(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                UpgradedAttributeChip(tr("Модель"), up.model)
                                UpgradedAttributeChip(tr("Узор"), up.symbol)
                                UpgradedAttributeChip(tr("Фон"), up.backdrop)
                            }
                        }
                    }
                }

                // Базовые сведения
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
                            up.resaleStars?.let { add(tr("Цена на маркете") to "⭐ $it") }
                            up.resaleTonCents?.let {
                                add(tr("Цена (TON)") to String.format(Locale.US, "%.2f TON", it / 100.0))
                            }
                            valueInfo?.let { v ->
                                if (v.minimumPrice > 0L) add(tr("Мин. цена маркета") to "⭐ ${v.minimumPrice}")
                                if (v.averageSalePrice > 0L) add(tr("Средняя продажа") to "⭐ ${v.averageSalePrice}")
                                val listed = v.telegramListedCount + v.fragmentListedCount
                                if (listed > 0) add(tr("На продаже") to "$listed шт.")
                            }
                            up.giftAddress?.let { add(tr("TON-адрес") to "${it.take(8)}…${it.takeLast(6)}") }
                        },
                        copyable = buildMap { up.giftAddress?.let { put(tr("TON-адрес"), it) } },
                        onCopy = { copyClip(context, it) },
                    )
                } else if (profileGift != null) {
                    AttributeTable(
                        rows = buildList {
                            sender?.let { add(tr("Отправитель") to it) }
                            if (profileGift.starCount > 0L) add(tr("Стоимость") to "⭐ ${profileGift.starCount}")
                            if (profileGift.sellStarCount > 0L) add(tr("Обмен на звёзды") to "⭐ ${profileGift.sellStarCount}")
                            if (profileGift.date > 0) add(tr("Дата") to fmt.format(Date(profileGift.date * 1000L)))
                        },
                    )
                }

                val note = profileGift?.text.orEmpty().ifBlank { up?.originalText.orEmpty() }
                if (note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                // Покупка NFT с маркета, если выставлен на продажу
                if (up != null && (up.resaleStars != null || up.resaleTonCents != null) && !canManage) {
                    val priceLabel = if (up.resaleStars != null && !up.toncoinOnly) {
                        "⭐ ${up.resaleStars}"
                    } else {
                        String.format(Locale.US, "%.2f TON", (up.resaleTonCents ?: 0L) / 100.0)
                    }
                    Button(
                        onClick = {
                            if (up.toncoinOnly && up.resaleStars == null) {
                                openLink("https://fragment.com/gift/${up.slug}")
                            } else {
                                showBuyTargetPicker = true
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Storefront, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (up.toncoinOnly && up.resaleStars == null) tr("Купить на Fragment ({0})", priceLabel) else tr("Купить с маркета · {0}", priceLabel))
                    }
                }

                // Действия владельца подарка
                if (canManage && profileGift != null) {
                    HorizontalDivider()
                    Text(tr("Управление подарком"), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (up != null) {
                            FilledTonalButton(
                                onClick = { runAction(tr("Установлен как эмодзи-статус")) { giftRepository.wearAsEmojiStatus(up) } },
                                enabled = !busy,
                            ) {
                                Icon(Icons.Filled.Face, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("В статус"))
                            }
                            if (up.colorsId != 0L) {
                                FilledTonalButton(
                                    onClick = { runAction(tr("Цвета профиля обновлены")) { giftRepository.wearProfileColors(up.colorsId) } },
                                    enabled = !busy,
                                ) {
                                    Icon(Icons.Filled.Palette, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Цвета"))
                                }
                            }
                            if (profileGift.canBeTransferred) {
                                FilledTonalButton(
                                    onClick = { showTransferPicker = true },
                                    enabled = !busy,
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Передать"))
                                }
                            }
                            val onSale = up.resaleStars != null || up.resaleTonCents != null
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
                                Icon(Icons.Filled.Sell, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (onSale) tr("Снять с продажи") else tr("На маркет"))
                            }
                        } else {
                            if (profileGift.canBeUpgraded) {
                                Button(
                                    onClick = { showUpgradeConfirm = true },
                                    enabled = !busy,
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (profileGift.upgradeStarCount > 0L) tr("Улучшить до NFT · ⭐ {0}", profileGift.upgradeStarCount)
                                        else tr("Улучшить до NFT (бесплатно)"),
                                    )
                                }
                            }
                            if (profileGift.sellStarCount > 0L) {
                                OutlinedButton(
                                    onClick = {
                                        runAction(tr("Подарок обменян на ⭐ {0}", profileGift.sellStarCount), closeAfter = true) {
                                            giftRepository.sellGift(profileGift.receivedGiftId)
                                        }
                                    },
                                    enabled = !busy,
                                ) {
                                    Icon(Icons.Filled.Star, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Обменять · ⭐ {0}", profileGift.sellStarCount))
                                }
                            }
                        }

                        val isPinned = profileGift.isPinned || profileGift.receivedGiftId in pinnedIds
                        OutlinedButton(
                            onClick = {
                                val nextPinned = if (isPinned) pinnedIds - profileGift.receivedGiftId else (listOf(profileGift.receivedGiftId) + pinnedIds).take(6)
                                runAction(if (isPinned) tr("Откреплено") else tr("Закреплено в профиле")) {
                                    val meChat = chatRepository.loadProfile().id
                                    giftRepository.setPinned(meChat, nextPinned)
                                }
                            },
                            enabled = !busy,
                        ) {
                            Icon(Icons.Filled.PushPin, null, Modifier.size(16.dp))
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
                            Icon(if (profileGift.isSaved) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (profileGift.isSaved) tr("Скрыть") else tr("Показать"))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (up != null && up.slug.isNotBlank()) {
                TextButton(onClick = { openLink("https://fragment.com/gift/${up.slug}") }) {
                    Text("Fragment")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!busy) onDismiss() }) { Text("Закрыть") }
        },
    )

    if (showUpgradeConfirm && profileGift != null) {
        AlertDialog(
            onDismissRequest = { showUpgradeConfirm = false },
            title = { Text("Улучшить подарок до NFT") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (profileGift.upgradeStarCount > 0L)
                            tr("Улучшение превратит подарок в уникальный коллекционный NFT с моделью, узором и фоном. Стоимость: ⭐ {0}.", profileGift.upgradeStarCount)
                        else
                            tr("Подарок будет преобразован в уникальный коллекционный NFT со случайной моделью, узором и фоном."),
                    )
                    Row(Modifier.fillMaxWidth().clickable { keepOriginalOnUpgrade = !keepOriginalOnUpgrade }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = keepOriginalOnUpgrade, onCheckedChange = { keepOriginalOnUpgrade = it })
                        Text("Сохранить подпись и автора", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showUpgradeConfirm = false
                    runAction(tr("Подарок улучшен до коллекционного NFT!"), closeAfter = true) {
                        giftRepository.upgradeGift(profileGift.receivedGiftId, keepOriginalOnUpgrade, profileGift.upgradeStarCount)
                    }
                }) { Text("Улучшить") }
            },
            dismissButton = { TextButton(onClick = { showUpgradeConfirm = false }) { Text("Отмена") } },
        )
    }

    if (showSellResaleDialog && profileGift != null) {
        var starsText by remember { mutableStateOf((up?.resaleStars ?: 250L).toString()) }
        AlertDialog(
            onDismissRequest = { showSellResaleDialog = false },
            title = { Text("Выставить на маркет") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Укажите цену продажи в Telegram Stars. После продажи вы получите звёзды за вычетом комиссии Telegram.")
                    OutlinedTextField(
                        value = starsText,
                        onValueChange = { starsText = it.filter(Char::isDigit) },
                        label = { Text("Цена в ⭐") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                val price = starsText.toLongOrNull() ?: 0L
                Button(
                    enabled = price > 0L,
                    onClick = {
                        showSellResaleDialog = false
                        runAction(tr("Выставлено на маркет за ⭐ {0}", price)) {
                            giftRepository.setResalePrice(profileGift.receivedGiftId, price)
                        }
                    },
                ) { Text("Выставить") }
            },
            dismissButton = { TextButton(onClick = { showSellResaleDialog = false }) { Text("Отмена") } },
        )
    }

    if (showTransferPicker && profileGift != null) {
        RecipientPickerDialog(
            title = tr("Кому передать NFT"),
            subtitle = if (profileGift.transferStarCount > 0L) tr("Комиссия передачи: ⭐ {0}", profileGift.transferStarCount) else tr("Выберите получателя или канал"),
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

    if (showBuyTargetPicker && up != null) {
        RecipientPickerDialog(
            title = tr("Купить NFT · ⭐ {0}", up.resaleStars ?: 0L),
            subtitle = tr("Кому отправить купленный с маркета подарок?"),
            chatRepository = chatRepository,
            includeSelf = true,
            onPickChat = { targetChatId ->
                showBuyTargetPicker = false
                runAction(tr("NFT успешно куплен с маркета!"), closeAfter = true) {
                    giftRepository.buyResoldGift(up.slug, targetChatId, up.resaleStars, up.resaleTonCents)
                }
            },
            onDismiss = { showBuyTargetPicker = false },
        )
    }
}

/** Компактная плашка атрибута NFT-подарка: модель, узор или фон с редкостью. */
@Composable
private fun UpgradedAttributeChip(label: String, attribute: UpgradedAttributeUi) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.26f),
        contentColor = Color.White,
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
private fun AttributeTable(
    rows: List<Pair<String, String>>,
    /** Значения, которые можно скопировать по нажатию: подпись строки → полный текст. */
    copyable: Map<String, String> = emptyMap(),
    onCopy: ((String) -> Unit)? = null,
) {
    if (rows.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEachIndexed { idx, (k, v) ->
                val copyValue = copyable[k]?.takeIf { onCopy != null }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (copyValue != null) Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCopy?.invoke(copyValue) }
                            else Modifier,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(k, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                        Text(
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

/** Выбор пользователя или канала для передачи/покупки подарка. */
@Composable
fun RecipientPickerDialog(
    title: String,
    subtitle: String,
    chatRepository: ChatRepository,
    includeSelf: Boolean = true,
    onPickChat: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var chats by remember { mutableStateOf<List<ChatItem>>(emptyList()) }
    var selfId by remember { mutableStateOf<Long?>(null) }
    var selfName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val prof = runCatching { chatRepository.loadProfile() }.getOrNull()
        selfId = prof?.id
        selfName = prof?.name
        chats = chatRepository.chats.value
    }

    val shown = remember(chats, query) {
        chats.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }.take(40)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Поиск чата или канала…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    val me = selfId
                    if (includeSelf && me != null && query.isBlank()) {
                        item(key = "self") {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPickChat(me) }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(tr("Себе ({0})", selfName.orEmpty()), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Сохранить подарок в свой профиль", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    items(shown, key = { it.id }) { c ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPickChat(c.id) }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FileAvatar(title = c.title, fileId = c.avatarFileId, fileState = chatRepository::fileState, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(c.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/**
 * Полноценный маркет подарков Telegram:
 *   1. Каталог всех подарков (покупка / аукцион / переход к лотам)
 *   2. Маркет перепродаж NFT: фильтры по модели, узору и фону, сортировка по цене/номеру, покупка за ⭐!
 */
@Composable
fun GiftMarketplaceSheet(
    giftRepository: GiftRepository,
    chatRepository: ChatRepository,
    defaultRecipientChatId: Long? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val balance by giftRepository.starBalance.collectAsState()
    var catalog by remember { mutableStateOf<List<GiftCatalogEntry>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }
    var onlyWithResale by remember { mutableStateOf(true) }

    var activeCollection by remember { mutableStateOf<GiftCatalogEntry?>(null) }
    var resaleSort by remember { mutableStateOf(ResaleSort.LowestPrice) }
    var starsOnly by remember { mutableStateOf(true) }
    var modelFilter by remember { mutableStateOf<ResaleFilterOption?>(null) }
    var symbolFilter by remember { mutableStateOf<ResaleFilterOption?>(null) }
    var backdropFilter by remember { mutableStateOf<ResaleFilterOption?>(null) }
    var resalePage by remember { mutableStateOf<ResalePage?>(null) }
    var resaleLoading by remember { mutableStateOf(false) }

    var inspectLot by remember { mutableStateOf<UpgradedGiftDetails?>(null) }
    var auctionEntry by remember { mutableStateOf<GiftCatalogEntry?>(null) }
    var auctionInfo by remember { mutableStateOf<AuctionInfoUi?>(null) }
    var sendRegular by remember { mutableStateOf<GiftCatalogEntry?>(null) }

    LaunchedEffect(Unit) {
        runCatching { giftRepository.refreshStarBalance() }
        catalogLoading = true
        catalog = runCatching { giftRepository.catalog() }.getOrDefault(emptyList())
        catalogLoading = false
    }

    fun reloadResale(col: GiftCatalogEntry, append: Boolean = false) {
        scope.launch {
            resaleLoading = true
            val offset = if (append) resalePage?.nextOffset.orEmpty() else ""
            runCatching {
                giftRepository.searchResale(
                    giftId = col.id,
                    sort = resaleSort,
                    forStarsOnly = starsOnly,
                    modelStickerId = modelFilter?.idLong?.takeIf { it != 0L },
                    symbolStickerId = symbolFilter?.idLong?.takeIf { it != 0L },
                    backdropId = backdropFilter?.idInt?.takeIf { it != 0 },
                    offset = offset,
                )
            }.onSuccess { page ->
                resalePage = if (append && resalePage != null) {
                    page.copy(items = (resalePage!!.items + page.items).distinctBy { it.key })
                } else page
            }.onFailure { e ->
                Toast.makeText(context, e.message ?: tr("Не удалось загрузить лоты маркета"), Toast.LENGTH_SHORT).show()
            }
            resaleLoading = false
        }
    }

    LaunchedEffect(activeCollection?.id, resaleSort, starsOnly, modelFilter, symbolFilter, backdropFilter) {
        activeCollection?.let { reloadResale(it, append = false) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 420.dp, max = 680.dp).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (activeCollection != null) {
                    IconButton(onClick = {
                        activeCollection = null
                        resalePage = null
                        modelFilter = null
                        symbolFilter = null
                        backdropFilter = null
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                    }
                } else {
                    Icon(Icons.Filled.Storefront, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        activeCollection?.title?.ifBlank { tr("Маркет NFT") } ?: tr("Маркет подарков и NFT"),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (balance != null) tr("Ваш баланс: ⭐ {0}", balance!!) else tr("Загрузка баланса…"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = tr("Закрыть")) }
            }

            Spacer(Modifier.height(8.dp))

            val col = activeCollection
            if (col == null) {
                // Список коллекций на маркете + каталог
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(18.dp)) },
                        placeholder = { Text("Поиск коллекции…") },
                    )
                    FilterChip(
                        selected = onlyWithResale,
                        onClick = { onlyWithResale = !onlyWithResale },
                        label = { Text("Маркет") },
                    )
                }
                Spacer(Modifier.height(8.dp))

                val shown = remember(catalog, search, onlyWithResale) {
                    catalog.filter { item ->
                        val matchesQ = search.isBlank() || item.title.contains(search, ignoreCase = true)
                        val matchesMode = !onlyWithResale || item.resaleCount > 0 || item.auctionId != null
                        matchesQ && matchesMode
                    }.sortedWith(compareByDescending<GiftCatalogEntry> { it.resaleCount }.thenBy { it.starCount })
                }

                when {
                    catalogLoading -> Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(32.dp))
                    }
                    shown.isEmpty() -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                        ) {
                            items(shown, key = { it.id }) { item ->
                                val shape = RoundedCornerShape(20.dp)
                                val center = tdRgbColor(item.bgCenterColor, Color(0xFF3A3A44))
                                val edge = tdRgbColor(item.bgEdgeColor, Color(0xFF1B1B22))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.82f)
                                        .clip(shape)
                                        .background(Brush.radialGradient(listOf(center, edge)))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                            when {
                                                item.resaleCount > 0 -> activeCollection = item
                                                item.auctionId != null -> {
                                                    auctionEntry = item
                                                    scope.launch {
                                                        auctionInfo = runCatching { giftRepository.auctionState(item.auctionId) }.getOrNull()
                                                    }
                                                }
                                                else -> sendRegular = item
                                            }
                                        },
                                ) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .height(58.dp)
                                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent))),
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(72.dp)
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)))),
                                    )
                                    GiftStickerPreview(
                                        item.sticker,
                                        chatRepository::fileState,
                                        chatRepository::download,
                                        Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(58.dp),
                                    )
                                    if (item.auctionId != null || item.resaleCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.32f),
                                            contentColor = Color.White,
                                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    if (item.auctionId != null) Icons.Filled.Gavel else Icons.Filled.Storefront,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFD76A),
                                                    modifier = Modifier.size(9.dp),
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    if (item.auctionId != null) "Аукцион" else "${item.resaleCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp,
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                    }
                                    Column(
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp)
                                            .padding(bottom = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            item.title.ifBlank { "Подарок" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.34f),
                                            contentColor = Color.White,
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (item.auctionId != null) {
                                                    Text(
                                                        "Аукцион",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White,
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Filled.Star,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFFD76A),
                                                        modifier = Modifier.size(10.dp),
                                                    )
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(
                                                        if (item.resaleCount > 0) "от ${item.minResaleStarCount}" else "${item.starCount}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Внутренняя витрина перепродажи NFT выбранной коллекции
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ResaleSort.entries.forEach { s ->
                        FilterChip(
                            selected = resaleSort == s,
                            onClick = { resaleSort = s },
                            label = { Text(s.label) },
                        )
                    }
                    FilterChip(
                        selected = starsOnly,
                        onClick = { starsOnly = !starsOnly },
                        label = { Text("Только ⭐") },
                    )
                    resalePage?.let { page ->
                        AttributeDropdownChip("Модель", modelFilter, page.models) { modelFilter = it }
                        AttributeDropdownChip("Узор", symbolFilter, page.symbols) { symbolFilter = it }
                        AttributeDropdownChip("Фон", backdropFilter, page.backdrops) { backdropFilter = it }
                    }
                }

                Spacer(Modifier.height(8.dp))
                val page = resalePage
                when {
                    resaleLoading && page == null -> Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(32.dp))
                    }
                    page == null || page.items.isEmpty() -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("Лоты по выбранным фильтрам не найдены", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                        ) {
                            items(page.items, key = { it.key }) { lot ->
                                val u = lot.gift
                                val shape = RoundedCornerShape(20.dp)
                                val center = tdRgbColor(u.backdrop.centerColor, Color(0xFF3A3A44))
                                val edge = tdRgbColor(u.backdrop.edgeColor, Color(0xFF1B1B22))
                                val price = when {
                                    u.resaleStars != null && !u.toncoinOnly -> "⭐ ${u.resaleStars}"
                                    u.resaleTonCents != null -> String.format(Locale.US, "%.2f TON", u.resaleTonCents / 100.0)
                                    else -> ""
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.82f)
                                        .clip(shape)
                                        .background(Brush.radialGradient(listOf(center, edge)))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) { inspectLot = u },
                                ) {
                                    // Блик и скрим — та же схема, что у карточек подарков профиля и каталога.
                                    Box(
                                        Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .height(58.dp)
                                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent))),
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f)))),
                                    )
                                    (u.model.sticker)?.let {
                                        GiftStickerPreview(
                                            it,
                                            chatRepository::fileState,
                                            chatRepository::download,
                                            Modifier.align(Alignment.TopCenter).padding(top = 16.dp).size(62.dp),
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.32f),
                                        contentColor = Color.White,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Filled.Diamond,
                                                contentDescription = null,
                                                tint = Color(0xFFFFD76A),
                                                modifier = Modifier.size(9.dp),
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                "#${u.number}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    if (price.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.34f),
                                            contentColor = Color.White,
                                            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 6.dp).padding(bottom = 7.dp),
                                        ) {
                                            Text(
                                                price,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            if (page.nextOffset.isNotEmpty()) {
                                item {
                                    TextButton(onClick = { reloadResale(col, append = true) }, enabled = !resaleLoading) {
                                        Text(if (resaleLoading) "…" else "Ещё")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectLot?.let { lot ->
        GiftDetailsFullDialog(
            standaloneUpgraded = lot,
            canManage = false,
            giftRepository = giftRepository,
            chatRepository = chatRepository,
            onMutated = { activeCollection?.let { reloadResale(it) } },
            onDismiss = { inspectLot = null },
        )
    }

    auctionEntry?.let { entry ->
        val info = auctionInfo
        var bidText by remember(info?.minBid) { mutableStateOf((info?.minBid ?: 100L).toString()) }
        AlertDialog(
            onDismissRequest = { auctionEntry = null },
            title = { Text(tr("Аукцион: {0}", entry.title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (info == null) {
                        LoadingIndicator(Modifier.size(28.dp))
                    } else if (info.active) {
                        Text(tr("Раунд {0} из {1} · осталось {2}", info.currentRound, info.totalRounds, info.leftItems))
                        Text(tr("Мин. ставка: ⭐ {0}", info.minBid), fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = bidText,
                            onValueChange = { bidText = it.filter(Char::isDigit) },
                            label = { Text("Ваша ставка (⭐)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    } else {
                        Text(tr("Аукцион завершён · средняя цена ⭐ {0}", info.minBid))
                    }
                }
            },
            confirmButton = {
                if (info?.active == true) {
                    Button(onClick = {
                        val stars = bidText.toLongOrNull() ?: return@Button
                        scope.launch {
                            runCatching {
                                giftRepository.placeAuctionBid(entry.id, stars, defaultRecipientChatId, "", false)
                            }.onSuccess {
                                Toast.makeText(context, tr("Ставка ⭐ {0} принята", stars), Toast.LENGTH_SHORT).show()
                                auctionEntry = null
                            }.onFailure {
                                Toast.makeText(context, it.message ?: tr("Ошибка ставки"), Toast.LENGTH_LONG).show()
                            }
                        }
                    }) { Text("Сделать ставку") }
                }
            },
            dismissButton = { TextButton(onClick = { auctionEntry = null }) { Text("Закрыть") } },
        )
    }

    sendRegular?.let { item ->
        RecipientPickerDialog(
            title = tr("Отправить подарок · ⭐ {0}", item.starCount),
            subtitle = item.title.ifBlank { tr("Выберите получателя") },
            chatRepository = chatRepository,
            includeSelf = true,
            onPickChat = { chatId ->
                sendRegular = null
                scope.launch {
                    runCatching { chatRepository.sendGift(chatId, item.id) }
                        .onSuccess { Toast.makeText(context, tr("Подарок отправлен!"), Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, it.message ?: tr("Не удалось отправить"), Toast.LENGTH_LONG).show() }
                }
            },
            onDismiss = { sendRegular = null },
        )
    }
}

@Composable
private fun AttributeDropdownChip(
    label: String,
    selected: ResaleFilterOption?,
    options: List<ResaleFilterOption>,
    onSelect: (ResaleFilterOption?) -> Unit,
) {
    if (options.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { open = true },
            label = { Text(selected?.name ?: label, maxLines = 1) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Все ($label)") },
                onClick = { open = false; onSelect(null) },
            )
            options.take(30).forEach { opt ->
                DropdownMenuItem(
                    text = { Text("${opt.name} (${opt.totalCount})") },
                    onClick = { open = false; onSelect(opt) },
                )
            }
        }
    }
}

/** Диалог коллекционного объекта Fragment: `+888` номер или `@username`. */
@Composable
fun CollectibleInfoDialog(
    details: CollectibleDetails?,
    loading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val openLink = LocalOpenLink.current
    val fmt = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    details?.isAnonymousNumber == true -> tr("Анонимный номер")
                    details != null -> tr("Коллекционный username")
                    else -> tr("Коллекционный актив")
                },
            )
        },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(28.dp))
                    }
                    error != null -> Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    details != null -> {
                        val isPhone = details.isAnonymousNumber
                        val start = if (isPhone) Color(0xFFFFCE54) else Color(0xFF9B8CFF)
                        val end = if (isPhone) Color(0xFFFF9F1C) else Color(0xFF5B4BE0)
                        val ink = if (isPhone) Color(0xFF3A2A00) else Color.White
                        val heroShape = RoundedCornerShape(20.dp)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(heroShape)
                                .background(Brush.linearGradient(listOf(start, end)))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), heroShape),
                        ) {
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.Transparent))),
                            )
                            Icon(
                                if (isPhone) Icons.Filled.Phone else Icons.Filled.Diamond,
                                contentDescription = null,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 2.dp).size(96.dp),
                                tint = ink.copy(alpha = 0.16f),
                            )
                            Column(Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (isPhone) Icons.Filled.Phone else Icons.Filled.Diamond,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ink.copy(alpha = 0.8f),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isPhone) tr("Анонимный номер Telegram") else tr("Коллекционное имя Fragment"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ink.copy(alpha = 0.78f),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    details.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                details.countryOrSource?.let {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.20f),
                                        contentColor = ink,
                                    ) {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                        AttributeTable(
                            rows = buildList {
                                add(tr("Актив") to details.title)
                                details.countryOrSource?.let { add(tr("Источник") to it) }
                                if (details.purchaseDate > 0) {
                                    add(tr("Приобретён") to fmt.format(Date(details.purchaseDate * 1000L)))
                                }
                                if (details.cryptocurrencyAmount > 0L && details.cryptocurrency.isNotBlank()) {
                                    add(tr("Стоимость") to String.format(Locale.US, "%.2f %s", details.cryptocurrencyAmount / 1e9, details.cryptocurrency))
                                }
                                if (details.amount > 0L && details.currency.isNotBlank()) {
                                    add(tr("Эквивалент") to String.format(Locale.US, "%.2f %s", details.amount / 100.0, details.currency))
                                }
                            },
                            copyable = mapOf(tr("Актив") to details.title),
                            onCopy = { copyClip(context, it) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (details != null && details.fragmentUrl.isNotBlank()) {
                TextButton(onClick = { openLink(details.fragmentUrl) }) {
                    Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Fragment")
                }
            }
        },
        dismissButton = {
            Row {
                if (details != null) {
                    TextButton(onClick = { copyClip(context, details.title) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Копировать")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        },
    )
}

/** Управление именами пользователя: базовый `@username` + коллекционные Fragment-имена (вкл/выкл и порядок). */
@Composable
fun ManageUsernamesDialog(
    active: List<String>,
    disabled: List<String>,
    collectible: List<String>,
    editable: String?,
    onToggle: (username: String, enable: Boolean) -> Unit,
    onMoveUp: (username: String) -> Unit,
    onCollectibleInfo: (String) -> Unit,
    onEditPrimary: () -> Unit,
    onDismiss: () -> Unit,
) {
    val allNames = remember(active, disabled, collectible) {
        (active + disabled + collectible).distinct()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Имена пользователя и NFT") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Включайте коллекционные имена с Fragment и поднимайте главное имя наверх списка.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                allNames.forEach { name ->
                    val isActive = name in active
                    val isCollectible = name in collectible
                    val canMoveUp = isActive && active.indexOf(name) > 0
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .let { if (isCollectible) it.clickable { onCollectibleInfo(name) } else it }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isCollectible) {
                                Icon(Icons.Filled.Diamond, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text("@$name", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                val tag = when {
                                    name == active.firstOrNull() -> tr("Основной")
                                    isCollectible -> tr("Коллекционный NFT · нажмите для сведений")
                                    name == editable -> tr("Редактируемый")
                                    else -> ""
                                }
                                if (tag.isNotBlank()) {
                                    Text(tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (canMoveUp) {
                                IconButton(onClick = { onMoveUp(name) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = tr("Выше"), modifier = Modifier.size(16.dp))
                                }
                            }
                            Switch(
                                checked = isActive,
                                onCheckedChange = { onToggle(name, it) },
                            )
                        }
                    }
                }
                OutlinedButton(onClick = onEditPrimary, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Edit, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Изменить базовый @username")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
    )
}
