@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.gift.ui

import app.materialgram.core.ui.component.DialogActionButton
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.error.toUserError
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.component.OutlinedButton
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.gift.data.AuctionInfoUi
import app.materialgram.feature.gift.data.GiftCatalogEntry
import app.materialgram.feature.gift.data.GiftRepository
import app.materialgram.feature.gift.data.ResaleFilterOption
import app.materialgram.feature.gift.data.ResalePage
import app.materialgram.feature.gift.data.ResaleSort
import app.materialgram.feature.gift.data.UpgradedGiftDetails
import kotlinx.coroutines.launch
import app.materialgram.core.ui.error.UiErrorReporter

private enum class MarketFilter { All, Resale, Auction }

/**
 * Маркет подарков и NFT:
 *   1. Каталог всех коллекций с понятными карточками, остатками и состоянием «Распродано».
 *   2. Витрина перепродажи выбранной коллекции с фильтрами и сортировкой.
 *   3. Страница лота открывается внутри той же панели, без вложенных окон.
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
    var catalogError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf(false) }
    var catalogTick by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var marketFilter by remember { mutableStateOf(MarketFilter.All) }

    var activeCollection by remember { mutableStateOf<GiftCatalogEntry?>(null) }
    var resaleSort by remember { mutableStateOf(ResaleSort.LowestPrice) }
    var starsOnly by remember { mutableStateOf(false) }
    var modelFilter by remember { mutableStateOf<ResaleFilterOption?>(null) }
    var symbolFilter by remember { mutableStateOf<ResaleFilterOption?>(null) }
    var backdropFilter by remember { mutableStateOf<ResaleFilterOption?>(null) }
    var resalePage by remember { mutableStateOf<ResalePage?>(null) }
    var resaleLoading by remember { mutableStateOf(false) }
    var resaleError by remember { mutableStateOf<String?>(null) }
    var resaleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    var inspectLot by remember { mutableStateOf<UpgradedGiftDetails?>(null) }
    var detailsBusy by remember { mutableStateOf(false) }
    var auctionEntry by remember { mutableStateOf<GiftCatalogEntry?>(null) }
    var auctionInfo by remember { mutableStateOf<AuctionInfoUi?>(null) }
    var auctionError by remember { mutableStateOf<String?>(null) }
    var sendRegular by remember { mutableStateOf<GiftCatalogEntry?>(null) }

    LaunchedEffect(catalogTick) {
        catalogLoading = true
        catalogError = null
        runCatching { giftRepository.refreshStarBalance() }
            .onSuccess { balanceError = false }
            .onFailure { balanceError = true }
        runCatching { giftRepository.catalog() }
            .onSuccess {
                catalog = it
                catalogLoading = false
            }
            .onFailure {
                catalogError = it.toUserError(tr("Не удалось загрузить каталог подарков")).message
                catalogLoading = false
            }
    }

    fun reloadResale(col: GiftCatalogEntry, append: Boolean = false) {
        if (append && resaleJob?.isActive == true) return
        // Новый запрос (смена фильтров/сортировки) отменяет старый: иначе поздний ответ старого
        // запроса перезаписывал свежий список.
        resaleJob?.cancel()
        resaleJob = scope.launch {
            resaleLoading = true
            resaleError = null
            val offset = if (append) resalePage?.nextOffset.orEmpty() else ""
            try {
                val page = giftRepository.searchResale(
                    giftId = col.id,
                    sort = resaleSort,
                    forStarsOnly = starsOnly,
                    modelStickerId = modelFilter?.idLong?.takeIf { it != 0L },
                    symbolStickerId = symbolFilter?.idLong?.takeIf { it != 0L },
                    backdropId = backdropFilter?.idInt?.takeIf { it != 0 },
                    offset = offset,
                )
                val previous = resalePage
                // Ключи сетки обязаны быть уникальными — дубликаты в выдаче роняли LazyVerticalGrid.
                resalePage = if (append && previous != null) {
                    page.copy(items = (previous.items + page.items).distinctBy { it.key })
                } else {
                    page.copy(items = page.items.distinctBy { it.key })
                }
                resaleLoading = false
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                resaleError = e.toUserError(tr("Не удалось загрузить лоты маркета")).message
                resaleLoading = false
            }
        }
    }

    LaunchedEffect(activeCollection?.id, resaleSort, starsOnly, modelFilter, symbolFilter, backdropFilter) {
        activeCollection?.let { reloadResale(it, append = false) }
    }

    fun openCollection(item: GiftCatalogEntry) {
        activeCollection = item
        resalePage = null
        resaleError = null
        modelFilter = null
        symbolFilter = null
        backdropFilter = null
    }

    fun openAuction(item: GiftCatalogEntry) {
        auctionEntry = item
        auctionInfo = null
        auctionError = null
        scope.launch {
            try {
                auctionInfo = giftRepository.auctionState(item.auctionId.orEmpty())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Раньше ошибка молча превращалась в null — диалог навсегда оставался со спиннером.
                auctionError = e.toUserError(tr("Не удалось загрузить аукцион")).message
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!detailsBusy) onDismiss() },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        dragHandle = null,
    ) {
        val lot = inspectLot
        if (lot != null) {
            GiftDetailsContent(
                standaloneUpgraded = lot,
                canManage = false,
                giftRepository = giftRepository,
                chatRepository = chatRepository,
                onMutated = { activeCollection?.let { reloadResale(it) } },
                onClose = { inspectLot = null },
                busy = detailsBusy,
                onBusyChange = { detailsBusy = it },
                showBack = true,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(GiftSheetHeightFraction),
            )
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(GiftSheetHeightFraction)
                    .padding(horizontal = 16.dp),
            ) {
                val collection = activeCollection
                if (collection == null) {
                    MarketHeader(
                        title = tr("Подарки и NFT"),
                        subtitle = buildString {
                            when {
                                balance != null -> append(tr("⭐ {0}", formatStars(balance!!)))
                                balanceError -> append(tr("Баланс недоступен — проверьте соединение"))
                                else -> append(tr("Загрузка баланса…"))
                            }
                            if (catalog.isNotEmpty()) append(" · ").append(tr("{0} коллекций", catalog.size))
                        },
                        onClose = onDismiss,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(18.dp)) },
                        trailingIcon = if (search.isNotEmpty()) {
                            {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = tr("Очистить"), modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            null
                        },
                        placeholder = { Text(tr("Найти подарок или коллекцию")) },
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            modifier = Modifier.heightIn(min = 40.dp),
                            selected = marketFilter == MarketFilter.All,
                            onClick = { marketFilter = MarketFilter.All },
                            label = { Text(tr("Все")) },
                        )
                        FilterChip(
                            modifier = Modifier.heightIn(min = 40.dp),
                            selected = marketFilter == MarketFilter.Resale,
                            onClick = { marketFilter = MarketFilter.Resale },
                            label = { Text(tr("С перепродажей")) },
                            leadingIcon = { Icon(Icons.Filled.Storefront, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            modifier = Modifier.heightIn(min = 40.dp),
                            selected = marketFilter == MarketFilter.Auction,
                            onClick = { marketFilter = MarketFilter.Auction },
                            label = { Text(tr("Аукционы")) },
                            leadingIcon = { Icon(Icons.Filled.Gavel, null, Modifier.size(16.dp)) },
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    val shown = remember(catalog, search, marketFilter) {
                        catalog.filter { item ->
                            val matchesQuery = search.isBlank() || item.title.contains(search, ignoreCase = true)
                            val matchesMode = when (marketFilter) {
                                MarketFilter.All -> true
                                MarketFilter.Resale -> item.resaleCount > 0
                                MarketFilter.Auction -> item.auctionId != null
                            }
                            matchesQuery && matchesMode
                        }.sortedWith(
                            compareBy<GiftCatalogEntry> { it.remainingCount == 0 }
                                .thenByDescending { it.resaleCount > 0 }
                                .thenByDescending { it.auctionId != null }
                                .thenBy { it.starCount },
                        )
                    }

                    when {
                        catalogLoading -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(104.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 20.dp),
                            ) {
                                items(9) { GiftSkeletonCard() }
                            }
                        }
                        catalogError != null -> {
                            Box(Modifier.fillMaxWidth().weight(1f).padding(16.dp), contentAlignment = Alignment.Center) {
                                InlineErrorCard(
                                    error = catalogError.orEmpty().toUserError(tr("Не удалось загрузить каталог подарков")),
                                    onRetry = { catalogTick++ },
                                )
                            }
                        }
                        shown.isEmpty() -> {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                GiftEmptyState(
                                    icon = Icons.Filled.Search,
                                    title = tr("Ничего не найдено"),
                                    subtitle = tr("Попробуйте изменить запрос или фильтр"),
                                    actionLabel = tr("Сбросить"),
                                    onAction = {
                                        search = ""
                                        marketFilter = MarketFilter.All
                                    },
                                )
                            }
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(104.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 20.dp),
                            ) {
                                items(shown, key = { it.id }, contentType = { "gift-catalog" }) { item ->
                                    GiftCatalogCard(
                                        item = item,
                                        fileState = chatRepository::fileState,
                                        download = chatRepository::download,
                                        onClick = {
                                            when {
                                                item.resaleCount > 0 -> openCollection(item)
                                                item.auctionId != null -> openAuction(item)
                                                item.isSoldOut -> Toast.makeText(
                                                    context,
                                                    tr("Подарок распродан"),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                                else -> sendRegular = item
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    MarketHeader(
                        title = collection.title.ifBlank { tr("Коллекция") },
                        subtitle = tr("{0} лотов на маркете", collection.resaleCount),
                        onBack = {
                            activeCollection = null
                            resalePage = null
                            resaleError = null
                            modelFilter = null
                            symbolFilter = null
                            backdropFilter = null
                        },
                        onClose = onDismiss,
                    )
                    CollectionHero(
                        item = collection,
                        chatRepository = chatRepository,
                        onSend = {
                            if (collection.remainingCount != 0) sendRegular = collection
                        },
                        onAuction = { openAuction(collection) },
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ResaleSort.entries.forEach { sort ->
                            FilterChip(
                                modifier = Modifier.heightIn(min = 40.dp),
                                selected = resaleSort == sort,
                                onClick = { resaleSort = sort },
                                label = { Text(sort.label) },
                            )
                        }
                        FilterChip(
                            modifier = Modifier.heightIn(min = 40.dp),
                            selected = starsOnly,
                            onClick = { starsOnly = !starsOnly },
                            label = { TelegramStarText(tr("Только ⭐")) },
                        )
                        resalePage?.let { page ->
                            AttributeDropdownChip(tr("Модель"), modelFilter, page.models) { modelFilter = it }
                            AttributeDropdownChip(tr("Узор"), symbolFilter, page.symbols) { symbolFilter = it }
                            AttributeDropdownChip(tr("Фон"), backdropFilter, page.backdrops) { backdropFilter = it }
                        }
                        if (modelFilter != null || symbolFilter != null || backdropFilter != null) {
                            TextButton(onClick = {
                                modelFilter = null
                                symbolFilter = null
                                backdropFilter = null
                            }) { Text(tr("Сбросить")) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    val page = resalePage
                    when {
                        resaleLoading && page == null -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(112.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 20.dp),
                            ) {
                                items(6) { GiftSkeletonCard() }
                            }
                        }
                        resaleError != null && page == null -> {
                            Box(Modifier.fillMaxWidth().weight(1f).padding(16.dp), contentAlignment = Alignment.Center) {
                                InlineErrorCard(
                                    error = resaleError.orEmpty().toUserError(tr("Не удалось загрузить лоты маркета")),
                                    onRetry = { reloadResale(collection) },
                                )
                            }
                        }
                        page == null || page.items.isEmpty() -> {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                GiftEmptyState(
                                    icon = Icons.Filled.Storefront,
                                    title = tr("Лотов пока нет"),
                                    subtitle = tr("По выбранным фильтрам ничего не нашлось"),
                                    actionLabel = if (modelFilter != null || symbolFilter != null || backdropFilter != null) {
                                        tr("Сбросить фильтры")
                                    } else {
                                        null
                                    },
                                    onAction = {
                                        modelFilter = null
                                        symbolFilter = null
                                        backdropFilter = null
                                    },
                                )
                            }
                        }
                        else -> {
                            Column(Modifier.fillMaxWidth().weight(1f)) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(112.dp),
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 8.dp),
                                ) {
                                     items(
                                         page.items,
                                         key = { it.key.ifBlank { "gift-lot-${it.gift.upgradedId}-${it.gift.number}-${it.gift.slug}" } },
                                         contentType = { "gift-lot" },
                                     ) { lotItem ->
                                         GiftLotCard(
                                            lot = lotItem,
                                            fileState = chatRepository::fileState,
                                            download = chatRepository::download,
                                             onClick = {
                                                 // Не открываем явно повреждённую запись: она не содержит
                                                 // идентификатора, по которому можно загрузить NFT в TDLib.
                                                 if (lotItem.gift.slug.isBlank() && lotItem.gift.upgradedId <= 0L) {
                                                     Toast.makeText(
                                                         context,
                                                         tr("Данные NFT-подарка недоступны"),
                                                         Toast.LENGTH_SHORT,
                                                     ).show()
                                                 } else {
                                                     inspectLot = lotItem.gift
                                                 }
                                             },
                                         )
                                     }
                                    if (resaleError != null) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "resale-error") {
                                            InlineErrorCard(
                                                error = resaleError.orEmpty().toUserError(tr("Не удалось загрузить лоты маркета")),
                                                onRetry = { reloadResale(collection, append = true) },
                                                modifier = Modifier.padding(bottom = 8.dp),
                                            )
                                        }
                                    }
                                    if (page.nextOffset.isNotEmpty()) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "resale-more") {
                                            OutlinedButton(
                                                onClick = { reloadResale(collection, append = true) },
                                                enabled = !resaleLoading,
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                                            ) {
                                                if (resaleLoading) {
                                                    LoadingIndicator(Modifier.size(20.dp))
                                                } else {
                                                    Text(tr("Показать ещё"))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    auctionEntry?.let { entry ->
        val info = auctionInfo
        val minimum = info?.minBid ?: 100L
        var bidText by remember(info?.minBid) { mutableStateOf(minimum.toString()) }
        val bid = bidText.toLongOrNull() ?: 0L
        AppDialog(
            onDismissRequest = { auctionEntry = null },
            title = { Text(tr("Аукцион: {0}", entry.title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val loadError = auctionError
                    if (loadError != null) {
                        InlineErrorCard(
                            error = loadError.toUserError(tr("Не удалось загрузить аукцион")),
                            onRetry = { openAuction(entry) },
                        )
                    } else if (info == null) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator(Modifier.size(28.dp))
                        }
                    } else if (info.active) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    tr("Раунд {0} из {1}", info.currentRound, info.totalRounds),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    tr("Осталось лотов: {0}", info.leftItems),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TelegramStarText(
                                    tr("Минимальная ставка: ⭐ {0}", formatStars(info.minBid)),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (info.userBidStars > 0L) {
                                    TelegramStarText(
                                        tr("Ваша текущая ставка: ⭐ {0}", formatStars(info.userBidStars)),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(minimum, minimum + 100, minimum + 500).distinct().forEach { preset ->
                                FilterChip(
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    selected = bidText == preset.toString(),
                                    onClick = { bidText = preset.toString() },
                                    label = { TelegramStarText("⭐ ${formatStars(preset)}") },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = bidText,
                            onValueChange = { bidText = it.filter(Char::isDigit) },
                            label = { TelegramStarText(tr("Ваша ставка (⭐)")) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        TelegramStarText(tr("Аукцион завершён · средняя цена ⭐ {0}", formatStars(info.minBid)))
                    }
                }
            },
            confirmButton = {
                if (info?.active == true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (info.userBidStars > 0L) {
                            OutlinedButton(
                                enabled = bid > 0L,
                                onClick = {
                                    scope.launch {
                                        runCatching {
                                            giftRepository.increaseAuctionBid(entry.id, bid)
                                        }.onSuccess {
                                            Toast.makeText(context, tr("Ставка повышена на ⭐ {0}", formatStars(bid)).replace("⭐ ", ""), Toast.LENGTH_SHORT).show()
                                            auctionEntry = null
                                        }.onFailure {
                                            UiErrorReporter.report(it, tr("Не удалось повысить ставку"))
                                        }
                                    }
                                },
                            ) { TelegramStarText(tr("Повысить на ⭐ {0}", formatStars(bid))) }
                        }
                        Button(
                            enabled = bid >= minimum,
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        giftRepository.placeAuctionBid(entry.id, bid, defaultRecipientChatId, "", false)
                                    }.onSuccess {
                                        Toast.makeText(context, tr("Ставка ⭐ {0} принята", formatStars(bid)).replace("⭐ ", ""), Toast.LENGTH_SHORT).show()
                                        auctionEntry = null
                                    }.onFailure {
                                        UiErrorReporter.report(it, tr("Не удалось сделать ставку"))
                                    }
                                }
                            },
                        ) { Text(tr("Сделать ставку")) }
                    }
                }
            },
            dismissButton = { DialogActionButton(text = tr("Закрыть"), onClick = { auctionEntry = null }, primary = false) },
        )
    }

    sendRegular?.let { item ->
        RecipientPickerDialog(
            title = tr("Отправить подарок · ⭐ {0}", formatStars(item.starCount)),
            subtitle = item.title.ifBlank { tr("Выберите получателя") },
            chatRepository = chatRepository,
            includeSelf = true,
            onPickChat = { chatId ->
                if (item.isSoldOut) {
                    Toast.makeText(context, tr("Подарок распродан"), Toast.LENGTH_SHORT).show()
                } else {
                    scope.launch {
                        try {
                            chatRepository.sendGift(chatId, item.id)
                            Toast.makeText(context, tr("Подарок отправлен!"), Toast.LENGTH_SHORT).show()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            UiErrorReporter.report(e, tr("Не удалось отправить подарок"))
                        }
                    }
                }
                sendRegular = null
            },
            onDismiss = { sendRegular = null },
        )
    }
}

@Composable
private fun MarketHeader(
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
            }
        } else {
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
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TelegramStarText(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"))
        }
    }
}

@Composable
private fun CollectionHero(
    item: GiftCatalogEntry,
    chatRepository: ChatRepository,
    onSend: () -> Unit,
    onAuction: () -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    val center = tdRgbColor(item.bgCenterColor, Color(0xFF3A3A44))
    val edge = tdRgbColor(item.bgEdgeColor, Color(0xFF1B1B22))
    val soldOut = item.isSoldOut
    val hasResale = item.resaleCount > 0
    val price = if (hasResale) tr("от ⭐ {0}", formatStars(item.minResaleStarCount)) else "⭐ ${formatStars(item.starCount)}"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(listOf(center, edge)))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape),
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(72.dp)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent))),
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(70.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.34f)))),
            )
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GiftStickerPreview(
                    sticker = item.sticker,
                    fileState = chatRepository::fileState,
                    download = chatRepository::download,
                    modifier = Modifier.size(84.dp),
                    animate = true,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        item.title.ifBlank { tr("Подарок") },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        item.remainingCount?.let { remaining ->
                            HeroStatChip(
                                if (remaining > 0) tr("Осталось {0}", remaining) else tr("Распродано"),
                                highlight = remaining == 0,
                            )
                        }
                        if (hasResale) {
                            HeroStatChip(tr("Лотов: {0}", item.resaleCount))
                        }
                        if (item.auctionId != null) {
                            HeroStatChip(tr("Аукцион"))
                        }
                    }
                    TelegramStarText(
                        price,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD76A),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onSend,
                enabled = !soldOut,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.CardGiftcard, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                TelegramStarText(if (soldOut) tr("Распродано") else tr("Отправить · ⭐ {0}", formatStars(item.starCount)))
            }
            if (item.auctionId != null) {
                OutlinedButton(onClick = onAuction) {
                    Icon(Icons.Filled.Gavel, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("Ставка"))
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(text: String, highlight: Boolean = false) {
    Surface(
        shape = CircleShape,
        color = if (highlight) Color(0xFFE5484D).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.32f),
        contentColor = Color.White,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1,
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
            modifier = Modifier.heightIn(min = 40.dp),
            selected = selected != null,
            onClick = { open = true },
            label = { Text(selected?.name ?: label, maxLines = 1) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(tr("Все ({0})", label)) },
                onClick = {
                    open = false
                    onSelect(null)
                },
            )
            options.take(30).forEach { option ->
                DropdownMenuItem(
                    text = { Text("${option.name} (${option.totalCount})") },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
