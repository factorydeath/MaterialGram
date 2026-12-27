@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.materialgram.feature.gift.ui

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
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.FilledTonalButton
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.core.ui.component.OutlinedButton
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.chat.data.ChatItem
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.StickerFmt
import app.materialgram.feature.chat.data.StickerItem
import app.materialgram.feature.gift.data.AuctionInfoUi
import app.materialgram.feature.gift.data.CollectibleDetails
import app.materialgram.feature.gift.data.GiftCatalogEntry
import app.materialgram.feature.gift.data.GiftRepository
import app.materialgram.feature.gift.data.ProfileGiftUi
import app.materialgram.feature.gift.data.ResaleFilterOption
import app.materialgram.feature.gift.data.ResaleGiftItem
import app.materialgram.feature.gift.data.UpgradedAttributeUi
import app.materialgram.feature.gift.data.ResalePage
import app.materialgram.feature.gift.data.ResaleSort
import app.materialgram.feature.gift.data.UpgradedGiftDetails
import app.materialgram.feature.gift.data.UpgradedGiftValueUi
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
    animate: Boolean = true,
) {
    LaunchedEffect(sticker.fileId) {
        if (sticker.fileId > 0) download(sticker.fileId, 16)
    }
    LaunchedEffect(sticker.thumbFileId) {
        sticker.thumbFileId?.takeIf { it > 0 }?.let { download(it, 16) }
    }
    val full by remember(sticker.fileId) { fileState(sticker.fileId) }.collectAsState(FileState())
    val thumb by remember(sticker.thumbFileId) {
        sticker.thumbFileId?.let(fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    val stillPath = if (sticker.format == StickerFmt.STATIC) (full.path ?: thumb.path) else thumb.path
    val still = rememberFileBitmap(stillPath, 192)
    val animated = animate && rememberDeviceTier() == DeviceTier.High
    val path = full.path
    val showTgs = path != null && sticker.format == StickerFmt.TGS && (animated || still == null)
    val showWebm = path != null && sticker.format == StickerFmt.WEBM && animated
    Box(modifier, contentAlignment = Alignment.Center) {
        // Превью/эмодзи рисуем и под TGS: если битый Lottie-файл не отрисуется,
        // пользователь увидит запасную картинку, а не пустое место.
        if (still != null && !showWebm) {
            Image(still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else if (!showWebm && sticker.emoji.isNotEmpty()) {
            Text(sticker.emoji, fontSize = 36.sp)
        }
        if (showTgs) {
            app.materialgram.feature.chat.ui.TgsSticker(path, Modifier.fillMaxSize(), animate = animated)
        } else if (showWebm) {
            app.materialgram.feature.chat.ui.LoopingVideo(path, Modifier.fillMaxSize(), crop = false)
        }
    }
}

/** Карточка подарка в сетке профиля: единый стиль с каталогом, номер NFT и закрепление. */
@Composable
fun ProfileGiftGridCard(
    gift: ProfileGiftUi,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val hasBackdrop = gift.backdropCenter != 0 || gift.backdropEdge != 0
    val center = tdRgbColor(gift.backdropCenter, Color(0xFF3A3A44))
    val edge = tdRgbColor(gift.backdropEdge, Color(0xFF1B1B22))
    GiftTile(
        center = center,
        edge = edge,
        sticker = gift.sticker,
        title = gift.title.ifBlank { tr("Подарок") },
        fileState = fileState,
        download = download,
        modifier = modifier,
        subtitle = gift.upgraded?.model?.name?.takeIf { it.isNotBlank() } ?: gift.senderName,
        priceLabel = when {
            gift.isUpgraded && gift.number > 0 -> "#${gift.number}"
            gift.starCount > 0L -> formatStars(gift.starCount)
            else -> null
        },
        priceIsStars = !gift.isUpgraded || gift.number <= 0,
        radialBackdrop = hasBackdrop,
        topStartIcon = if (gift.isPinned) Icons.Filled.PushPin else null,
        topEndText = if (gift.isUpgraded) "NFT" else null,
        onClick = onClick,
    )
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
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    val me = selfId
                    if (includeSelf && me != null && query.isBlank()) {
                        item(key = "self", contentType = "self-chat") {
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
                    items(shown, key = { it.id }, contentType = { "chat" }) { c ->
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
                            IconButton(
                                onClick = { copyClip(context, details.title) },
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = tr("Копировать"),
                                    tint = ink.copy(alpha = 0.82f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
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
                Button(onClick = { openLink(details.fragmentUrl) }) {
                    Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fragment")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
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
                                IconButton(onClick = { onMoveUp(name) }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = tr("Выше"), modifier = Modifier.size(18.dp))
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
                    Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Изменить базовый @username")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
    )
}
