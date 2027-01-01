package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.UiErrorReporter
import app.materialgram.core.ui.error.toUserError
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.feature.chat.data.ChatDraft
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.ChatRepository.InlineResultItem
import app.materialgram.feature.chat.data.EditRecord
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.GifItem
import app.materialgram.feature.chat.data.MessageItem
import app.materialgram.feature.chat.data.PinnedItem
import app.materialgram.feature.chat.data.ReplyKeyboardItem
import app.materialgram.feature.chat.data.ReplyPreview
import app.materialgram.feature.chat.data.ReplyRef
import app.materialgram.feature.chat.data.ScheduledItem
import app.materialgram.feature.chat.data.SendSchedule
import app.materialgram.feature.chat.data.SenderInfo
import app.materialgram.feature.chat.data.StickerItem
import app.materialgram.feature.chat.data.StickerSetFull
import app.materialgram.feature.chat.data.StickerSetItem
import dev.g000sha256.tdl.dto.GiveawayInfoCompleted
import dev.g000sha256.tdl.dto.GiveawayInfoOngoing
import dev.g000sha256.tdl.dto.GiveawayParticipantStatusAdministrator
import dev.g000sha256.tdl.dto.GiveawayParticipantStatusAlreadyWasMember
import dev.g000sha256.tdl.dto.GiveawayParticipantStatusDisallowedCountry
import dev.g000sha256.tdl.dto.GiveawayParticipantStatusEligible
import dev.g000sha256.tdl.dto.GiveawayParticipantStatusParticipating
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ChatViewModel(
    private val repository: ChatRepository,
    val chatId: Long,
    private val settings: SettingsRepository,
    /** Если не 0 — после загрузки истории прокрутить к этому сообщению (переход из глобального поиска). */
    val initialMessageId: Long = 0L,
    /** Тема форума, в которой открыт чат; 0 — обычный чат. */
    topicId: Int = 0,
    /** Ветка комментариев к посту канала в чате обсуждения; 0 — обычный чат. */
    threadId: Long = 0L,
    /** Тема «Избранного», в которой открыт чат; 0 — все сообщения. */
    savedTopicId: Long = 0L,
    /** Тег «Избранного» (эмодзи), по которому отфильтрована история; пусто — без фильтра. */
    savedTag: String = "",
) : ViewModel() {

    var topicId: Int = topicId
        private set
    var threadId: Long = threadId
        private set
    var savedTopicId: Long = savedTopicId
        private set
    var savedTag: String = savedTag
        private set

    private var loadJob: Job? = null

    /**
     * Ключ локального черновика. Тема форума, ветка комментариев и фильтр «Избранного» —
     * разные композеры, поэтому и черновики у них раздельные. Меняется при [switchSaved].
     */
    val draftKey: String get() = "draft_${repository.sessionId}_${chatId}_${topicId}_${threadId}_${savedTopicId}_${savedTag}"

    /** Облачный черновик есть только у основного чата: темы, ветки и «Избранное» остаются локальными. */
    private val cloudDraftChatId: Long? get() =
        chatId.takeIf { topicId == 0 && threadId == 0L && savedTopicId == 0L && savedTag.isEmpty() }

    fun loadDraft(): ChatDraft? = repository.loadDraft(draftKey, cloudDraftChatId)

    fun saveDraft(draft: ChatDraft) = repository.saveDraft(draftKey, draft, cloudDraftChatId)

    fun clearDraft() = repository.clearDraft(draftKey, cloudDraftChatId)

    private val scopeToken = repository.pushChatScope(
        chatId = chatId,
        topicId = topicId,
        threadId = threadId,
        savedTopicId = savedTopicId,
        savedTag = savedTag,
    )

    /**
     * Переключает тему «Избранного» в уже открытом чате: один VM на чат, а не по VM на каждую тему.
     * Параметры фильтра передаются сюда, а не в конструктор, поэтому старые коллекторы не дублируются.
     */
    fun switchSaved(topicId: Long, tag: String) {
        if (savedTopicId == topicId && savedTag == tag) return
        savedTopicId = topicId
        savedTag = tag
        repository.updateSavedScope(chatId, scopeToken, topicId, tag)
        olderJob?.cancel()
        jumpJob?.cancel()
        _replyKeyboard.value = null
        // Полный сброс ленты: иначе сообщения прошлой темы останутся в списке.
        _state.value = ChatUiState(quickReaction = _state.value.quickReaction, blockedUserIds = _state.value.blockedUserIds)
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadInitial() }
    }

    override fun onCleared() {
        repository.popChatScope(chatId, scopeToken)
        super.onCleared()
    }

    val typingWatch = settings.typingWatch
    val filterPrefs = settings.filterPrefs
    private val _replyKeyboard = MutableStateFlow<Pair<ReplyKeyboardItem, Long>?>(null)
    /** Активная reply-клавиатура бота в чате (живые обновления + начальная история). */
    val replyKeyboard: StateFlow<Pair<ReplyKeyboardItem, Long>?> = _replyKeyboard.asStateFlow()

    /** Сообщения, которые открепили событием после открытия чата: начальная загрузка не должна их вернуть. */
    private val unpinnedByEvent = HashSet<Long>()

    private val typingNow = LinkedHashMap<Long, String>()
    private val typingJobs = HashMap<Long, Job>()
    private val typingNames = HashMap<Long, String>()

    private suspend fun publishTyping() {
        for (id in typingNow.keys) if (id !in typingNames) typingNames[id] = repository.userName(id)
        val group = _state.value.isGroup
        val text = if (typingNow.isEmpty()) null else {
            typingNow.entries.map { (id, label) -> if (group) "${typingNames[id]} $label" else label }
                .joinToString(", ") + "…"
        }
        _state.update { it.copy(typing = text) }
    }

    /** Следить / не следить за набором этого человека в группе. */
    fun toggleTypingWatch(userId: Long) = settings.toggleTypingWatch(chatId, userId)

    private val _search = MutableStateFlow(ChatSearchState())
    val search: StateFlow<ChatSearchState> = _search.asStateFlow()

    private val _calendar = MutableStateFlow<app.materialgram.feature.chat.data.MessageCalendarUi?>(null)
    val calendar: StateFlow<app.materialgram.feature.chat.data.MessageCalendarUi?> = _calendar.asStateFlow()

    private val _calendarMonth = MutableStateFlow<java.time.YearMonth?>(null)
    val calendarMonth: StateFlow<java.time.YearMonth?> = _calendarMonth.asStateFlow()

    private var calendarJob: Job? = null

    /**
     * Загружает календарь сообщений за месяц, к которому относится [anchorSec]
     * (секунды Unix; null — текущий месяц). Сначала ищет ближайшее сообщение к середине
     * месяца, затем берёт его месяц в TDLib-календаре.
     */
    fun loadCalendar(anchorSec: Int? = null) {
        calendarJob?.cancel()
        calendarJob = viewModelScope.launch {
            val month = anchorSec?.let {
                java.time.YearMonth.from(java.time.Instant.ofEpochSecond(it.toLong()).atZone(java.time.ZoneId.systemDefault()))
            } ?: java.time.YearMonth.now()
            val midSec = month.atDay(1).plusDays(14).atTime(12, 0)
                .atZone(java.time.ZoneId.systemDefault()).toEpochSecond().toInt()
            val fromId = runCatching { repository.messageIdByDate(chatId, midSec) }.getOrNull() ?: 0L
            runCatching { repository.messageCalendar(chatId, fromId) }
                .onSuccess { calendar ->
                    val actualMonth = calendar.days.firstOrNull()?.let {
                        java.time.YearMonth.from(
                            java.time.Instant.ofEpochSecond(it.dateSec.toLong()).atZone(java.time.ZoneId.systemDefault()),
                        )
                    } ?: month
                    _calendarMonth.value = actualMonth
                    _calendar.value = calendar
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _calendarMonth.value = month
                    _calendar.value = app.materialgram.feature.chat.data.MessageCalendarUi(0, emptyList())
                }
        }
    }

    /** Листает календарь на [delta] месяцев от текущего показанного. */
    fun shiftCalendar(delta: Long) {
        val current = _calendarMonth.value ?: java.time.YearMonth.now()
        val target = current.plusMonths(delta)
        loadCalendar(target.atDay(1).atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond().toInt())
    }

    private val _jump = MutableStateFlow<Long?>(null)
    /** Сообщение, к которому нужно прокрутить; экран сбрасывает его через [consumeJump]. */
    val pendingJump: StateFlow<Long?> = _jump.asStateFlow()

    fun consumeJump() {
        _jump.value = null
    }

    // ── Inline-боты ──

    private val _inlineQuery = MutableStateFlow<InlineQueryUiState?>(null)
    /** Текущий inline-запрос; null — карусель скрыта. */
    val inlineQuery: StateFlow<InlineQueryUiState?> = _inlineQuery.asStateFlow()

    private var inlineJob: Job? = null
    private var inlineGeneration = 0
    /** username (в нижнем регистре) → id inline-бота; null — адрес проверен и inline-ботом не является. */
    private val inlineBotIds = HashMap<String, Long?>()

    /**
     * Реагирует на черновик: `@bot запрос` в начале строки запускает inline-запрос.
     * Панель появляется только для inline-ботов: обычное упоминание `@user текст` её не открывает.
     * Вызывается на каждое изменение текста, поэтому сам запрос откладывается на 300 мс.
     */
    fun onInlineQueryTextChanged(text: String) {
        val parsed = parseInlineQuery(text)
        if (parsed == null) {
            dismissInlineQuery()
            return
        }
        val username = parsed.username
        val query = parsed.query
        val key = username.lowercase()
        if (inlineBotIds.containsKey(key) && inlineBotIds[key] == null) {
            dismissInlineQuery()
            return
        }
        val current = _inlineQuery.value
        val sameBot = current?.username.equals(username, ignoreCase = true)
        if (sameBot && current?.query == query) return

        inlineJob?.cancel()
        val generation = ++inlineGeneration
        // Тот же бот — обновляем запрос в уже открытой панели; другой адрес — прячем панель до проверки.
        _inlineQuery.value = if (sameBot) {
            current?.copy(query = query, loading = true, loadingMore = false, error = null)
        } else {
            null
        }
        inlineJob = viewModelScope.launch {
            delay(300)
            val botId = if (inlineBotIds.containsKey(key)) {
                inlineBotIds[key]
            } else {
                try {
                    repository.resolveInlineBot(username).also { inlineBotIds[key] = it }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Временный сбой не кэшируем: следующая правка текста проверит адрес снова.
                    if (generation != inlineGeneration) return@launch
                    _inlineQuery.value = null
                    return@launch
                }
            }
            if (generation != inlineGeneration) return@launch
            if (botId == null) {
                _inlineQuery.value = null
                return@launch
            }
            _inlineQuery.update { prev ->
                (prev ?: InlineQueryUiState(username = username, query = query)).copy(
                    username = username,
                    query = query,
                    botUserId = botId,
                    loading = true,
                )
            }
            try {
                val page = repository.inlineQuery(botUserId = botId, chatId = chatId, query = query)
                if (generation != inlineGeneration) return@launch
                _inlineQuery.update {
                    it?.copy(
                        loading = false,
                        queryId = page.queryId,
                        items = page.items,
                        nextOffset = page.nextOffset,
                        button = page.button,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation != inlineGeneration) return@launch
                _inlineQuery.update {
                    it?.copy(loading = false, error = e.message ?: tr("Не удалось получить результаты"))
                }
            }
        }
    }

    /** Следующая страница inline-результатов; каждая страница несёт свой queryId. */
    fun loadMoreInline() {
        val current = _inlineQuery.value ?: return
        val botId = current.botUserId ?: return
        if (current.loading || current.loadingMore || current.nextOffset.isEmpty()) return
        val generation = inlineGeneration
        _inlineQuery.update { it?.copy(loadingMore = true) }
        viewModelScope.launch {
            try {
                val page = repository.inlineQuery(
                    botUserId = botId,
                    chatId = chatId,
                    query = current.query,
                    offset = current.nextOffset,
                )
                if (generation != inlineGeneration) return@launch
                _inlineQuery.update { state ->
                    state?.copy(
                        loadingMore = false,
                        items = state.items + page.items,
                        nextOffset = page.nextOffset,
                        button = page.button ?: state.button,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation != inlineGeneration) return@launch
                _inlineQuery.update {
                    it?.copy(loadingMore = false, error = e.message ?: tr("Не удалось загрузить ещё"))
                }
            }
        }
    }

    /** Отправляет выбранный результат. true — сообщение создано, черновик можно очищать. */
    suspend fun sendInlineResultAwait(item: InlineResultItem, replyToId: Long? = null): Boolean {
        val current = _inlineQuery.value ?: return false
        if (current.sending) return false
        _inlineQuery.update { it?.copy(sending = true) }
        markFollowLatest()
        return try {
            repository.sendInlineQueryResult(
                chatId = chatId,
                queryId = item.queryId.takeIf { it != 0L } ?: current.queryId,
                resultId = item.id,
                replyToId = replyToId,
            )
            clearDraft()
            _inlineQuery.value = null
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _inlineQuery.update {
                it?.copy(sending = false, error = e.message ?: tr("Не удалось отправить результат"))
            }
            false
        }
    }

    /** Кнопка под результатами: запускает бота. Возвращает чат бота для перехода. */
    suspend fun startInlineBotAwait(parameter: String): Long? {
        val current = _inlineQuery.value ?: return null
        val botId = current.botUserId ?: return null
        return try {
            repository.startInlineBot(botUserId = botId, currentChatId = chatId, parameter = parameter)
                .also { _inlineQuery.value = null }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _inlineQuery.update { it?.copy(error = e.message ?: tr("Не удалось запустить бота")) }
            null
        }
    }

    fun dismissInlineQuery() {
        // Панель может быть ещё скрыта, пока проверяется адрес: отменяем и эту проверку.
        if (_inlineQuery.value == null && inlineJob?.isActive != true) return
        inlineJob?.cancel()
        inlineGeneration++
        _inlineQuery.value = null
    }

    private var searchJob: Job? = null
    private var moreJob: Job? = null
    private var jumpJob: Job? = null

    /** Новый запрос поиска по чату (с небольшой задержкой, пока пользователь печатает). */
    fun search(query: String) {
        searchJob?.cancel()
        moreJob?.cancel()
        val q = query.trim()
        if (q.isEmpty()) {
            _search.value = ChatSearchState()
            return
        }
        _search.value = ChatSearchState(query = q, loading = true)
        searchJob = viewModelScope.launch {
            delay(350)
            try {
                val page = repository.searchInChat(chatId, q)
                _search.value = ChatSearchState(
                    query = q,
                    ids = page.ids,
                    total = maxOf(page.total, page.ids.size),
                    index = if (page.ids.isEmpty()) -1 else 0,
                    notFound = page.ids.isEmpty(),
                    nextFrom = page.nextFromMessageId,
                )
                page.ids.firstOrNull()?.let { jumpTo(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.update { it.copy(loading = false) }
                _state.update { it.copy(error = e.message ?: tr("Не удалось выполнить поиск")) }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        moreJob?.cancel()
        _search.value = ChatSearchState()
    }

    /** К более старому результату (стрелка вверх). */
    fun searchOlder() {
        val s = _search.value
        if (s.ids.isEmpty()) return
        val next = s.index + 1
        if (next < s.ids.size) {
            selectResult(next)
            if (next >= s.ids.size - 3) loadMoreResults(selectNext = false)
        } else {
            loadMoreResults(selectNext = true)
        }
    }

    /** К более новому результату (стрелка вниз). */
    fun searchNewer() {
        val s = _search.value
        if (s.index > 0) selectResult(s.index - 1)
    }

    private fun selectResult(index: Int) {
        val id = _search.value.ids.getOrNull(index) ?: return
        _search.update { it.copy(index = index) }
        jumpTo(id)
    }

    private fun loadMoreResults(selectNext: Boolean) {
        val s = _search.value
        if (moreJob?.isActive == true || s.nextFrom == 0L || s.query.isEmpty()) return
        val q = s.query
        moreJob = viewModelScope.launch {
            try {
                val page = repository.searchInChat(chatId, q, fromMessageId = s.nextFrom)
                if (_search.value.query != q) return@launch
                _search.update { cur ->
                    cur.copy(
                        ids = (cur.ids + page.ids).distinct(),
                        total = maxOf(cur.total, page.total),
                        nextFrom = page.nextFromMessageId,
                    )
                }
                if (selectNext) {
                    val cur = _search.value
                    if (cur.index + 1 < cur.ids.size) selectResult(cur.index + 1)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: tr("Не удалось загрузить результаты")) }
            }
        }
    }

    /** Тап по анимированному эмодзи-сообщению: сообщаем TDLib для анимации/статистики. */
    fun clickAnimatedEmojiMessage(chatId: Long, messageId: Long) {
        if (chatId == 0L || messageId == 0L) return
        viewModelScope.launch {
            runCatching { repository.clickAnimatedEmojiMessage(chatId, messageId) }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    UiErrorReporter.report(e, tr("Не удалось открыть анимацию"))
                }
        }
    }

    /** Запрашивает расшифровку голосового сообщения; результат обновит пузырь через TDLib-update. */
    fun recognizeSpeech(chatId: Long, messageId: Long) {
        if (chatId == 0L || messageId == 0L) return
        viewModelScope.launch {
            runCatching { repository.recognizeSpeech(chatId, messageId) }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    UiErrorReporter.report(e, tr("Не удалось расшифровать голосовое"))
                }
        }
    }

    /** Догружает историю до сообщения [messageId] и просит экран прокрутить к нему. */
    fun jumpTo(messageId: Long) {
        jumpJob?.cancel()
        jumpJob = viewModelScope.launch {
            if (ensureLoaded(messageId)) _jump.value = messageId
            else _state.update { it.copy(error = tr("Сообщение слишком далеко в истории")) }
        }
    }

    /** Подгружает старые сообщения, пока нужное не окажется в списке (не больше 30 порций по 100). */
    private suspend fun ensureLoaded(messageId: Long): Boolean {
        _state.first { !it.loading }
        repeat(MAX_JUMP_ROUNDS) {
            val s = _state.value
            if (s.messages.any { it.id == messageId }) return true
            if (historyEnd || s.messages.isEmpty() || s.messages.last().id < messageId) return false
            try {
                if (!fetchOlder(100)) return false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return false
            }
        }
        return _state.value.messages.any { it.id == messageId }
    }

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var followLatestUntilMs: Long = 0L
    private val _scrollToBottom = MutableStateFlow(0L)
    val scrollToBottom: StateFlow<Long> = _scrollToBottom.asStateFlow()

    /** Запоминает, что пользователь отправил сообщение/команду и нужно докручивать до ответа бота. */
    fun markFollowLatest(durationMs: Long = 6_000L) {
        val until = android.os.SystemClock.elapsedRealtime() + durationMs
        if (until > followLatestUntilMs) followLatestUntilMs = until
        _scrollToBottom.update { it + 1L }
    }

    fun isFollowingLatest(): Boolean = android.os.SystemClock.elapsedRealtime() < followLatestUntilMs

    private val _stickers = MutableStateFlow<List<StickerItem>>(emptyList())
    val stickers: StateFlow<List<StickerItem>> = _stickers.asStateFlow()

    private var stickerJob: Job? = null

    /** Загружает стикеры по эмодзи/поисковому запросу для панели вложений. */
    fun loadStickers(query: String = "") {
        stickerJob?.cancel()
        stickerJob = viewModelScope.launch {
            runCatching { repository.loadStickers(query = query, chatId = chatId) }
                .onSuccess { _stickers.value = it }
                .onFailure { _state.update { cur -> cur.copy(error = it.message ?: tr("Не удалось загрузить стикеры")) } }
        }
    }

    private val _stickerSets = MutableStateFlow<List<StickerSetItem>>(emptyList())
    val stickerSets: StateFlow<List<StickerSetItem>> = _stickerSets.asStateFlow()

    private val _gifs = MutableStateFlow<List<GifItem>>(emptyList())
    val gifs: StateFlow<List<GifItem>> = _gifs.asStateFlow()

    private var stickerSetsJob: Job? = null

    fun loadStickerSets() {
        if (stickerSetsJob?.isActive == true) return
        stickerSetsJob = viewModelScope.launch {
            runCatching { repository.loadStickerSets() }
                .onSuccess { _stickerSets.value = it }
                .onFailure { error ->
                    _state.update { cur -> cur.copy(error = error.message ?: tr("Не удалось загрузить наборы стикеров")) }
                }
        }
    }

    /** setId == 0 — недавние и избранные. */
    fun openStickerSet(setId: Long) {
        stickerJob?.cancel()
        stickerJob = viewModelScope.launch {
            runCatching {
                if (setId == 0L) repository.loadRecentStickers() else repository.loadStickerSetStickers(setId)
            }.onSuccess { _stickers.value = it }
                .onFailure { _state.update { cur -> cur.copy(error = it.message ?: tr("Не удалось загрузить стикеры")) } }
        }
    }

    private var gifsJob: Job? = null

    fun loadGifs() {
        // Avoid overlapping TDLib requests when the user switches tabs quickly.
        if (gifsJob?.isActive == true) return
        gifsJob = viewModelScope.launch {
            runCatching { repository.loadSavedGifs() }
                .onSuccess { _gifs.value = it }
                .onFailure { error ->
                    _state.update { cur -> cur.copy(error = error.message ?: tr("Не удалось загрузить GIF")) }
                }
        }
    }

    fun sendGif(gif: GifItem) = sendMedia { repository.sendAnimationById(chatId, gif) }

    private val _senders = MutableStateFlow<Map<Long, SenderInfo>>(emptyMap())

    /** Авторы сообщений (ключ — id пользователя или чата), подгружаются по мере показа. */
    val senders: StateFlow<Map<Long, SenderInfo>> = _senders.asStateFlow()
    private val requestedSenders = HashSet<Long>()

    private val _replies = MutableStateFlow<Map<String, ReplyPreview>>(emptyMap())

    /** Превью оригиналов для цитат: chatId + messageId оригинала -> автор и текст. */
    val replies: StateFlow<Map<String, ReplyPreview>> = _replies.asStateFlow()
    private val requestedReplies = HashSet<String>()

    fun ensureReply(ref: ReplyRef) {
        val key = "${ref.chatId}:${ref.messageId}"
        if (!requestedReplies.add(key)) return
        viewModelScope.launch {
            val preview = repository.replyPreview(ref)
            _replies.update { it + (key to preview) }
        }
    }

    fun ensureSender(key: Long) {
        if (!requestedSenders.add(key)) return
        viewModelScope.launch {
            repository.sender(key)?.let { info -> _senders.update { it + (key to info) } }
        }
    }

    /** Открывает профиль автора: для пользователя сначала создаёт личный чат. */
    fun openSender(key: Long, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                onReady(if (key > 0) repository.openPrivateChat(key) else key)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    private var olderJob: Job? = null
    private var historyEnd = false
    private var olderEmptyCount = 0

    /** Удалённые сообщения из архива шпиона; в список попадают по мере подгрузки истории. */
    private var deletedStore: List<MessageItem> = emptyList()

    private fun deletedFrom(lowBound: Long) = deletedStore.filter { it.id >= lowBound }

    private val olderMutex = Mutex()

    /** Подгружает порцию сообщений старше самого старого из загруженных; false — загружать нечего. */
    private suspend fun fetchOlder(limit: Int): Boolean = olderMutex.withLock {
        val s = _state.value
        if (historyEnd || s.loading || s.messages.isEmpty()) return@withLock false
        val oldestId = s.messages.last().id
        _state.update { it.copy(loadingOlder = true) }
        try {
            val older = repository.loadOlder(chatId, oldestId, limit)
            if (older.isEmpty()) {
                olderEmptyCount++
                if (olderEmptyCount >= 2) historyEnd = true
            } else {
                olderEmptyCount = 0
            }
            val low = if (older.isEmpty()) 0L else older.minOf { it.id }
            _state.update { cur ->
                val merged = mergeAndOrderChatMessages(cur.messages + older.asReversed() + deletedFrom(low))
                cur.copy(messages = merged)
            }
            older.isNotEmpty()
        } finally {
            _state.update { it.copy(loadingOlder = false) }
        }
    }

    /** Подгружает сообщения старше самого старого из загруженных. */
    fun loadOlder() {
        val s = _state.value
        if (olderJob?.isActive == true || historyEnd || s.loading || s.messages.isEmpty()) return
        olderJob = viewModelScope.launch {
            try {
                fetchOlder(40)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    init {
        repository.checkStorage()
        viewModelScope.launch {
            val commands = repository.botCommands(chatId)
            if (commands.isNotEmpty()) _state.update { it.copy(botCommands = commands) }
        }
        viewModelScope.launch {
            repository.botMenuButton(chatId)?.let { menu -> _state.update { it.copy(botMenu = menu) } }
        }
        // Сначала подписываемся на новые сообщения, потом грузим историю — чтобы ничего не потерять.
        viewModelScope.launch {
            repository.incomingFor(chatId).collect { message ->
                _state.update { s ->
                    // Дедупликация в пределах своего класса: pending (id=0) — по временному ключу,
                    // реальные — по серверному id (в т.ч. если уже вставлены после подтверждения отправки).
                    val duplicate = if (message.id == 0L) {
                        s.messages.any { it.id == 0L && it.itemKey == message.itemKey }
                    } else {
                        s.messages.any { it.id == message.id }
                    }
                    if (duplicate) s else s.copy(messages = listOf(message) + s.messages)
                }
                if (!message.isOutgoing) {
                    when {
                        message.removesKeyboard -> _replyKeyboard.value = null
                        message.replyKeyboard != null -> _replyKeyboard.value = message.replyKeyboard to message.id
                    }
                    repository.markRead(chatId, listOf(message.id))
                }
            }
        }
        viewModelScope.launch {
            repository.replyMarkupEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.map {
                            if (it.id == event.messageId) {
                                it.copy(
                                    buttons = event.buttons,
                                    replyKeyboard = event.replyKeyboard,
                                    removesKeyboard = event.removed,
                                )
                            } else it
                        },
                    )
                }
                val cur = _replyKeyboard.value
                if (cur != null && cur.second == event.messageId) {
                    _replyKeyboard.value = if (event.removed || event.replyKeyboard == null) null else (event.replyKeyboard to event.messageId)
                } else if (!event.removed && event.replyKeyboard != null) {
                    _replyKeyboard.value = event.replyKeyboard to event.messageId
                }
            }
        }
        viewModelScope.launch {
            repository.chatReplyKeyboardEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                _replyKeyboard.value = if (event.removed || event.keyboard == null) null else (event.keyboard to event.messageId)
            }
        }
        // Отправленное сообщение получает настоящий id вместо временного — иначе правка/удаление/ответ
        // уходят по старому id и TDLib отвечает «Message not found» (заметно в «Избранном»).
        viewModelScope.launch {
            repository.sendSucceeded.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    val prev = s.messages.firstOrNull {
                        it.itemKey == event.oldMessageId || it.id == event.oldMessageId
                    } ?: return@update s
                    val stabilized = event.message.copy(stableKey = prev.itemKey)
                    // Pending-сообщения имеют id=0: сортировка по id унесла бы их в начало истории.
                    // Убираем и pending, и возможный дубль с уже реальным id того же сообщения.
                    val replaced = s.messages.mapNotNull {
                        if (it.itemKey == prev.itemKey || it.id == event.oldMessageId ||
                            it === prev || it.id == stabilized.id
                        ) null else it
                    } + stabilized
                    s.copy(messages = replaced.sortedByDescending { if (it.id == 0L) Long.MAX_VALUE else it.id })
                }
            }
        }
        // Неудачная отправка должна быть видна сразу, а не висеть «часиками» до перезахода в чат.
        viewModelScope.launch {
            repository.sendFailed.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    val prev = s.messages.firstOrNull {
                        it.itemKey == event.oldMessageId || it.id == event.oldMessageId
                    } ?: return@update s
                    val failed = event.message.copy(stableKey = prev.itemKey)
                    s.copy(
                        messages = s.messages.map {
                            if (it.itemKey == prev.itemKey || it.id == event.oldMessageId) failed else it
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.deletions.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.filterNot { it.id in event.removedIds },
                        deletedIds = s.deletedIds + event.keptIds,
                        vanishingIds = s.vanishingIds - event.removedIds,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.contentUpdates.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.map {
                            if (it.id == event.messageId) {
                                it.copy(
                                    text = event.text,
                                    media = event.media ?: it.media,
                                    mediaAlbum = event.mediaAlbum.ifEmpty { it.mediaAlbum },
                                    summary = event.summary,
                                    poll = event.poll ?: it.poll,
                                    emojis = event.emojis,
                                    links = event.links,
                                    location = event.location ?: it.location,
                                    styles = event.styles,
                                )
                            } else it
                        },
                        edits = if (event.oldText == null) s.edits else
                            s.edits + (event.messageId to (s.edits[event.messageId].orEmpty() + EditRecord(event.oldText, event.at))),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.pollEvents.collect { event ->
                val poll = event.poll
                _state.update { s ->
                    if (s.messages.none { it.poll?.id == poll.id }) s
                    else s.copy(
                        messages = s.messages.map {
                            if (it.poll?.id == poll.id) it.copy(poll = poll, summary = "📊 ${poll.question}") else it
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.typingEvents.collect { e ->
                if (e.chatId != chatId) return@collect
                typingJobs.remove(e.userId)?.cancel()
                if (e.label == null) {
                    typingNow.remove(e.userId)
                } else {
                    typingNow[e.userId] = e.label
                    // Telegram сам не присылает «стоп» при тайм-ауте: гасим через 6 с.
                    typingJobs[e.userId] = viewModelScope.launch {
                        delay(6_000)
                        typingNow.remove(e.userId)
                        publishTyping()
                    }
                }
                publishTyping()
            }
        }
        viewModelScope.launch {
            repository.reactionEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    s.copy(
                        messages = s.messages.map {
                            if (it.id == event.messageId) {
                                it.copy(
                                    reactions = event.reactions,
                                    viewCount = maxOf(it.viewCount, event.viewCount),
                                )
                            } else it
                        },
                    )
                }
            }
        }
        refreshPinned()
        viewModelScope.launch {
            repository.pinEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                // Точечно, без перезагрузки всего списка: поиск закреплённых бывает неполным или приходит
                // не по порядку, и тогда закреплённые «пропадали» или открепляли сами себя.
                if (event.isPinned) {
                    unpinnedByEvent.remove(event.messageId)
                    launch {
                        val item = repository.pinnedItem(chatId, event.messageId) ?: return@launch
                        _state.update { s ->
                            if (s.pinned.any { it.id == item.id } || item.id in unpinnedByEvent) s
                            else s.copy(pinned = (s.pinned + item).sortedByDescending { it.id })
                        }
                    }
                } else {
                    unpinnedByEvent += event.messageId
                    _state.update { s -> s.copy(pinned = s.pinned.filterNot { it.id == event.messageId }) }
                }
            }
        }
        viewModelScope.launch {
            repository.deletions.collect { event ->
                if (event.chatId == chatId && _state.value.pinned.any { it.id in event.removedIds }) {
                    _state.update { s -> s.copy(pinned = s.pinned.filterNot { it.id in event.removedIds }) }
                }
            }
        }
        viewModelScope.launch {
            repository.readEvents.collect { event ->
                if (event.chatId != chatId) return@collect
                _state.update { s ->
                    val fresh = s.messages
                        .filter { it.isOutgoing && it.id <= event.lastMessageId && it.id !in s.readAt }
                        .associate { it.id to event.at }
                    s.copy(readAt = s.readAt + fresh)
                }
            }
        }
        viewModelScope.launch {
            runCatching { repository.blockedUserIds() }.onSuccess { ids ->
                _state.update { it.copy(blockedUserIds = ids) }
            }
        }
        loadJob = viewModelScope.launch { loadInitial() }
    }

    /** Перезагружает историю текущей области: тема форума, ветка комментариев или фильтр «Избранного». */
    private suspend fun loadInitial() {
        try {
            coroutineScope {
                val infoDef = async { repository.getChatInfo(chatId, viaThread = threadId != 0L) }
                val quickDef = async { repository.defaultQuickReaction() }
                val localDef = async { runCatching { repository.loadLocalHistory(chatId) }.getOrDefault(emptyList()) }
                val remoteDef = async {
                    withTimeoutOrNull(HISTORY_TIMEOUT_MS) { runCatching { repository.loadHistory(chatId) }.getOrNull() }
                        ?: withTimeoutOrNull(HISTORY_TIMEOUT_MS * 2) { repository.loadHistory(chatId) }
                }
                val lastReadDef = async { repository.getLastReadOutboxMessageId(chatId) }

                val chatInfo = infoDef.await()
                val quick = quickDef.await()
                val localHistory = localDef.await()
                val lastRead = lastReadDef.await()
                val snapshot = repository.spySnapshot(chatId)
                deletedStore = snapshot.deleted

                fun applySnapshot(history: List<MessageItem>, finishLoading: Boolean) {
                    val low = if (history.size < 50) 0L else history.minOf { it.id }
                    val initialReadAt = snapshot.readAt + if (lastRead > 0L) {
                        history.filter { it.isOutgoing && it.id <= lastRead }.associate { it.id to it.date }
                    } else emptyMap()
                    _state.update { s ->
                        // Живые обновления (редакции, реакции, прочтения) должны перебивать
                        // только что подгруженную историю, а не наоборот.
                        val merged = mergeAndOrderChatMessages(s.messages + history.asReversed() + deletedFrom(low))
                        s.copy(
                            title = chatInfo.title,
                            messages = merged,
                            loading = if (finishLoading) false else s.loading,
                            canSendMessages = chatInfo.canSendMessages,
                            isChannel = chatInfo.isChannel,
                            isGroup = chatInfo.isGroup,
                            isBot = chatInfo.isBot,
                            isSecret = chatInfo.isSecret,
                            avatarFileId = chatInfo.avatarFileId,
                            canJoin = chatInfo.canJoin,
                            canDeleteForAll = chatInfo.canDeleteForAll,
                            paidMessageStars = chatInfo.paidMessageStars,
                            emojiStatusId = chatInfo.emojiStatusId,
                            unreadMentions = chatInfo.unreadMentions,
                            unreadReactions = chatInfo.unreadReactions,
                            unreadPollVotes = chatInfo.unreadPollVotes,
                            quickReaction = quick,
                            deletedIds = s.deletedIds + deletedFrom(low).map { it.id },
                            edits = snapshot.edits + s.edits,
                            readAt = initialReadAt + s.readAt,
                        )
                    }
                }

                // Если локальный кеш TDLib уже содержит сообщения, показываем их сразу без спиннера.
                if (localHistory.isNotEmpty()) {
                    applySnapshot(localHistory, finishLoading = true)
                } else {
                    _state.update { s ->
                        s.copy(
                            title = chatInfo.title,
                            canSendMessages = chatInfo.canSendMessages,
                            isChannel = chatInfo.isChannel,
                            isGroup = chatInfo.isGroup,
                            isBot = chatInfo.isBot,
                            isSecret = chatInfo.isSecret,
                            avatarFileId = chatInfo.avatarFileId,
                            canJoin = chatInfo.canJoin,
                            canDeleteForAll = chatInfo.canDeleteForAll,
                            paidMessageStars = chatInfo.paidMessageStars,
                            emojiStatusId = chatInfo.emojiStatusId,
                            unreadMentions = chatInfo.unreadMentions,
                            unreadReactions = chatInfo.unreadReactions,
                            unreadPollVotes = chatInfo.unreadPollVotes,
                            quickReaction = quick,
                        )
                    }
                }

                // Статус/число участников подгружаем параллельно, не задерживая вывод ленты сообщений.
                launch {
                    runCatching { repository.loadProfileDetails(chatId) }.onSuccess { details ->
                        _state.update {
                            it.copy(
                                subtitle = details.subtitle,
                                isOnline = details.subtitle.contains(tr("в сети")),
                            )
                        }
                    }
                }

                val remoteHistory = remoteDef.await()
                if (remoteHistory == null) {
                    if (localHistory.isEmpty()) {
                        _state.update { it.copy(title = chatInfo.title, loading = false, error = tr("Не удалось загрузить историю")) }
                    }
                    return@coroutineScope
                }

                applySnapshot(remoteHistory, finishLoading = true)
                val activeFromHistory = activeReplyKeyboard(remoteHistory.asReversed())
                _replyKeyboard.value = activeFromHistory
                if (activeFromHistory == null && chatInfo.isBot) {
                    launch {
                        repository.activeChatReplyKeyboard(chatId)?.let { ev ->
                            if (!ev.removed && ev.keyboard != null) _replyKeyboard.value = ev.keyboard to ev.messageId
                        }
                    }
                }
                repository.markRead(chatId, remoteHistory.filter { !it.isOutgoing }.map { it.id })
                if (initialMessageId != 0L) {
                    // Даём списку примениться и закончить стартовую прокрутку вниз.
                    delay(250)
                    jumpTo(initialMessageId)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(loading = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
        }
    }

    /** Чаты для выбора адресата при пересылке. */
    val chats get() = repository.chats

    /**
     * Действие с одним и тем же сценарием повтора. Успех показывается коротким
     * подтверждением, ошибка — общим диалогом с объяснением, деталями и повтором.
     */
    private fun action(notice: String? = null, errorTitle: String = tr("Не удалось выполнить действие"), block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (notice != null) _state.update { it.copy(notice = notice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiErrorReporter.report(e, errorTitle, retry = { action(notice, errorTitle, block) })
            }
        }
    }

    /** Тап по реакции: если она уже моя — снимаем, иначе ставим. */
    fun react(messageId: Long, emoji: String) {
        val mine = _state.value.messages.firstOrNull { it.id == messageId }
            ?.reactions?.any { it.emoji == emoji && it.chosen } == true
        action { repository.react(chatId, messageId, emoji, remove = mine) }
    }

    /** Эмодзи-реакции, доступные для сообщения; пустой список — использовать набор по умолчанию. */
    suspend fun availableReactions(messageId: Long): List<String> =
        repository.availableReactions(chatId, messageId)

    suspend fun availableReactionsInfo(messageId: Long) =
        repository.availableReactionsInfo(chatId, messageId)

    private val _customEmojiSets = MutableStateFlow<List<StickerSetFull>>(emptyList())
    val customEmojiSets: StateFlow<List<StickerSetFull>> = _customEmojiSets.asStateFlow()
    private var customEmojiSetsLoaded = false

    fun loadCustomEmojiSets() {
        if (customEmojiSetsLoaded) return
        customEmojiSetsLoaded = true
        viewModelScope.launch {
            runCatching { repository.loadCustomEmojiSets() }
                .onSuccess { _customEmojiSets.value = it }
                .onFailure { customEmojiSetsLoaded = false }
        }
    }

    /**
     * Возвращает true только после успешной правки: при ошибке текст остаётся в композере.
     * [caption] = true — правится подпись к медиа (пустая подпись допустима и удаляет её).
     */
    suspend fun editAwait(
        messageId: Long,
        text: String,
        customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan> = emptyList(),
        caption: Boolean = false,
    ): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && !caption) return false
        val shiftedEmojis = shiftCustomEmojis(text, trimmed, customEmojis)
        return try {
            if (caption) {
                repository.editCaption(chatId, messageId, trimmed, customEmojis = shiftedEmojis)
            } else {
                repository.editText(chatId, messageId, trimmed, customEmojis = shiftedEmojis)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = e.message ?: tr("Не удалось изменить сообщение")) }
            false
        }
    }

    fun edit(
        messageId: Long,
        text: String,
        customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan> = emptyList(),
        caption: Boolean = false,
    ) {
        viewModelScope.launch { editAwait(messageId, text, customEmojis, caption) }
    }

    private var lastTypingAt = 0L

    /** Сообщает собеседнику, что пользователь печатает; не чаще раза в 4 секунды. */
    fun notifyTyping() {
        if (!_state.value.canSendMessages) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastTypingAt < 4_000L) return
        lastTypingAt = now
        viewModelScope.launch { runCatching { repository.sendTyping(chatId) } }
    }

    /** Сбрасывает статус «печатает…», когда поле ввода очищено или сообщение отправлено. */
    fun cancelTyping() {
        if (lastTypingAt == 0L) return
        lastTypingAt = 0L
        viewModelScope.launch { runCatching { repository.sendTyping(chatId, cancel = true) } }
    }

    /** Удаление с анимацией: сперва пузырь плавно растворяется, затем сообщение уходит и список сдвигается. */
    fun delete(messageId: Long, revoke: Boolean = true) = deleteBatch(listOf(messageId), revoke = revoke)

    fun deleteBatch(messageIds: List<Long>, revoke: Boolean = true) {
        val ids = messageIds.distinct()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(vanishingIds = it.vanishingIds + ids) }
            delay(VANISH_MS.toLong())
            try {
                repository.deleteMessages(chatId, ids, revoke = revoke)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        vanishingIds = it.vanishingIds - ids.toSet(),
                        error = e.message ?: tr("Не удалось выполнить действие"),
                    )
                }
            }
        }
    }

    fun clearHistory(revoke: Boolean = false) = action(tr("История очищена")) {
        repository.clearHistory(chatId, revoke = revoke)
        _state.update { it.copy(messages = emptyList(), pinned = emptyList()) }
    }

    fun dismissReplyKeyboard(messageId: Long) {
        _replyKeyboard.value = null
        _state.update { s ->
            s.copy(
                messages = s.messages.map {
                    if (it.id == messageId) it.copy(replyKeyboard = null, removesKeyboard = true) else it
                },
            )
        }
        viewModelScope.launch { repository.deleteReplyMarkup(chatId, messageId) }
    }

    fun sendOwnContact() = sendMedia { repository.sendOwnContact(chatId) }

    suspend fun botUsername(userId: Long): String? = repository.chatUsername(userId)

    fun pin(messageId: Long) = action("Сообщение закреплено") { repository.pinMessage(chatId, messageId) }

    fun unpin(messageId: Long) = action("Сообщение откреплено") { repository.unpinMessage(chatId, messageId) }

    fun unpinAll() = action(tr("Все сообщения откреплены")) {
        repository.unpinAllMessages(chatId)
        unpinnedByEvent.addAll(_state.value.pinned.map { it.id })
        _state.update { it.copy(pinned = emptyList()) }
    }

    /** Начальная загрузка закреплённых; дальше список меняется только событиями (см. pinEvents). */
    private fun refreshPinned() {
        viewModelScope.launch {
            var loaded: List<PinnedItem>? = null
            // Поиск закреплённых иногда падает или возвращает пусто, пока TDLib не готов: пробуем несколько раз.
            for (attempt in 0 until 3) {
                val list = runCatching { repository.loadPinned(chatId) }.getOrNull()
                if (list != null && (list.isNotEmpty() || attempt == 2)) { loaded = list; break }
                if (list != null) loaded = list
                delay(800L * (attempt + 1))
            }
            val fresh = loaded ?: return@launch
            _state.update { s ->
                // Объединяем с тем, что уже добавили события за время загрузки, и убираем открепленное событиями.
                val merged = (fresh.filterNot { it.id in unpinnedByEvent } + s.pinned)
                    .distinctBy { it.id }
                    .filterNot { it.id in unpinnedByEvent }
                    .sortedByDescending { it.id }
                s.copy(pinned = merged)
            }
        }
    }

    /** Публичная ссылка на сообщение; null — недоступна (приватный чат и т.п.). */
    suspend fun messageLink(messageId: Long): String? = repository.messageLink(chatId, messageId)

    fun forward(messageId: Long, toChatId: Long, removeSender: Boolean = false) =
        forwardBatch(listOf(messageId), toChatId, removeSender = removeSender)

    fun forwardBatch(messageIds: List<Long>, toChatId: Long, removeSender: Boolean = false) =
        action(tr("Сообщение переслано")) {
            repository.forwardMessages(toChatId, chatId, messageIds, removeSender = removeSender)
        }

    fun forwardToSaved(messageIds: List<Long>) =
        action(tr("Сохранено в Избранное")) {
            repository.forwardToSaved(chatId, messageIds)
        }

    fun reportMessage(messageId: Long) =
        action(tr("Жалоба отправлена")) {
            repository.reportMessage(chatId, messageId)
        }

    /** Покупка платного медиа; возвращает true после успешного платежа. */
    suspend fun buyPaidMedia(messageId: Long): Boolean {
        return try {
            repository.buyPaidMedia(chatId, messageId)
            // Не ждём updateMessageContent: сразу показываем открытое медиа.
            repository.freshMessage(chatId, messageId)?.let { fresh ->
                _state.update { s ->
                    s.copy(messages = s.messages.map { if (it.id == messageId) fresh else it })
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = e.message ?: tr("Не удалось купить медиа")) }
            false
        }
    }

    suspend fun loadReadInfo(messageId: Long) =
        repository.loadMessageReadInfo(chatId, messageId, isGroup = _state.value.isGroup)

    fun quickReact(messageId: Long) = react(messageId, _state.value.quickReaction)

    fun translate(message: MessageItem, languageCode: String) {
        val text = message.text.trim()
        if (text.isEmpty() || message.id in _state.value.translatingIds) return
        _state.update { it.copy(translatingIds = it.translatingIds + message.id) }
        viewModelScope.launch {
            try {
                val translated = repository.translateMessage(text, languageCode)
                _state.update { s ->
                    s.copy(
                        translations = s.translations + (message.id to translated),
                        translatingIds = s.translatingIds - message.id,
                    )
                }
            } catch (e: Exception) {
                _state.update { s ->
                    s.copy(
                        translatingIds = s.translatingIds - message.id,
                        error = e.message ?: tr("Не удалось перевести сообщение"),
                    )
                }
            }
        }
    }

    fun hideTranslation(messageId: Long) {
        _state.update { it.copy(translations = it.translations - messageId) }
    }

    /** Участники группы для подсказки упоминания «@». */
    suspend fun searchMentions(query: String) = repository.searchMentions(chatId, query)

    private val _scheduled = MutableStateFlow<List<ScheduledItem>>(emptyList())

    /** Запланированные сообщения этого чата (обновляются через [refreshScheduled]). */
    val scheduled: StateFlow<List<ScheduledItem>> = _scheduled.asStateFlow()

    fun refreshScheduled() = action { _scheduled.value = repository.scheduledMessages(chatId) }

    /** Планирует отправку и возвращает true только после успеха. */
    suspend fun sendScheduledAwait(
        text: String,
        schedule: SendSchedule,
        replyToId: Long? = null,
        mentions: Map<String, Long> = emptyMap(),
        customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan> = emptyList(),
        replyQuote: String? = null,
    ): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        // Как в send(): сдвигаем премиум-эмодзи на обрезанные ведущие пробелы.
        val leadTrim = text.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
        val shiftedEmojis = if (leadTrim == 0) customEmojis else customEmojis.mapNotNull { e ->
            val start = e.offset - leadTrim
            if (start < 0 || start + e.length > trimmed.length) null else e.copy(offset = start)
        }
        return try {
            repository.sendText(
                chatId, trimmed, replyToId, mentions = mentions,
                customEmojis = shiftedEmojis, schedule = schedule, replyQuote = replyQuote,
            )
            _scheduled.value = repository.scheduledMessages(chatId)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = e.message ?: tr("Не удалось запланировать сообщение")) }
            false
        }
    }

    fun sendScheduled(
        text: String,
        schedule: SendSchedule,
        replyToId: Long? = null,
        mentions: Map<String, Long> = emptyMap(),
        customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan> = emptyList(),
        replyQuote: String? = null,
    ) {
        viewModelScope.launch {
            sendScheduledAwait(text, schedule, replyToId, mentions, customEmojis, replyQuote)
        }
    }

    fun deleteScheduled(messageId: Long) = action {
        repository.deleteScheduled(chatId, messageId)
        _scheduled.value = repository.scheduledMessages(chatId)
    }

    fun sendScheduledNow(messageId: Long) = action {
        repository.sendScheduledNow(chatId, messageId)
        _scheduled.value = repository.scheduledMessages(chatId)
    }

    fun rescheduleMessage(messageId: Long, schedule: SendSchedule) = action {
        repository.rescheduleMessage(chatId, messageId, schedule)
        _scheduled.value = repository.scheduledMessages(chatId)
    }

    /**
     * Отправляет текст и возвращает true только после успеха. Вызывающий очищает композер
     * по true: при ошибке текст, эмодзи и режим reply/edit остаются на месте.
     */
    suspend fun sendAwait(
        text: String,
        replyToId: Long? = null,
        mentions: Map<String, Long> = emptyMap(),
        customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan> = emptyList(),
        replyQuote: String? = null,
        silent: Boolean = false,
        effectId: Long = 0L,
    ): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val shiftedEmojis = shiftCustomEmojis(text, trimmed, customEmojis)
        markFollowLatest()
        return try {
            repository.sendText(
                chatId = chatId,
                rawText = trimmed,
                replyToId = replyToId,
                mentions = mentions,
                customEmojis = shiftedEmojis,
                replyQuote = replyQuote,
                silent = silent,
                effectId = effectId,
            )
            // Режим призрака: сообщения читаем только когда пользователь сам что-то делает в чате.
            if (settings.ghost.value.enabled && settings.ghost.value.readOnAction) {
                val unread = _state.value.messages.filter { !it.isOutgoing }.take(50).map { it.id }
                repository.markRead(chatId, unread, force = true)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UiErrorReporter.report(
                e,
                tr("Не удалось отправить сообщение"),
                retry = {
                    viewModelScope.launch {
                        sendAwait(text, replyToId, mentions, customEmojis, replyQuote, silent, effectId)
                    }
                },
            )
            false
        }
    }

    fun readAllMentions() = action(tr("Упоминания отмечены прочитанными")) {
        repository.readAllChatMentions(chatId)
        _state.update { it.copy(unreadMentions = 0) }
    }

    fun readAllReactions() = action(tr("Реакции отмечены прочитанными")) {
        repository.readAllChatReactions(chatId)
        _state.update { it.copy(unreadReactions = 0) }
    }

    fun readAllPollVotes() = action(tr("Голоса в опросах отмечены прочитанными")) {
        repository.readAllChatPollVotes(chatId)
        _state.update { it.copy(unreadPollVotes = 0) }
    }

    /** Повторная отправка сообщения, которое не ушло (TDLib: resendMessages). */
    fun resend(messageId: Long) {
        viewModelScope.launch {
            try {
                repository.resendMessages(chatId, listOf(messageId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiErrorReporter.report(e, tr("Не удалось отправить сообщение"), retry = { resend(messageId) })
            }
        }
    }

    fun send(
        text: String,
        replyToId: Long? = null,
        mentions: Map<String, Long> = emptyMap(),
        customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan> = emptyList(),
        replyQuote: String? = null,
        silent: Boolean = false,
        effectId: Long = 0L,
    ) {
        viewModelScope.launch {
            sendAwait(text, replyToId, mentions, customEmojis, replyQuote, silent, effectId)
        }
    }

    fun sendPhoto(path: String, caption: String = "") = sendMedia { repository.sendPhoto(chatId, path, caption) }

    fun sendPhotoAlbum(paths: List<String>, caption: String = "") =
        sendMedia { repository.sendPhotoAlbum(chatId, paths, caption) }

    fun sendDocument(path: String, caption: String = "") = sendMedia { repository.sendDocument(chatId, path, caption) }

    fun sendVideo(path: String, caption: String = "") = sendMedia { repository.sendVideoFile(chatId, path, caption) }

    /** Несколько файлов разом: пачками по 10 (лимит Telegram на альбом), по порядку выбора. */
    fun sendDocuments(paths: List<String>) = sendMedia {
        paths.chunked(10).forEach { chunk ->
            if (chunk.size == 1) repository.sendDocument(chatId, chunk[0]) else repository.sendDocumentAlbum(chatId, chunk)
        }
    }

    /** Несколько фото разом: альбомами по 10. */
    fun sendPhotos(paths: List<String>) = sendMedia {
        paths.chunked(10).forEach { chunk ->
            if (chunk.size == 1) repository.sendPhoto(chatId, chunk[0]) else repository.sendPhotoAlbum(chatId, chunk)
        }
    }

    /** Несколько гифок разом: каждая отдельным сообщением. */
    fun sendAnimations(paths: List<String>) = sendMedia {
        paths.forEach { repository.sendAnimation(chatId, it) }
    }

    fun sendPoll(question: String, options: List<String>, anonymous: Boolean, multiple: Boolean) =
        sendMedia { repository.sendPoll(chatId, question, options, anonymous, multiple) }

    fun sendLocation(latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int = 0) =
        sendMedia { repository.sendLocation(chatId, latitude, longitude, accuracy, livePeriod) }

    /** Останавливает свою трансляцию геопозиции в сообщении [messageId]. */
    fun stopLiveLocation(messageId: Long) = sendMedia { repository.stopLiveLocation(chatId, messageId) }

    /** Включает обновление активных трансляций геопозиции (если они есть), пока приложение открыто. */
    fun ensureLiveLocation() = repository.liveLocation.ensureRunning()

    fun sendVoice(path: String, duration: Int, replyToId: Long? = null) =
        sendMedia { repository.sendVoice(chatId, path, duration, replyToId) }

    fun sendVideoNote(path: String, duration: Int, length: Int, replyToId: Long? = null) =
        sendMedia { repository.sendVideoNote(chatId, path, duration, length, replyToId) }

    fun sendAnimation(path: String, width: Int = 0, height: Int = 0, duration: Int = 0, caption: String = "") =
        sendMedia { repository.sendAnimation(chatId, path, width, height, duration, caption) }

    fun sendSticker(sticker: StickerItem) =
        sendMedia { repository.sendSticker(chatId, sticker.fileId, sticker.width, sticker.height, sticker.emoji) }

    fun sendStickerFile(path: String) =
        sendMedia { repository.sendStickerFile(chatId, path) }

    private fun sendMedia(block: suspend () -> Unit) {
        markFollowLatest()
        viewModelScope.launch {
            try {
                block()
                if (settings.ghost.value.enabled && settings.ghost.value.readOnAction) {
                    val unread = _state.value.messages.filter { !it.isOutgoing }.take(50).map { it.id }
                    repository.markRead(chatId, unread, force = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiErrorReporter.report(
                    e,
                    tr("Не удалось отправить файл"),
                    retry = { sendMedia(block) },
                )
            }
        }
    }

    /** Скрывает сообщения пользователя (теневой бан), имя берём из Telegram. */
    fun shadowBan(userId: Long) {
        viewModelScope.launch {
            settings.addShadowBan(userId, repository.userName(userId))
        }
    }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    suspend fun votePoll(messageId: Long, optionIds: List<Int>) = repository.votePoll(chatId, messageId, optionIds)

    suspend fun stopPoll(messageId: Long) = repository.stopPoll(chatId, messageId)

    suspend fun pollVoters(messageId: Long, optionId: Int, offset: Int, limit: Int = 50) =
        repository.pollVoters(chatId, messageId, optionId, offset, limit)

    // ── Публичные репосты поста канала ──

    private val _publicForwards = MutableStateFlow<PublicForwardsUiState?>(null)
    /** Открытый лист «Публикации»; null — лист закрыт. */
    val publicForwards: StateFlow<PublicForwardsUiState?> = _publicForwards.asStateFlow()

    private val _availableEffects = MutableStateFlow<List<MessageEffectInfo>>(emptyList())
    /** Доступные эффекты сообщений (эмодзи и признак Premium). */
    val availableEffects: StateFlow<List<MessageEffectInfo>> = _availableEffects.asStateFlow()
    private var effectsLoading = false

    /** Загружает доступные эффекты сообщений; повторный вызов во время загрузки игнорируется. */
    fun loadMessageEffects() {
        if (effectsLoading || _availableEffects.value.isNotEmpty()) return
        effectsLoading = true
        viewModelScope.launch {
            val ids = repository.availableMessageEffects.value.take(40)
            val effects = ids.mapNotNull { id ->
                try {
                    repository.loadMessageEffect(id)?.let { e ->
                        MessageEffectInfo(id = e.id, emoji = e.emoji, isPremium = e.isPremium)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            _availableEffects.value = effects
            effectsLoading = false
        }
    }

    private var publicForwardsJob: Job? = null
    private var publicForwardsMessageId = 0L

    fun openPublicForwards(messageId: Long) {
        publicForwardsJob?.cancel()
        publicForwardsMessageId = messageId
        _publicForwards.value = PublicForwardsUiState(messageId = messageId)
        publicForwardsJob = viewModelScope.launch {
            try {
                if (!repository.canGetMessageStatistics(chatId, messageId)) {
                    _publicForwards.value = null
                    _state.update { it.copy(error = tr("У этого поста нет доступной статистики")) }
                    return@launch
                }
                val page = repository.messagePublicForwards(chatId, messageId)
                _publicForwards.value = PublicForwardsUiState(
                    messageId = messageId,
                    loading = false,
                    total = page.total,
                    items = page.items,
                    nextOffset = page.nextOffset,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publicForwards.value = PublicForwardsUiState(
                    messageId = messageId,
                    loading = false,
                    error = e.message ?: tr("Не удалось загрузить публикации"),
                )
            }
        }
    }

    fun loadMorePublicForwards() {
        val current = _publicForwards.value ?: return
        if (current.loading || current.loadingMore || current.nextOffset.isEmpty()) return
        val messageId = publicForwardsMessageId
        _publicForwards.update { it?.copy(loadingMore = true) }
        viewModelScope.launch {
            try {
                val page = repository.messagePublicForwards(chatId, messageId, current.nextOffset)
                _publicForwards.update { state ->
                    state?.copy(
                        loadingMore = false,
                        total = page.total,
                        items = state.items + page.items,
                        nextOffset = page.nextOffset,
                        error = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publicForwards.update {
                    it?.copy(loadingMore = false, error = e.message ?: tr("Не удалось загрузить ещё"))
                }
            }
        }
    }

    fun dismissPublicForwards() {
        publicForwardsJob?.cancel()
        _publicForwards.value = null
    }

    // ── Розыгрыши и статистика сообщений ──

    private val _giveawayInfo = MutableStateFlow<GiveawayInfoUi?>(null)
    /** Открытая информация о розыгрыше; null — диалог закрыт. */
    val giveawayInfo: StateFlow<GiveawayInfoUi?> = _giveawayInfo.asStateFlow()
    private var giveawayJob: Job? = null

    fun openGiveawayInfo(messageId: Long) {
        giveawayJob?.cancel()
        _giveawayInfo.value = GiveawayInfoUi(messageId = messageId, loading = true)
        giveawayJob = viewModelScope.launch {
            try {
                val info = repository.giveawayInfo(chatId, messageId)
                _giveawayInfo.value = when (info) {
                    is GiveawayInfoCompleted -> GiveawayInfoUi(
                        messageId = messageId,
                        loading = false,
                        ongoing = false,
                        creationDate = info.creationDate,
                        winnersSelectionDate = info.actualWinnersSelectionDate,
                        wasRefunded = info.wasRefunded,
                        isWinner = info.isWinner,
                        winnerCount = info.winnerCount,
                        activationCount = info.activationCount,
                        giftCode = info.giftCode,
                        wonStarCount = info.wonStarCount,
                    )
                    is GiveawayInfoOngoing -> GiveawayInfoUi(
                        messageId = messageId,
                        loading = false,
                        ongoing = true,
                        creationDate = info.creationDate,
                        ended = info.isEnded,
                        participantStatus = when (info.status) {
                            is GiveawayParticipantStatusEligible -> tr("Можно участвовать")
                            is GiveawayParticipantStatusParticipating -> tr("Вы участвуете")
                            is GiveawayParticipantStatusAlreadyWasMember -> tr("Вы уже были участником")
                            is GiveawayParticipantStatusAdministrator -> tr("Администраторы не участвуют")
                            is GiveawayParticipantStatusDisallowedCountry -> tr("Розыгрыш недоступен в вашей стране")
                        },
                    )
                    else -> GiveawayInfoUi(
                        messageId = messageId,
                        loading = false,
                        error = tr("Информация о розыгрыше недоступна"),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _giveawayInfo.update {
                    it?.copy(loading = false, error = e.message ?: tr("Не удалось загрузить розыгрыш"))
                }
            }
        }
    }

    fun dismissGiveawayInfo() {
        giveawayJob?.cancel()
        _giveawayInfo.value = null
    }

    private val _messageStats = MutableStateFlow<MessageStatsUi?>(null)
    /** Открытая статистика поста; null — диалог закрыт. */
    val messageStats: StateFlow<MessageStatsUi?> = _messageStats.asStateFlow()
    private var statsJob: Job? = null

    fun openMessageStatistics(messageId: Long) {
        statsJob?.cancel()
        _messageStats.value = MessageStatsUi(messageId = messageId, loading = true)
        statsJob = viewModelScope.launch {
            try {
                val stats = repository.messageStatistics(chatId, messageId)
                _messageStats.value = if (stats == null) {
                    MessageStatsUi(messageId = messageId, loading = false, error = tr("Статистика недоступна"))
                } else {
                    MessageStatsUi(
                        messageId = messageId,
                        loading = false,
                        interaction = parseStatisticalGraph(stats.messageInteractionGraph),
                        reactions = parseStatisticalGraph(stats.messageReactionGraph),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messageStats.update {
                    it?.copy(loading = false, error = e.message ?: tr("Не удалось загрузить статистику"))
                }
            }
        }
    }

    fun dismissMessageStatistics() {
        statsJob?.cancel()
        _messageStats.value = null
    }

    private val _reactionPeople = MutableStateFlow<ReactionPeopleUi?>(null)
    /** Открытый список поставивших реакцию; null — диалог закрыт. */
    val reactionPeople: StateFlow<ReactionPeopleUi?> = _reactionPeople.asStateFlow()
    private var reactionPeopleJob: Job? = null
    private var reactionPeopleMoreJob: Job? = null

    fun openReactionPeople(messageId: Long, emoji: String) {
        reactionPeopleJob?.cancel()
        reactionPeopleMoreJob?.cancel()
        // Платные реакции в каналах анонимны: getMessageAddedReactions для них TDLib отклоняет.
        if (emoji == "paid") {
            val message = _state.value.messages.firstOrNull { it.id == messageId }
            val paid = message?.reactions?.firstOrNull { it.paidStars > 0L || it.emoji == "⭐" }
            _reactionPeople.value = ReactionPeopleUi(
                messageId = messageId,
                emoji = emoji,
                loading = false,
                total = paid?.count ?: 0,
                paid = true,
                paidStars = paid?.paidStars ?: 0L,
            )
            return
        }
        _reactionPeople.value = ReactionPeopleUi(messageId = messageId, emoji = emoji, loading = true)
        reactionPeopleJob = viewModelScope.launch {
            try {
                val page = repository.addedReactions(chatId, messageId, emoji)
                _reactionPeople.value = ReactionPeopleUi(
                    messageId = messageId,
                    emoji = emoji,
                    loading = false,
                    total = page.totalCount,
                    items = page.items,
                    nextOffset = page.nextOffset,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _reactionPeople.update {
                    it?.copy(loading = false, error = e.toUserError(tr("Не удалось загрузить реакции")).message)
                }
            }
        }
    }

    fun retryReactionPeople() {
        val current = _reactionPeople.value ?: return
        if (!current.paid) openReactionPeople(current.messageId, current.emoji)
    }

    fun loadMoreReactionPeople() {
        val current = _reactionPeople.value ?: return
        if (current.loading || current.loadingMore || current.paid || current.nextOffset.isEmpty()) return
        if (reactionPeopleMoreJob?.isActive == true) return
        val messageId = current.messageId
        val emoji = current.emoji
        val offset = current.nextOffset
        _reactionPeople.update { it?.copy(loadingMore = true) }
        reactionPeopleMoreJob = viewModelScope.launch {
            try {
                val page = repository.addedReactions(chatId, messageId, emoji, offset = offset)
                _reactionPeople.update { state ->
                    if (state?.messageId != messageId || state.emoji != emoji || state.paid) state
                    else state.copy(
                        loadingMore = false,
                        total = page.totalCount,
                        items = state.items + page.items,
                        nextOffset = page.nextOffset,
                        error = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _reactionPeople.update { state ->
                    if (state?.messageId != messageId || state.emoji != emoji || state.paid) state
                    else state.copy(
                        loadingMore = false,
                        error = e.toUserError(tr("Не удалось загрузить ещё")).message,
                    )
                }
            }
        }
    }

    fun dismissReactionPeople() {
        reactionPeopleJob?.cancel()
        reactionPeopleMoreJob?.cancel()
        _reactionPeople.value = null
    }

    /** Отправляет платную реакцию (звёзды) на сообщение. */
    fun sendPaidReaction(messageId: Long, starCount: Long, anonymous: Boolean) {
        if (starCount <= 0) return
        action(tr("Платная реакция отправлена")) {
            repository.sendPaidReaction(chatId, messageId, starCount, anonymous)
        }
    }

    suspend fun pressButton(messageId: Long, data: ByteArray) = repository.pressInlineButton(chatId, messageId, data)

    suspend fun loadStickerSetFull(setId: Long) = repository.loadStickerSetFull(setId)

    suspend fun setStickerSetInstalled(setId: Long, installed: Boolean) = repository.setStickerSetInstalled(setId, installed)

    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    /** Автозагрузка без нажатия: не качает, если память приложения упёрлась в лимит из настроек. */
    fun autoDownload(fileId: Int, priority: Int = 8, size: Long = 0L) = repository.autoDownload(fileId, priority, size)

    val storageAlert = repository.storageAlert

    fun dismissStorageAlert() = repository.dismissStorageAlert()

    fun clearCache() = action("Кэш очищен") { repository.clearCache() }

    fun pauseDownload(fileId: Int) = repository.pauseDownload(fileId)

    /** Стикер премиум-эмодзи по id. */
    suspend fun customEmoji(id: Long) = repository.customEmoji(id)

    /** Анимировать ли эмодзи в тексте: в энергосбережении показываем только статичные. */
    val animateEmoji: Boolean get() = !settings.powerSaving.value

    /** Состояние файла для превью inline-результатов. */
    val fileState: (Int) -> Flow<FileState> = repository::fileState

    /** Подписаться на канал / вступить в группу, затем обновить права и подзаголовок. */
    fun join() {
        if (_state.value.joining) return
        _state.update { it.copy(joining = true) }
        viewModelScope.launch {
            try {
                repository.joinChat(chatId)
                // Сразу прячем кнопку; права пересчитываем уже по новому статусу.
                _state.update { it.copy(canJoin = false, joining = false) }
                runCatching { repository.getChatInfo(chatId, viaThread = threadId != 0L) }.onSuccess { info ->
                    _state.update { it.copy(canSendMessages = info.canSendMessages, paidMessageStars = info.paidMessageStars) }
                }
                runCatching { repository.loadProfileDetails(chatId) }.onSuccess { details ->
                    _state.update { it.copy(subtitle = details.subtitle) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(joining = false, error = e.message ?: tr("Не удалось подписаться")) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    companion object {
        private const val HISTORY_TIMEOUT_MS = 12_000L

        /** Длительность растворения пузыря перед удалением, мс. */
        const val VANISH_MS = 220
        private const val MAX_JUMP_ROUNDS = 30

        fun factory(
            repository: ChatRepository,
            chatId: Long,
            settings: SettingsRepository,
            initialMessageId: Long = 0L,
            topicId: Int = 0,
            threadId: Long = 0L,
            savedTopicId: Long = 0L,
            savedTag: String = "",
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(repository, chatId, settings, initialMessageId, topicId, threadId, savedTopicId, savedTag) }
        }
    }
}

/** Сдвигает offsets кастомных эмодзи после обрезки пробелов по краям и отсекает выпавшие за границы. */
internal fun shiftCustomEmojis(
    rawText: String,
    trimmedText: String,
    customEmojis: List<app.materialgram.core.ui.component.CustomEmojiSpan>,
): List<app.materialgram.core.ui.component.CustomEmojiSpan> {
    if (customEmojis.isEmpty()) return emptyList()
    val leadTrim = rawText.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
    return customEmojis.mapNotNull { e ->
        val newOffset = e.offset - leadTrim
        if (newOffset >= 0 && newOffset + e.length <= trimmedText.length) {
            if (leadTrim == 0) e else e.copy(offset = newOffset)
        } else null
    }
}

/**
 * Объединяет живые, исторические и локально сохранённые сообщения.
 * Дедупликация: реальные сообщения (id != 0) по серверному id — реальный экземпляр приоритетнее
 * pending-копии; pending-сообщения (id == 0) по временному ключу. Pending сортируются вверх
 * (они самые новые), порядок внутри групп сохраняется.
 */
internal fun mergeAndOrderChatMessages(messages: List<MessageItem>): List<MessageItem> {
    val real = messages.filter { it.id != 0L }.distinctBy { it.id }
    val pending = messages.filter { it.id == 0L }.distinctBy { it.itemKey }
    return (real + pending).sortedByDescending { if (it.id == 0L) Long.MAX_VALUE else it.id }
}
