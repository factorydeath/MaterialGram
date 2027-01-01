package app.materialgram.feature.gift.data

import app.materialgram.core.logging.AppLog
import app.materialgram.core.i18n.safeForDisplay
import app.materialgram.core.i18n.tr
import app.materialgram.core.telegram.TelegramClient
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.ui.format.formatStars
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.StickerItem
import dev.g000sha256.tdl.dto.AcceptedGiftTypes
import dev.g000sha256.tdl.dto.AuctionStateActive
import dev.g000sha256.tdl.dto.AuctionStateFinished
import dev.g000sha256.tdl.dto.CanTransferOwnershipResultOk
import dev.g000sha256.tdl.dto.CanTransferOwnershipResultPasswordNeeded
import dev.g000sha256.tdl.dto.CanTransferOwnershipResultPasswordTooFresh
import dev.g000sha256.tdl.dto.CanTransferOwnershipResultSessionTooFresh
import dev.g000sha256.tdl.dto.CollectibleItemTypePhoneNumber
import dev.g000sha256.tdl.dto.CollectibleItemTypeUsername
import dev.g000sha256.tdl.dto.EmojiStatus
import dev.g000sha256.tdl.dto.EmojiStatusTypeUpgradedGift
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.GiftForResaleOrderNumber
import dev.g000sha256.tdl.dto.GiftForResaleOrderPrice
import dev.g000sha256.tdl.dto.GiftForResaleOrderPriceChangeDate
import dev.g000sha256.tdl.dto.GiftResalePriceStar
import dev.g000sha256.tdl.dto.GiftResalePriceTon
import dev.g000sha256.tdl.dto.GiftResaleResultOk
import dev.g000sha256.tdl.dto.GiftResaleResultPriceIncreased
import dev.g000sha256.tdl.dto.GiftSettings
import dev.g000sha256.tdl.dto.MessageSender
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.ReceivedGift
import dev.g000sha256.tdl.dto.SentGiftRegular
import dev.g000sha256.tdl.dto.SentGiftUpgraded
import dev.g000sha256.tdl.dto.StarTransaction
import dev.g000sha256.tdl.dto.TransactionDirectionIncoming
import dev.g000sha256.tdl.dto.TransactionDirectionOutgoing
import dev.g000sha256.tdl.dto.UpgradedGift
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeId
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeIdBackdrop
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeIdModel
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeIdSymbol
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarity
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarityEpic
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarityLegendary
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarityPerMille
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarityRare
import dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarityUncommon
import dev.g000sha256.tdl.dto.UpgradedGiftBackdropColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ResaleSort(val label: String) {
    LowestPrice("Дешевле"),
    Number("По номеру"),
    Recent("Недавние"),
}

data class GiftCatalogEntry(
    val id: Long,
    val title: String,
    val sticker: StickerItem,
    val starCount: Long,
    val defaultSellStarCount: Long,
    val upgradeStarCount: Long,
    val upgradeVariantCount: Int,
    val isLimited: Boolean,
    val remainingCount: Int?,
    val totalCount: Int?,
    val isPremium: Boolean,
    val resaleCount: Int,
    val minResaleStarCount: Long,
    val auctionId: String?,
    val bgCenterColor: Int,
    val bgEdgeColor: Int,
)

data class UpgradedAttributeUi(
    val name: String,
    val rarityLabel: String,
    val sticker: StickerItem? = null,
    val centerColor: Int = 0,
    val edgeColor: Int = 0,
    val symbolColor: Int = 0,
    val textColor: Int = 0,
)

data class UpgradedGiftDetails(
    val upgradedId: Long,
    val regularGiftId: Long,
    val slug: String,
    val title: String,
    val number: Int,
    val totalUpgraded: Int,
    val maxUpgraded: Int,
    val ownerName: String?,
    val ownerAddress: String?,
    val giftAddress: String?,
    val model: UpgradedAttributeUi,
    val symbol: UpgradedAttributeUi,
    val backdrop: UpgradedAttributeUi,
    val rawBackdropColors: UpgradedGiftBackdropColors,
    val colorsId: Long,
    val modelCustomEmojiId: Long,
    val symbolCustomEmojiId: Long,
    val resaleStars: Long?,
    val resaleTonCents: Long?,
    val toncoinOnly: Boolean,
    val valueCurrency: String,
    val valueAmount: Long,
    val valueUsdAmount: Long,
    val originalSender: String?,
    val originalText: String?,
    val originalDate: Int,
)

data class ProfileGiftUi(
    val receivedGiftId: String,
    val regularGiftId: Long,
    val title: String,
    val senderName: String?,
    val text: String,
    val sticker: StickerItem,
    val starCount: Long,
    val sellStarCount: Long,
    val upgradeStarCount: Long,
    val transferStarCount: Long,
    val dropOriginalDetailsStarCount: Long,
    val number: Int,
    val totalUpgraded: Int,
    val isUpgraded: Boolean,
    val isPrivate: Boolean,
    val isSaved: Boolean,
    val isPinned: Boolean,
    val canBeUpgraded: Boolean,
    val canBeTransferred: Boolean,
    val nextTransferDate: Int,
    val nextResaleDate: Int,
    val exportDate: Int,
    val date: Int,
    val collectionIds: List<Int>,
    /** Цвета фона подарка из TDLib (RGB без альфы); 0 у обоих — фон по умолчанию. */
    val backdropCenter: Int = 0,
    val backdropEdge: Int = 0,
    val backdropText: Int = 0,
    val upgraded: UpgradedGiftDetails? = null,
)

data class ResaleGiftItem(
    val receivedGiftId: String,
    val gift: UpgradedGiftDetails,
) {
    /**
     * Стабильный ключ лота для списков. TDLib отдаёт `receivedGiftId` только для подарков,
     * которыми владеет текущий пользователь; у чужих лотов маркета поле пустое, поэтому
     * опираемся на уникальный id самого подарка.
     */
    val key: String get() = receivedGiftId.ifBlank {
        // Защита от старых/неполных ответов TDLib, где id временно равен 0.
        "gift-${gift.upgradedId}-${gift.number}-${gift.slug}"
    }
}

data class ResaleFilterOption(
    val idLong: Long = 0L,
    val idInt: Int = 0,
    val name: String,
    val totalCount: Int,
)

data class ResalePage(
    val totalCount: Int,
    val items: List<ResaleGiftItem>,
    val nextOffset: String,
    val models: List<ResaleFilterOption>,
    val symbols: List<ResaleFilterOption>,
    val backdrops: List<ResaleFilterOption>,
)

data class GiftCollectionUi(
    val id: Int,
    val name: String,
    val icon: StickerItem?,
    val giftCount: Int,
)

data class UpgradedGiftValueUi(
    val currency: String,
    val value: Long,
    val isValueAverage: Boolean,
    val minimumPrice: Long,
    val averageSalePrice: Long,
    val lastSalePrice: Long,
    val lastSaleDate: Int,
    val telegramListedCount: Int,
    val fragmentListedCount: Int,
    val fragmentUrl: String,
)

data class StarTransactionUi(
    val id: String,
    val stars: Long,
    val nanostars: Int,
    val isRefund: Boolean,
    val date: Int,
    val title: String,
)

data class StarWalletPage(
    val stars: Long,
    val nanostars: Int,
    val transactions: List<StarTransactionUi>,
    val nextOffset: String,
)

data class CollectibleDetails(
    val isAnonymousNumber: Boolean,
    val title: String,
    val countryOrSource: String?,
    val purchaseDate: Int,
    val currency: String,
    val amount: Long,
    val cryptocurrency: String,
    val cryptocurrencyAmount: Long,
    val fragmentUrl: String,
)

data class AuctionInfoUi(
    val title: String,
    val active: Boolean,
    val minBid: Long,
    val currentRound: Int,
    val totalRounds: Int,
    val leftItems: Int,
    val acquiredItems: Int,
    val userBidStars: Long,
    val endDate: Int,
    val fragmentUrl: String?,
)

/**
 * Единый репозиторий подарков, NFT/улучшенных подарков, маркета перепродаж, аукционов,
 * баланса Stars и коллекционных предметов Fragment (`@username` и номера `+888`).
 */
class GiftRepository(
    private val telegram: TelegramClient,
    private val scope: CoroutineScope,
    private val chatRepository: ChatRepository,
) {
    private val client get() = telegram.client

    private val _starBalance = MutableStateFlow<Long?>(null)
    val starBalance: StateFlow<Long?> = _starBalance.asStateFlow()

    fun start() {
        scope.launch {
            runCatching {
                client.ownedStarCountUpdates.collect { u ->
                    _starBalance.value = u.starAmount.starCount
                }
            }
        }
    }

    suspend fun refreshStarBalance(): Long = withContext(Dispatchers.IO) {
        val me = client.getMe().getOrThrow()
        val res = client.getStarTransactions(
            ownerId = MessageSenderUser(userId = me.id),
            subscriptionId = "",
            direction = null,
            offset = "",
            limit = 1,
        ).getOrThrow()
        res.starAmount.starCount.also { _starBalance.value = it }
    }

    /** История операций в Telegram Stars: direction = null (все), true (входящие), false (исходящие). */
    suspend fun starTransactions(
        incomingOnly: Boolean? = null,
        offset: String = "",
        limit: Int = 40,
    ): StarWalletPage = withContext(Dispatchers.IO) {
        val me = client.getMe().getOrThrow()
        val direction = when (incomingOnly) {
            true -> TransactionDirectionIncoming()
            false -> TransactionDirectionOutgoing()
            null -> null
        }
        val res = client.getStarTransactions(
            ownerId = MessageSenderUser(userId = me.id),
            subscriptionId = "",
            direction = direction,
            offset = offset,
            limit = limit,
        ).getOrThrow()
        _starBalance.value = res.starAmount.starCount
        StarWalletPage(
            stars = res.starAmount.starCount,
            nanostars = res.starAmount.nanostarCount,
            transactions = res.transactions.orEmpty().filterNotNull().map(::mapTransaction),
            nextOffset = res.nextOffset,
        )
    }

    private fun mapTransaction(t: StarTransaction): StarTransactionUi {
        val rawName = t.type::class.simpleName?.removePrefix("StarTransactionType").orEmpty()
        val label = when {
            rawName.contains("UpgradedGift") -> tr("Коллекционный подарок (NFT)")
            rawName.contains("GiftPurchaseOffer") -> tr("Оффер на подарок")
            rawName.contains("GiftPurchase") -> tr("Покупка подарка")
            rawName.contains("GiftUpgrade") -> tr("Улучшение подарка")
            rawName.contains("GiftTransfer") -> tr("Передача подарка")
            rawName.contains("GiftAuction") -> tr("Аукцион подарка")
            rawName.contains("GiftSale") -> tr("Продажа подарка")
            rawName.contains("Premium") -> tr("Telegram Premium")
            rawName.contains("BotPurchase") || rawName.contains("BotInvoice") -> tr("Оплата в боте / мини-приложении")
            rawName.contains("ChannelPaidReaction") || rawName.contains("PaidReaction") -> tr("Платная реакция ⭐")
            rawName.contains("PaidMessage") -> tr("Платное сообщение")
            rawName.contains("GooglePlay") || rawName.contains("Fragment") || rawName.contains("TelegramApi") -> tr("Пополнение Stars")
            else -> rawName.ifBlank { tr("Операция со звёздами") }
        }
        return StarTransactionUi(
            id = t.id,
            stars = t.starAmount.starCount,
            nanostars = t.starAmount.nanostarCount,
            isRefund = t.isRefund,
            date = t.date,
            title = label,
        )
    }

    /** Полный каталог подарков Telegram (обычные + с ресейлом + аукционы). */
    suspend fun catalog(): List<GiftCatalogEntry> = withContext(Dispatchers.IO) {
        client.getAvailableGifts().getOrThrow()
            .gifts.orEmpty()
            .filterNotNull()
            .mapNotNull { item ->
                // Один битый элемент каталога не должен ронять весь экран подарков.
                runCatching {
                    val g = item.gift
                    val limits = g.overallLimits
                    GiftCatalogEntry(
                        id = g.id,
                        title = safeForDisplay(item.title),
                        sticker = chatRepository.mapTdSticker(g.sticker),
                        starCount = g.starCount,
                        defaultSellStarCount = g.defaultSellStarCount,
                        upgradeStarCount = g.upgradeStarCount,
                        upgradeVariantCount = g.upgradeVariantCount,
                        isLimited = limits != null,
                        remainingCount = limits?.remainingCount,
                        totalCount = limits?.totalCount,
                        isPremium = g.isPremium,
                        resaleCount = item.resaleCount,
                        minResaleStarCount = item.minResaleStarCount,
                        auctionId = g.auctionInfo?.id?.takeIf { it.isNotBlank() },
                        bgCenterColor = g.background.centerColor,
                        bgEdgeColor = g.background.edgeColor,
                    )
                }.getOrNull()
            }
    }

    /** Подарки профиля (обычные и NFT) с фильтрацией по коллекции и сортировкой по цене. */
    suspend fun profileGifts(
        chatId: Long,
        collectionId: Int = 0,
        sortByPrice: Boolean = false,
    ): List<ProfileGiftUi> {
        var last = emptyList<ProfileGiftUi>()
        profileGiftsFlow(chatId, collectionId, sortByPrice).collect { last = it }
        return last
    }

    /**
     * Те же подарки, но список приходит по мере загрузки страниц: первые карточки видны сразу,
     * а не после того, как будут получены все страницы (у коллекционеров их десятки).
     * Если первая страница не загрузилась, flow завершается ошибкой; ошибка на следующих страницах
     * не прячет уже полученное.
     */
    fun profileGiftsFlow(
        chatId: Long,
        collectionId: Int = 0,
        sortByPrice: Boolean = false,
    ): Flow<List<ProfileGiftUi>> = flow {
        val owner = chatRepository.giftOwnerForChat(chatId)
        val seen = HashSet<String>()
        val result = mutableListOf<ProfileGiftUi>()
        var offset = ""
        var page = 0
        val seenOffsets = HashSet<String>()
        while (page < 50 && seenOffsets.add(offset)) {
            val response = try {
                client.getReceivedGifts(
                    businessConnectionId = "",
                    ownerId = owner,
                    collectionId = collectionId,
                    excludeUnsaved = false,
                    excludeSaved = false,
                    excludeUnlimited = false,
                    excludeUpgradable = false,
                    excludeNonUpgradable = false,
                    excludeUpgraded = false,
                    excludeWithoutColors = false,
                    excludeHosted = false,
                    sortByPrice = sortByPrice,
                    offset = offset,
                    limit = 100,
                ).getOrThrow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (page == 0) throw e
                AppLog.w("MaterialGramGifts", "getReceivedGifts stopped at page $page", e)
                break
            }
            for (entry in response.gifts.orEmpty().filterNotNull()) {
                if (!seen.add(entry.receivedGiftId)) continue
                // Битый или неполный подарок пропускаем, а не роняем весь список/экран профиля.
                val mapped = try {
                    mapReceivedGift(entry)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    AppLog.w("MaterialGramGifts", "skip malformed gift ${entry.receivedGiftId}", e)
                    null
                }
                mapped?.let { result += it }
            }
            emit(result.toList())
            offset = response.nextOffset
            page++
            if (offset.isBlank()) break
        }
        if (page == 0) emit(emptyList())
    }.flowOn(Dispatchers.IO)

    private val senderLabels = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Имя отправителя/владельца с кэшем: у одного профиля десятки подарков от одних и тех же людей. */
    private suspend fun senderLabel(sender: MessageSender?): String? {
        val key = when (sender) {
            is MessageSenderUser -> "u${sender.userId}"
            is MessageSenderChat -> "c${sender.chatId}"
            else -> return null
        }
        senderLabels[key]?.let { return it }
        return chatRepository.giftSenderLabel(sender)?.also { senderLabels[key] = it }
    }

    private suspend fun mapReceivedGift(entry: ReceivedGift): ProfileGiftUi? {
        val senderLabel = if (entry.isPrivate) null else senderLabel(entry.senderId)?.let(::safeForDisplay)
        return when (val g = entry.gift) {
            is SentGiftRegular -> ProfileGiftUi(
                receivedGiftId = entry.receivedGiftId,
                regularGiftId = g.gift.id,
                title = tr("Подарок"),
                senderName = senderLabel,
                text = safeForDisplay(entry.text.text),
                sticker = chatRepository.mapTdSticker(g.gift.sticker),
                starCount = g.gift.starCount,
                sellStarCount = entry.sellStarCount,
                upgradeStarCount = entry.prepaidUpgradeStarCount.takeIf { it > 0L } ?: g.gift.upgradeStarCount,
                transferStarCount = entry.transferStarCount,
                dropOriginalDetailsStarCount = entry.dropOriginalDetailsStarCount,
                number = entry.uniqueGiftNumber,
                totalUpgraded = 0,
                isUpgraded = false,
                isPrivate = entry.isPrivate,
                isSaved = entry.isSaved,
                isPinned = entry.isPinned,
                canBeUpgraded = entry.canBeUpgraded,
                canBeTransferred = entry.canBeTransferred,
                nextTransferDate = entry.nextTransferDate,
                nextResaleDate = entry.nextResaleDate,
                exportDate = entry.exportDate,
                date = entry.date,
                collectionIds = entry.collectionIds.toList(),
                backdropCenter = g.gift.background.centerColor,
                backdropEdge = g.gift.background.edgeColor,
                backdropText = g.gift.background.textColor,
            )
            is SentGiftUpgraded -> {
                val details = mapUpgraded(g.gift)
                ProfileGiftUi(
                    receivedGiftId = entry.receivedGiftId,
                    regularGiftId = g.gift.regularGiftId,
                    title = safeForDisplay(g.gift.title),
                    senderName = (senderLabel ?: details.originalSender)?.let(::safeForDisplay),
                    text = safeForDisplay(entry.text.text.ifBlank { details.originalText.orEmpty() }),
                    sticker = details.model.sticker ?: chatRepository.mapTdSticker(g.gift.model.sticker),
                    starCount = details.resaleStars ?: 0L,
                    sellStarCount = entry.sellStarCount,
                    upgradeStarCount = 0L,
                    transferStarCount = entry.transferStarCount,
                    dropOriginalDetailsStarCount = entry.dropOriginalDetailsStarCount,
                    number = g.gift.number,
                    totalUpgraded = g.gift.totalUpgradedCount,
                    isUpgraded = true,
                    isPrivate = entry.isPrivate,
                    isSaved = entry.isSaved,
                    isPinned = entry.isPinned,
                    canBeUpgraded = false,
                    canBeTransferred = entry.canBeTransferred,
                    nextTransferDate = entry.nextTransferDate,
                    nextResaleDate = entry.nextResaleDate,
                    exportDate = entry.exportDate,
                    date = entry.date,
                    collectionIds = entry.collectionIds.toList(),
                    backdropCenter = details.backdrop.centerColor,
                    backdropEdge = details.backdrop.edgeColor,
                    backdropText = details.backdrop.textColor,
                    upgraded = details,
                )
            }
        }
    }

    suspend fun collections(chatId: Long): List<GiftCollectionUi> = withContext(Dispatchers.IO) {
        val owner = chatRepository.giftOwnerForChat(chatId)
        client.getGiftCollections(ownerId = owner).getOrThrow()
            .collections.orEmpty()
            .filterNotNull()
            .mapNotNull { c ->
                runCatching {
                    GiftCollectionUi(
                        id = c.id,
                        name = safeForDisplay(c.name),
                        icon = c.icon?.let { runCatching { chatRepository.mapTdSticker(it) }.getOrNull() },
                        giftCount = c.giftCount,
                    )
                }.getOrNull()
            }
    }

    /** Открывает NFT-подарок по короткому имени (`slug` из `t.me/nft/<slug>`). */
    suspend fun upgradedGift(slug: String): UpgradedGiftDetails = withContext(Dispatchers.IO) {
        val g = client.getUpgradedGift(name = slug.trim()).getOrThrow()
        mapUpgraded(g)
    }

    suspend fun upgradedGiftValue(slug: String): UpgradedGiftValueUi? = withContext(Dispatchers.IO) {
        val info = runCatching { client.getUpgradedGiftValueInfo(name = slug.trim()).getOrThrow() }.getOrNull()
            ?: return@withContext null
        UpgradedGiftValueUi(
            currency = info.currency,
            value = info.value,
            isValueAverage = info.isValueAverage,
            minimumPrice = info.minimumPrice,
            averageSalePrice = info.averageSalePrice,
            lastSalePrice = info.lastSalePrice,
            lastSaleDate = info.lastSaleDate,
            telegramListedCount = info.telegramListedGiftCount,
            fragmentListedCount = info.fragmentListedGiftCount,
            fragmentUrl = info.fragmentUrl,
        )
    }

    /** Поиск NFT-подарков на маркете перепродажи Telegram с фильтрами и сортировкой. */
    suspend fun searchResale(
        giftId: Long,
        sort: ResaleSort = ResaleSort.LowestPrice,
        forStarsOnly: Boolean = false,
        modelStickerId: Long? = null,
        symbolStickerId: Long? = null,
        backdropId: Int? = null,
        offset: String = "",
        limit: Int = 30,
    ): ResalePage = withContext(Dispatchers.IO) {
        val order = when (sort) {
            ResaleSort.LowestPrice -> GiftForResaleOrderPrice()
            ResaleSort.Number -> GiftForResaleOrderNumber()
            ResaleSort.Recent -> GiftForResaleOrderPriceChangeDate()
        }
        val attrs = buildList<UpgradedGiftAttributeId> {
            if (modelStickerId != null) add(UpgradedGiftAttributeIdModel(stickerId = modelStickerId))
            if (symbolStickerId != null) add(UpgradedGiftAttributeIdSymbol(stickerId = symbolStickerId))
            if (backdropId != null) add(UpgradedGiftAttributeIdBackdrop(backdropId = backdropId))
        }.toTypedArray()

        val res = client.searchGiftsForResale(
            giftId = giftId,
            order = order,
            forCrafting = false,
            forStars = forStarsOnly,
            attributes = attrs,
            offset = offset,
            limit = limit,
        ).getOrThrow()

        ResalePage(
            totalCount = res.totalCount,
            items = res.gifts.orEmpty().filterNotNull().mapNotNull {
                runCatching {
                    ResaleGiftItem(receivedGiftId = it.receivedGiftId, gift = mapUpgraded(it.gift))
                }.getOrNull()
            },
            nextOffset = res.nextOffset,
            models = res.models.orEmpty().filterNotNull().mapNotNull {
                runCatching {
                    ResaleFilterOption(idLong = it.model.sticker.id, name = safeForDisplay(it.model.name), totalCount = it.totalCount)
                }.getOrNull()
            },
            symbols = res.symbols.orEmpty().filterNotNull().mapNotNull {
                runCatching {
                    ResaleFilterOption(idLong = it.symbol.sticker.id, name = safeForDisplay(it.symbol.name), totalCount = it.totalCount)
                }.getOrNull()
            },
            backdrops = res.backdrops.orEmpty().filterNotNull().mapNotNull {
                runCatching {
                    ResaleFilterOption(idInt = it.backdrop.id, name = safeForDisplay(it.backdrop.name), totalCount = it.totalCount)
                }.getOrNull()
            },
        )
    }

    /**
     * Покупает NFT-подарок с маркета перепродаж (себе или в подарок выбранному чату/другу).
     * Валюта выбирается явно: [useTon] — покупка в TON по точной цене лота в центах TON
     * (TDLib списывает TON внутри приложения, как звёзды), иначе — в Telegram Stars.
     */
    suspend fun buyResoldGift(
        giftSlug: String,
        targetChatId: Long?,
        starPrice: Long?,
        tonCents: Long? = null,
        useTon: Boolean = false,
    ): String = withContext(Dispatchers.IO) {
        val owner = if (targetChatId == null || targetChatId == 0L) {
            val me = client.getMe().getOrThrow()
            MessageSenderUser(userId = me.id)
        } else {
            chatRepository.giftOwnerForChat(targetChatId)
        }
        val price = if (useTon) {
            GiftResalePriceTon(toncoinCentCount = tonCents?.takeIf { it > 0L } ?: error(tr("Цена подарка недоступна")))
        } else {
            GiftResalePriceStar(starCount = starPrice?.takeIf { it > 0L } ?: error(tr("Цена подарка недоступна")))
        }
        val res = client.sendResoldGift(giftName = giftSlug, ownerId = owner, price = price).getOrThrow()
        when (res) {
            is GiftResaleResultOk -> {
                runCatching { refreshStarBalance() }
                res.receivedGiftId
            }
            is GiftResaleResultPriceIncreased -> {
                val p = res.price
                val label = when (p) {
                    is GiftResalePriceStar -> "${formatStars(p.starCount)} ⭐"
                    is GiftResalePriceTon -> String.format(java.util.Locale.US, "%.2f TON", p.toncoinCentCount / 100.0)
                }
                error(tr("Цена изменилась ({0}). Обновите карточку подарка и попробуйте снова.", label))
            }
        }
    }

    /** Улучшает обычный подарок в коллекционный NFT. */
    suspend fun upgradeGift(
        receivedGiftId: String,
        keepOriginalDetails: Boolean = true,
        starCount: Long,
    ): UpgradedGiftDetails = withContext(Dispatchers.IO) {
        val res = client.upgradeGift(
            businessConnectionId = "",
            receivedGiftId = receivedGiftId,
            keepOriginalDetails = keepOriginalDetails,
            starCount = starCount,
        ).getOrThrow()
        runCatching { refreshStarBalance() }
        mapUpgraded(res.gift)
    }

    /** Конвертирует обычный подарок в звёзды Telegram. */
    suspend fun sellGift(receivedGiftId: String) = withContext(Dispatchers.IO) {
        client.sellGift(businessConnectionId = "", receivedGiftId = receivedGiftId).getOrThrow()
        runCatching { refreshStarBalance() }
    }

    /** Выставляет NFT-подарок на маркет за звёзды или снимает с продажи (stars = null). */
    suspend fun setResalePrice(receivedGiftId: String, stars: Long?, tonCents: Long? = null) = withContext(Dispatchers.IO) {
        val price = when {
            tonCents != null && tonCents > 0L -> GiftResalePriceTon(toncoinCentCount = tonCents)
            stars != null && stars > 0L -> GiftResalePriceStar(starCount = stars)
            else -> null
        }
        client.setGiftResalePrice(receivedGiftId = receivedGiftId, price = price).getOrThrow()
    }

    /** Проверяет возможность передачи NFT и переводит его другому пользователю или каналу. */
    suspend fun transferGift(receivedGiftId: String, targetChatId: Long, starCount: Long) = withContext(Dispatchers.IO) {
        when (val check = client.canTransferOwnership().getOrThrow()) {
            is CanTransferOwnershipResultOk -> Unit
            is CanTransferOwnershipResultPasswordNeeded ->
                error(tr("Для передачи подарка включите двухфакторный облачный пароль"))
            is CanTransferOwnershipResultPasswordTooFresh ->
                error(tr("Облачный пароль установлен недавно. Повторите через {0} ч.", (check.retryAfter / 3600).coerceAtLeast(1)))
            is CanTransferOwnershipResultSessionTooFresh ->
                error(tr("Сеанс слишком новый для передачи NFT. Повторите через {0} ч.", (check.retryAfter / 3600).coerceAtLeast(1)))
        }
        val recipient = chatRepository.giftOwnerForChat(targetChatId)
        client.transferGift(
            businessConnectionId = "",
            receivedGiftId = receivedGiftId,
            newOwnerId = recipient,
            starCount = starCount.coerceAtLeast(0L),
        ).getOrThrow()
        runCatching { refreshStarBalance() }
    }

    suspend fun toggleSaved(receivedGiftId: String, isSaved: Boolean) = withContext(Dispatchers.IO) {
        client.toggleGiftIsSaved(receivedGiftId = receivedGiftId, isSaved = isSaved).getOrThrow()
    }

    suspend fun setPinned(chatId: Long, receivedGiftIds: List<String>) = withContext(Dispatchers.IO) {
        val owner = chatRepository.giftOwnerForChat(chatId)
        client.setPinnedGifts(ownerId = owner, receivedGiftIds = receivedGiftIds.toTypedArray()).getOrThrow()
    }

    suspend fun wearAsEmojiStatus(gift: UpgradedGiftDetails) = withContext(Dispatchers.IO) {
        client.setEmojiStatus(
            emojiStatus = EmojiStatus(
                type = EmojiStatusTypeUpgradedGift(
                    upgradedGiftId = gift.upgradedId,
                    giftTitle = gift.title,
                    giftName = gift.slug,
                    modelCustomEmojiId = gift.modelCustomEmojiId,
                    symbolCustomEmojiId = gift.symbolCustomEmojiId,
                    backdropColors = gift.rawBackdropColors,
                ),
                expirationDate = 0,
            ),
        ).getOrThrow()
    }

    suspend fun wearProfileColors(colorsId: Long) = withContext(Dispatchers.IO) {
        if (colorsId != 0L) {
            client.setUpgradedGiftColors(upgradedGiftColorsId = colorsId).getOrThrow()
        }
    }

    suspend fun giftSettings(): GiftSettings? = withContext(Dispatchers.IO) {
        val me = client.getMe().getOrThrow()
        client.getUserFullInfo(userId = me.id).getOrThrow().giftSettings
    }

    suspend fun updateGiftSettings(
        showGiftButton: Boolean,
        unlimitedGifts: Boolean,
        limitedGifts: Boolean,
        upgradedGifts: Boolean,
        giftsFromChannels: Boolean,
        premiumSubscription: Boolean,
    ) = withContext(Dispatchers.IO) {
        client.setGiftSettings(
            settings = GiftSettings(
                showGiftButton = showGiftButton,
                acceptedGiftTypes = AcceptedGiftTypes(
                    unlimitedGifts = unlimitedGifts,
                    limitedGifts = limitedGifts,
                    upgradedGifts = upgradedGifts,
                    giftsFromChannels = giftsFromChannels,
                    premiumSubscription = premiumSubscription,
                ),
            ),
        ).getOrThrow()
    }

    suspend fun auctionState(auctionId: String): AuctionInfoUi? = withContext(Dispatchers.IO) {
        val s = client.getGiftAuctionState(auctionId = auctionId).getOrThrow()
        val title = s.gift.id.toString()
        when (val st = s.state) {
            is AuctionStateActive -> AuctionInfoUi(
                title = title,
                active = true,
                minBid = st.minBid,
                currentRound = st.currentRoundNumber,
                totalRounds = st.totalRoundCount,
                leftItems = st.leftItemCount,
                acquiredItems = st.acquiredItemCount,
                userBidStars = st.userBid?.starCount ?: 0L,
                endDate = st.endDate,
                fragmentUrl = null,
            )
            is AuctionStateFinished -> AuctionInfoUi(
                title = title,
                active = false,
                minBid = st.averagePrice,
                currentRound = 0,
                totalRounds = 0,
                leftItems = 0,
                acquiredItems = st.acquiredItemCount,
                userBidStars = 0L,
                endDate = st.endDate,
                fragmentUrl = st.fragmentUrl,
            )
        }
    }

    suspend fun placeAuctionBid(giftId: Long, starCount: Long, recipientChatId: Long?, text: String, isPrivate: Boolean) = withContext(Dispatchers.IO) {
        val userId = if (recipientChatId == null || recipientChatId == 0L) {
            client.getMe().getOrThrow().id
        } else {
            val owner = chatRepository.giftOwnerForChat(recipientChatId)
            (owner as? MessageSenderUser)?.userId
                ?: error(tr("Ставки на аукционе поддерживаются только для личных профилей"))
        }
        client.placeGiftAuctionBid(
            giftId = giftId,
            starCount = starCount,
            userId = userId,
            text = FormattedText(text = text.trim(), entities = emptyArray()),
            isPrivate = isPrivate,
        ).getOrThrow()
        runCatching { refreshStarBalance() }
    }

    /** Повышает существующую ставку на аукционе на [starCount] звёзд. */
    suspend fun increaseAuctionBid(giftId: Long, starCount: Long) = withContext(Dispatchers.IO) {
        client.increaseGiftAuctionBid(giftId = giftId, starCount = starCount).getOrThrow()
        runCatching { refreshStarBalance() }
    }

    /**
     * Проверяет, можно ли сейчас отправить подарок [giftId] (например, не исчерпан ли
     * дневной лимит). Возвращает причину отказа или null, если отправка разрешена.
     */
    suspend fun canSendGift(giftId: Long): String? = withContext(Dispatchers.IO) {
        when (val res = client.canSendGift(giftId = giftId).getOrThrow()) {
            is dev.g000sha256.tdl.dto.CanSendGiftResultOk -> null
            is dev.g000sha256.tdl.dto.CanSendGiftResultFail -> safeForDisplay(res.reason.text)
        }
    }

    /** Снимает исходные детали (автора и подпись) с улучшенного подарка за звёзды. */
    suspend fun dropOriginalDetails(receivedGiftId: String, starCount: Long) = withContext(Dispatchers.IO) {
        client.dropGiftOriginalDetails(receivedGiftId = receivedGiftId, starCount = starCount).getOrThrow()
        runCatching { refreshStarBalance() }
    }

    /** Актуальное состояние одного полученного подарка по его id. */
    suspend fun receivedGift(receivedGiftId: String): ProfileGiftUi = withContext(Dispatchers.IO) {
        val entry = client.getReceivedGift(receivedGiftId = receivedGiftId).getOrThrow()
        mapReceivedGift(entry) ?: error(tr("Не удалось загрузить подарок"))
    }

    /** Ссылка на вывод NFT-подарка на Fragment-кошелёк; требует облачный пароль. */
    suspend fun upgradedGiftWithdrawalUrl(receivedGiftId: String, password: String): String =
        withContext(Dispatchers.IO) {
            client.getUpgradedGiftWithdrawalUrl(receivedGiftId = receivedGiftId, password = password)
                .getOrThrow().url
        }

    private fun dev.g000sha256.tdl.dto.GiftCollection.toUi() = GiftCollectionUi(
        id = id,
        name = safeForDisplay(name),
        icon = icon?.let { runCatching { chatRepository.mapTdSticker(it) }.getOrNull() },
        giftCount = giftCount,
    )

    suspend fun createCollection(chatId: Long, name: String, receivedGiftIds: List<String> = emptyList()): GiftCollectionUi =
        withContext(Dispatchers.IO) {
            val owner = chatRepository.giftOwnerForChat(chatId)
            client.createGiftCollection(
                ownerId = owner,
                name = name.trim(),
                receivedGiftIds = receivedGiftIds.toTypedArray(),
            ).getOrThrow().toUi()
        }

    suspend fun deleteCollection(chatId: Long, collectionId: Int) = withContext(Dispatchers.IO) {
        val owner = chatRepository.giftOwnerForChat(chatId)
        client.deleteGiftCollection(ownerId = owner, collectionId = collectionId).getOrThrow()
    }

    suspend fun renameCollection(chatId: Long, collectionId: Int, name: String): GiftCollectionUi =
        withContext(Dispatchers.IO) {
            val owner = chatRepository.giftOwnerForChat(chatId)
            client.setGiftCollectionName(
                ownerId = owner,
                collectionId = collectionId,
                name = name.trim(),
            ).getOrThrow().toUi()
        }

    suspend fun addGiftsToCollection(chatId: Long, collectionId: Int, receivedGiftIds: List<String>): GiftCollectionUi =
        withContext(Dispatchers.IO) {
            val owner = chatRepository.giftOwnerForChat(chatId)
            client.addGiftCollectionGifts(
                ownerId = owner,
                collectionId = collectionId,
                receivedGiftIds = receivedGiftIds.toTypedArray(),
            ).getOrThrow().toUi()
        }

    suspend fun removeGiftsFromCollection(chatId: Long, collectionId: Int, receivedGiftIds: List<String>): GiftCollectionUi =
        withContext(Dispatchers.IO) {
            val owner = chatRepository.giftOwnerForChat(chatId)
            client.removeGiftCollectionGifts(
                ownerId = owner,
                collectionId = collectionId,
                receivedGiftIds = receivedGiftIds.toTypedArray(),
            ).getOrThrow().toUi()
        }

    suspend fun reorderCollectionGifts(chatId: Long, collectionId: Int, orderedReceivedGiftIds: List<String>): GiftCollectionUi =
        withContext(Dispatchers.IO) {
            val owner = chatRepository.giftOwnerForChat(chatId)
            client.reorderGiftCollectionGifts(
                ownerId = owner,
                collectionId = collectionId,
                receivedGiftIds = orderedReceivedGiftIds.toTypedArray(),
            ).getOrThrow().toUi()
        }

    suspend fun reorderCollections(chatId: Long, orderedCollectionIds: List<Int>) =
        withContext(Dispatchers.IO) {
            val owner = chatRepository.giftOwnerForChat(chatId)
            client.reorderGiftCollections(
                ownerId = owner,
                collectionIds = orderedCollectionIds.toIntArray(),
            ).getOrThrow()
            Unit
        }

    /** Данные о коллекционном юзернейме Fragment. */
    suspend fun collectibleUsernameInfo(username: String): CollectibleDetails = withContext(Dispatchers.IO) {
        val clean = username.trim().removePrefix("@")
        val info = client.getCollectibleItemInfo(type = CollectibleItemTypeUsername(username = clean)).getOrThrow()
        CollectibleDetails(
            isAnonymousNumber = false,
            title = "@$clean",
            countryOrSource = "Fragment",
            purchaseDate = info.purchaseDate,
            currency = info.currency,
            amount = info.amount,
            cryptocurrency = info.cryptocurrency,
            cryptocurrencyAmount = info.cryptocurrencyAmount,
            fragmentUrl = info.url,
        )
    }

    /** Данные о коллекционном/анонимном `+888` номере телефона. */
    suspend fun collectiblePhoneInfo(phone: String): CollectibleDetails = withContext(Dispatchers.IO) {
        val digits = phone.trim().removePrefix("+")
        val phoneInfo = runCatching { client.getPhoneNumberInfo(phoneNumberPrefix = digits).getOrThrow() }.getOrNull()
        val info = client.getCollectibleItemInfo(type = CollectibleItemTypePhoneNumber(phoneNumber = digits)).getOrThrow()
        CollectibleDetails(
            isAnonymousNumber = phoneInfo?.isAnonymous == true || digits.startsWith("888"),
            title = if (phone.trim().startsWith("+")) phone.trim() else "+$digits",
            countryOrSource = if (phoneInfo?.isAnonymous == true || digits.startsWith("888")) {
                tr("Анонимный номер Telegram (+888)")
            } else phoneInfo?.country?.name,
            purchaseDate = info.purchaseDate,
            currency = info.currency,
            amount = info.amount,
            cryptocurrency = info.cryptocurrency,
            cryptocurrencyAmount = info.cryptocurrencyAmount,
            fragmentUrl = info.url,
        )
    }

    private suspend fun mapUpgraded(g: UpgradedGift): UpgradedGiftDetails {
        val ownerLabel = safeForDisplay(g.ownerName.ifBlank { senderLabel(g.ownerId) ?: "" }.ifBlank { null } ?: "")
            .ifBlank { null }
        val origSender = g.originalDetails?.senderId?.let { senderLabel(it) }?.let(::safeForDisplay)
        // Лоты маркета могут содержать неполные данные (например, удалённый стикер).
        // Не даём одному битому атрибуту уронить экран деталей NFT.
        val modelSticker = runCatching { chatRepository.mapTdSticker(g.model.sticker) }.getOrNull()
        val symbolSticker = runCatching { chatRepository.mapTdSticker(g.symbol.sticker) }.getOrNull()
        return UpgradedGiftDetails(
            upgradedId = g.id,
            regularGiftId = g.regularGiftId,
            slug = g.name,
            title = safeForDisplay(g.title),
            number = g.number,
            totalUpgraded = g.totalUpgradedCount,
            maxUpgraded = g.maxUpgradedCount,
            ownerName = ownerLabel,
            ownerAddress = g.ownerAddress.ifBlank { null },
            giftAddress = g.giftAddress.ifBlank { null },
            model = UpgradedAttributeUi(
                name = safeForDisplay(g.model.name),
                rarityLabel = formatRarity(g.model.rarity),
                sticker = modelSticker,
            ),
            symbol = UpgradedAttributeUi(
                name = safeForDisplay(g.symbol.name),
                rarityLabel = formatRarity(g.symbol.rarity),
                sticker = symbolSticker,
            ),
            backdrop = UpgradedAttributeUi(
                name = safeForDisplay(g.backdrop.name),
                rarityLabel = formatRarity(g.backdrop.rarity),
                centerColor = g.backdrop.colors.centerColor,
                edgeColor = g.backdrop.colors.edgeColor,
                symbolColor = g.backdrop.colors.symbolColor,
                textColor = g.backdrop.colors.textColor,
            ),
            rawBackdropColors = g.backdrop.colors,
            colorsId = g.colors?.id ?: 0L,
            modelCustomEmojiId = modelSticker?.customEmojiId ?: 0L,
            symbolCustomEmojiId = symbolSticker?.customEmojiId ?: 0L,
            resaleStars = g.resaleParameters?.starCount?.takeIf { it > 0L },
            resaleTonCents = g.resaleParameters?.toncoinCentCount?.takeIf { it > 0L },
            toncoinOnly = g.resaleParameters?.toncoinOnly ?: false,
            valueCurrency = g.valueCurrency,
            valueAmount = g.valueAmount,
            valueUsdAmount = g.valueUsdAmount,
            originalSender = origSender,
            originalText = g.originalDetails?.text?.text?.ifBlank { null }?.let(::safeForDisplay),
            originalDate = g.originalDetails?.date ?: 0,
        )
    }

    private fun formatRarity(r: UpgradedGiftAttributeRarity): String = when (r) {
        is UpgradedGiftAttributeRarityPerMille -> {
            val pct = r.perMille / 10.0
            if (r.perMille % 10 == 0) "${r.perMille / 10}%" else "$pct%"
        }
        is UpgradedGiftAttributeRarityUncommon -> tr("Необычный")
        is UpgradedGiftAttributeRarityRare -> tr("Редкий")
        is UpgradedGiftAttributeRarityEpic -> tr("Эпический")
        is UpgradedGiftAttributeRarityLegendary -> tr("Легендарный")
    }
}
