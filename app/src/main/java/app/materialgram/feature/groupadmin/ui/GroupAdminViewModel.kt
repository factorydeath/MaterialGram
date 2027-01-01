package app.materialgram.feature.groupadmin.ui

import androidx.lifecycle.ViewModel
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.toUserError
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.feature.chat.data.ChatBrief
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.groupadmin.data.AdminInviteLinkCount
import app.materialgram.feature.groupadmin.data.AdminLogEntry
import app.materialgram.feature.groupadmin.data.AdminRightsState
import app.materialgram.feature.groupadmin.data.ChatBoostItem
import app.materialgram.feature.groupadmin.data.ChatStatsResult
import app.materialgram.feature.groupadmin.data.GroupAdminRepository
import app.materialgram.feature.groupadmin.data.GroupMemberItem
import app.materialgram.feature.groupadmin.data.InviteLinkItem
import app.materialgram.feature.groupadmin.data.InviteLinkMemberItem
import app.materialgram.feature.groupadmin.data.JoinRequestItem
import app.materialgram.feature.groupadmin.data.LinkLifetime
import app.materialgram.feature.groupadmin.data.MemberFilter
import app.materialgram.feature.groupadmin.data.MemberPermissions
import app.materialgram.feature.groupadmin.data.UserCandidate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminTab(val title: String) {
    MEMBERS("Участники"),
    LOG("Журнал"),
    REQUESTS("Заявки"),
    LINKS("Ссылки"),
    STATS("Данные"),
    SETTINGS("Режим"),
}

/** Шторка «Кто вступил по ссылке»: своя пагинация и ошибки, не задевающие вкладку. */
data class InviteLinkMembersState(
    val link: String,
    val title: String,
    val items: List<InviteLinkMemberItem> = emptyList(),
    val totalCount: Int = 0,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val end: Boolean = false,
    val error: String? = null,
)

data class GroupAdminState(
    val tab: AdminTab = AdminTab.MEMBERS,
    val log: List<AdminLogEntry>? = null,
    val logEnd: Boolean = false,
    val logLoadingMore: Boolean = false,
    val requests: List<JoinRequestItem>? = null,
    val links: List<InviteLinkItem>? = null,
    val revokedLinks: List<InviteLinkItem> = emptyList(),
    /** Ссылки по администраторам; null — ещё не загружены, пусто — нет прав или ссылок нет. */
    val linkCounts: List<AdminInviteLinkCount>? = null,
    /** Открытая шторка участников ссылки; null — закрыта. */
    val linkMembers: InviteLinkMembersState? = null,
    /** null — медленный режим недоступен (канал или обычная группа). */
    val slowMode: Int? = null,
    val slowModeLoaded: Boolean = false,
    val autoDelete: Int = 0,
    /** Группа обсуждения канала; null — не привязана. */
    val discussionChatId: Long? = null,
    val discussionTitle: String? = null,
    val discussionLoaded: Boolean = false,
    /** Подходящие чаты для выбора группы обсуждения; null — ещё не загружены. */
    val suitableChats: List<ChatBrief>? = null,
    val suitableChatsLoading: Boolean = false,
    /** Доступные реакции: null — все реакции, иначе только выбранные эмодзи. */
    val reactionsEmojis: List<String>? = null,
    val reactionsMax: Int = 3,
    val reactionsLoaded: Boolean = false,
    /** Цена платного сообщения (0 — выключено) и можно ли её менять. */
    val paidPrice: Long = 0L,
    val paidPriceEditable: Boolean = false,
    val paidPriceLoaded: Boolean = false,
    /** Режим форума: null — недоступен (канал или обычная группа). */
    val isForum: Boolean? = null,
    val forumLoaded: Boolean = false,
    val stats: ChatStatsResult? = null,
    val statsLoaded: Boolean = false,
    val statsError: String? = null,
    /** Бусты канала; null — ещё не загружались, пусто — бустов нет или нет прав. */
    val boosts: List<ChatBoostItem>? = null,
    val boostsTotal: Int = 0,
    val boostsEnd: Boolean = true,
    val boostsLoadingMore: Boolean = false,
    val boostsNextOffset: String = "",
    /** Свободные премиум-слоты текущего пользователя для буста этого канала. */
    val availableBoostSlots: Int = 0,
    val error: String? = null,
    val notice: String? = null,
    // Участники
    val members: List<GroupMemberItem>? = null,
    val membersTotal: Int = 0,
    val membersEnd: Boolean = false,
    val membersLoadingMore: Boolean = false,
    val memberFilter: MemberFilter = MemberFilter.RECENT,
    val memberQuery: String = "",
    val permissions: MemberPermissions? = null,
    val permissionsLoaded: Boolean = false,
    // Добавление участников
    val addQuery: String = "",
    val addCandidates: List<UserCandidate>? = null,
    val addCandidatesLoading: Boolean = false,
)

/** Как runCatching, но отмену корутины не глотает (иначе закрытый экран продолжал бы «работать»). */
private inline fun <T> safeCall(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}

class GroupAdminViewModel(
    private val repository: GroupAdminRepository,
    private val chatRepository: ChatRepository,
    private val chatId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(GroupAdminState())
    val state: StateFlow<GroupAdminState> = _state.asStateFlow()

    val slowModeSteps get() = repository.slowModeSteps
    val autoDeleteSteps get() = repository.autoDeleteSteps

    /** Состояние файла аватарки для [app.materialgram.core.ui.component.FileAvatar]. */
    val fileState: (Int) -> Flow<FileState> = chatRepository::fileState

    // Объявлены до init: loadPermissions() из init присваивает permissionsJob, а инициализатор,
    // стоящий ниже init, затёр бы его обратно в null.
    private var permissionsJob: Job? = null
    private var membersJob: Job? = null
    private var membersGeneration = 0
    private var memberQueryJob: Job? = null

    init {
        loadPermissions()
    }

    fun selectTab(tab: AdminTab) {
        _state.update { it.copy(tab = tab) }
        when (tab) {
            AdminTab.MEMBERS -> when {
                !_state.value.permissionsLoaded -> loadPermissions()
                _state.value.permissions == null -> loadPermissions()
                _state.value.members == null && membersJob?.isActive != true -> loadMembers(reset = true)
            }
            AdminTab.LOG -> if (_state.value.log == null) loadLog()
            AdminTab.REQUESTS -> loadRequests()
            AdminTab.LINKS -> loadLinks()
            AdminTab.STATS -> if (!_state.value.statsLoaded) loadStats()
            AdminTab.SETTINGS -> {
                if (!_state.value.slowModeLoaded) loadSlowMode()
                if (!_state.value.discussionLoaded) loadDiscussion()
                if (!_state.value.reactionsLoaded) loadReactions()
                if (!_state.value.paidPriceLoaded) loadPaidPrice()
                if (!_state.value.forumLoaded) loadForum()
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    private fun fail(e: Throwable) = _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }

    // ── Журнал ──

    private var logJob: kotlinx.coroutines.Job? = null

    fun loadLog() {
        if (logJob?.isActive == true) return
        logJob = viewModelScope.launch { fetchLog() }
    }

    private suspend fun fetchLog() {
        safeCall { repository.adminLog(chatId) }
            .onSuccess { page -> _state.update { it.copy(log = page, logEnd = page.size < 50) } }
            .onFailure { e -> _state.update { it.copy(log = emptyList(), logEnd = true, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    fun loadMoreLog() {
        val current = _state.value
        val last = current.log?.lastOrNull() ?: return
        if (current.logEnd || current.logLoadingMore) return
        _state.update { it.copy(logLoadingMore = true) }
        viewModelScope.launch {
            safeCall { repository.adminLog(chatId, fromEventId = last.id) }
                .onSuccess { page ->
                    _state.update { it.copy(log = it.log.orEmpty() + page, logEnd = page.size < 50, logLoadingMore = false) }
                }
                .onFailure { e -> _state.update { it.copy(logLoadingMore = false, logEnd = true, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
        }
    }

    // ── Заявки ──

    fun loadRequests() = viewModelScope.launch {
        safeCall { repository.joinRequests(chatId) }
            .onSuccess { list -> _state.update { it.copy(requests = list) } }
            .onFailure { e -> _state.update { it.copy(requests = emptyList(), error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    fun processRequest(userId: Long, approve: Boolean) = viewModelScope.launch {
        safeCall { repository.processJoinRequest(chatId, userId, approve) }
            .onSuccess { _state.update { s -> s.copy(requests = s.requests?.filterNot { it.userId == userId }) } }
            .onFailure(::fail)
    }

    fun processAllRequests(approve: Boolean) = viewModelScope.launch {
        val all = _state.value.requests.orEmpty()
        all.forEach { r ->
            safeCall { repository.processJoinRequest(chatId, r.userId, approve) }
                .onSuccess { _state.update { s -> s.copy(requests = s.requests?.filterNot { it.userId == r.userId }) } }
                .onFailure(::fail)
        }
    }

    // ── Ссылки ──

    fun loadLinks() {
        viewModelScope.launch {
            safeCall { repository.inviteLinks(chatId, revoked = false) to repository.inviteLinks(chatId, revoked = true) }
                .onSuccess { (active, revoked) -> _state.update { it.copy(links = active, revokedLinks = revoked) } }
                .onFailure { e -> _state.update { it.copy(links = emptyList(), error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
        }
        // Сводка доступна только владельцу: ошибку не показываем, просто скрываем секцию.
        viewModelScope.launch {
            safeCall { repository.inviteLinkCounts(chatId) }
                .onSuccess { counts -> _state.update { it.copy(linkCounts = counts) } }
                .onFailure { _state.update { it.copy(linkCounts = emptyList()) } }
        }
    }

    fun createLink(name: String, lifetime: LinkLifetime, memberLimit: Int, createsJoinRequest: Boolean) =
        viewModelScope.launch {
            safeCall { repository.createInviteLink(chatId, name, lifetime, memberLimit, createsJoinRequest) }
                .onSuccess { loadLinks() }
                .onFailure(::fail)
        }

    fun revokeLink(link: String) = viewModelScope.launch {
        safeCall { repository.revokeInviteLink(chatId, link) }.onSuccess { loadLinks() }.onFailure(::fail)
    }

    fun deleteRevokedLink(link: String) = viewModelScope.launch {
        safeCall { repository.deleteRevokedInviteLink(chatId, link) }.onSuccess { loadLinks() }.onFailure(::fail)
    }

    // ── Участники пригласительной ссылки ──

    private var linkMembersJob: Job? = null
    private var linkMembersTarget: InviteLinkItem? = null

    fun openLinkMembers(link: InviteLinkItem) {
        linkMembersJob?.cancel()
        linkMembersTarget = link
        _state.update {
            it.copy(
                linkMembers = InviteLinkMembersState(
                    link = link.link,
                    title = link.name.ifBlank { link.link.removePrefix("https://") },
                ),
            )
        }
        linkMembersJob = viewModelScope.launch { loadLinkMembersPage(reset = true) }
    }

    fun closeLinkMembers() {
        linkMembersJob?.cancel()
        linkMembersJob = null
        linkMembersTarget = null
        _state.update { it.copy(linkMembers = null) }
    }

    fun loadMoreLinkMembers() {
        val current = _state.value.linkMembers ?: return
        if (current.loading || current.loadingMore || current.end) return
        if (linkMembersJob?.isActive == true) return
        _state.update { it.copy(linkMembers = current.copy(loadingMore = true, error = null)) }
        linkMembersJob = viewModelScope.launch { loadLinkMembersPage(reset = false) }
    }

    /** Повтор после ошибки: первая страница грузится заново, следующая — с последнего элемента. */
    fun retryLinkMembers() {
        val current = _state.value.linkMembers ?: return
        if (linkMembersJob?.isActive == true) return
        if (current.items.isEmpty()) {
            _state.update {
                it.copy(linkMembers = current.copy(loading = true, end = false, error = null))
            }
            linkMembersJob = viewModelScope.launch { loadLinkMembersPage(reset = true) }
        } else {
            loadMoreLinkMembers()
        }
    }

    private suspend fun loadLinkMembersPage(reset: Boolean) {
        val target = linkMembersTarget ?: return
        val before = _state.value.linkMembers ?: return
        val after = if (reset) null else before.items.lastOrNull()
        safeCall { repository.inviteLinkMembers(chatId, target.link, after) }
            .onSuccess { page ->
                _state.update { s ->
                    val current = s.linkMembers ?: return@update s
                    if (current.link != target.link) return@update s
                    val items = if (reset) page.items else (current.items + page.items).distinctBy { it.userId }
                    s.copy(
                        linkMembers = current.copy(
                            items = items,
                            totalCount = page.totalCount,
                            loading = false,
                            loadingMore = false,
                            end = page.nextOffset == null || (page.totalCount > 0 && items.size >= page.totalCount),
                            error = null,
                        ),
                    )
                }
            }
            .onFailure { e ->
                _state.update { s ->
                    val current = s.linkMembers ?: return@update s
                    if (current.link != target.link) return@update s
                    s.copy(
                        linkMembers = current.copy(
                            loading = false,
                            loadingMore = false,
                            end = current.items.isEmpty(),
                            error = e.toUserError(tr("Не удалось загрузить участников")).message,
                        ),
                    )
                }
            }
    }

    // ── Медленный режим ──

    private fun loadSlowMode() = viewModelScope.launch {
        val auto = safeCall { repository.autoDeleteTime(chatId) }.getOrDefault(0)
        safeCall { repository.slowModeDelay(chatId) }
            .onSuccess { delay -> _state.update { it.copy(slowMode = delay, autoDelete = auto, slowModeLoaded = true) } }
            .onFailure { e -> _state.update { it.copy(slowModeLoaded = true, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    fun setSlowMode(seconds: Int) = viewModelScope.launch {
        val before = _state.value.slowMode
        _state.update { it.copy(slowMode = seconds) }
        safeCall { repository.setSlowModeDelay(chatId, seconds) }
            .onFailure { e -> _state.update { it.copy(slowMode = before, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    // ── Группа обсуждения канала ──

    private fun loadDiscussion() = viewModelScope.launch {
        val linked = safeCall { repository.linkedDiscussionChatId(chatId) }.getOrNull()
        val title = linked?.let { id -> safeCall { repository.chatBrief(id) }.getOrNull()?.title }
        _state.update { it.copy(discussionChatId = linked, discussionTitle = title, discussionLoaded = true) }
    }

    /** Загружает список чатов, которые можно назначить группой обсуждения. */
    fun loadSuitableChats() {
        if (_state.value.suitableChatsLoading) return
        _state.update { it.copy(suitableChatsLoading = true, suitableChats = null) }
        viewModelScope.launch {
            safeCall { repository.suitableDiscussionChats() }
                .onSuccess { list -> _state.update { it.copy(suitableChats = list, suitableChatsLoading = false) } }
                .onFailure { e ->
                    _state.update { it.copy(suitableChats = emptyList(), suitableChatsLoading = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
                }
        }
    }

    // ── Платные сообщения и форум ──

    private fun loadPaidPrice() = viewModelScope.launch {
        safeCall { repository.paidMessagePrice(chatId) }
            .onSuccess { (price, editable) ->
                _state.update { it.copy(paidPrice = price, paidPriceEditable = editable, paidPriceLoaded = true) }
            }
            .onFailure { _state.update { it.copy(paidPriceLoaded = true) } }
    }

    /** Меняет цену платного сообщения; 0 — выключить. */
    fun setPaidPrice(stars: Long) = viewModelScope.launch {
        val before = _state.value.paidPrice
        _state.update { it.copy(paidPrice = stars) }
        safeCall { repository.setPaidMessagePrice(chatId, stars) }
            .onSuccess {
                _state.update {
                    it.copy(notice = tr(if (stars == 0L) "Платные сообщения выключены" else "Цена платного сообщения изменена"))
                }
            }
            .onFailure { e -> _state.update { it.copy(paidPrice = before, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    private fun loadForum() = viewModelScope.launch {
        safeCall { repository.forumState(chatId) }
            .onSuccess { forum -> _state.update { it.copy(isForum = forum, forumLoaded = true) } }
            .onFailure { _state.update { it.copy(forumLoaded = true) } }
    }

    /** Включает или выключает режим форума (темы). */
    fun setForum(enabled: Boolean) = viewModelScope.launch {
        val before = _state.value.isForum
        _state.update { it.copy(isForum = enabled) }
        safeCall { repository.setForum(chatId, enabled) }
            .onSuccess {
                _state.update {
                    it.copy(notice = tr(if (enabled) "Режим форума включён" else "Режим форума выключен"))
                }
            }
            .onFailure { e -> _state.update { it.copy(isForum = before, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    // ── Реакции чата ──

    private fun loadReactions() = viewModelScope.launch {
        safeCall { repository.chatReactions(chatId) }
            .onSuccess { (emojis, max) ->
                _state.update { it.copy(reactionsEmojis = emojis, reactionsMax = max, reactionsLoaded = true) }
            }
            .onFailure { _state.update { it.copy(reactionsLoaded = true) } }
    }

    /** Меняет доступные реакции: null — все реакции, иначе только перечисленные эмодзи. */
    fun setReactions(emojis: List<String>?) = viewModelScope.launch {
        val before = _state.value.reactionsEmojis
        _state.update { it.copy(reactionsEmojis = emojis) }
        safeCall { repository.setChatReactions(chatId, emojis, _state.value.reactionsMax) }
            .onSuccess { _state.update { it.copy(notice = tr("Настройки реакций сохранены")) } }
            .onFailure { e -> _state.update { it.copy(reactionsEmojis = before, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    /** Назначает группу обсуждения; [discussionChatId] = 0 — отвязать. */
    fun setDiscussion(discussionChatId: Long) = viewModelScope.launch {
        val beforeId = _state.value.discussionChatId
        val beforeTitle = _state.value.discussionTitle
        val title = if (discussionChatId == 0L) null else _state.value.suitableChats?.firstOrNull { it.chatId == discussionChatId }?.title
        _state.update { it.copy(discussionChatId = discussionChatId.takeIf { id -> id != 0L }, discussionTitle = title) }
        safeCall { repository.setDiscussionGroup(chatId, discussionChatId) }
            .onSuccess {
                _state.update {
                    it.copy(notice = tr(if (discussionChatId == 0L) "Группа обсуждения отвязана" else "Группа обсуждения изменена"))
                }
            }
            .onFailure { e ->
                _state.update { it.copy(discussionChatId = beforeId, discussionTitle = beforeTitle, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
    }

    // ── Участники ──

    private fun loadPermissions() {
        if (permissionsJob?.isActive == true) return
        permissionsJob = viewModelScope.launch {
            safeCall { repository.permissions(chatId) }
                .onSuccess { permissions ->
                    _state.update { s ->
                        val filters = permissions.availableFilters
                        s.copy(
                            permissions = permissions,
                            permissionsLoaded = true,
                            memberFilter = if (s.memberFilter in filters) s.memberFilter else MemberFilter.RECENT,
                            members = if (!permissions.canGetMembers) emptyList() else s.members,
                            membersTotal = if (!permissions.canGetMembers) 0 else s.membersTotal,
                            membersEnd = if (!permissions.canGetMembers) true else s.membersEnd,
                        )
                    }
                    if (permissions.canGetMembers && _state.value.members == null && membersJob?.isActive != true) {
                        loadMembers(reset = true)
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(permissionsLoaded = true, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
                    if (_state.value.members == null && membersJob?.isActive != true) loadMembers(reset = true)
                }
        }
    }

    fun setMemberFilter(filter: MemberFilter) {
        if (_state.value.memberFilter == filter) return
        _state.update { it.copy(memberFilter = filter) }
        loadMembers(reset = true)
    }

    fun setMemberQuery(query: String) {
        _state.update { it.copy(memberQuery = query) }
        memberQueryJob?.cancel()
        memberQueryJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(350)
            loadMembers(reset = true)
        }
    }

    fun loadMoreMembers() = loadMembers(reset = false)

    private fun loadMembers(reset: Boolean) {
        val current = _state.value
        if (current.permissions?.canGetMembers == false) {
            _state.update { it.copy(members = emptyList(), membersTotal = 0, membersEnd = true) }
            return
        }
        if (reset) {
            membersGeneration++
            membersJob?.cancel()
            _state.update { it.copy(members = null, membersTotal = 0, membersEnd = false, membersLoadingMore = false) }
        } else {
            if (current.members == null || current.membersEnd || current.membersLoadingMore) return
            _state.update { it.copy(membersLoadingMore = true) }
        }
        val generation = membersGeneration
        val offset = if (reset) 0 else _state.value.members?.size ?: 0
        val filter = _state.value.memberFilter
        val query = _state.value.memberQuery
        membersJob = viewModelScope.launch {
            safeCall { repository.members(chatId, filter, query, offset, MEMBER_PAGE_SIZE) }
                .onSuccess { page ->
                    if (generation != membersGeneration) return@onSuccess
                    chatRepository.preloadAvatars(page.items.mapNotNull { it.photoFileId })
                    _state.update { s ->
                        if (reset) {
                            s.copy(
                                members = page.items,
                                membersTotal = page.totalCount,
                                membersEnd = page.nextOffset == null,
                                membersLoadingMore = false,
                            )
                        } else {
                            s.copy(
                                members = s.members.orEmpty() + page.items,
                                membersTotal = page.totalCount,
                                membersEnd = page.nextOffset == null,
                                membersLoadingMore = false,
                            )
                        }
                    }
                }
                .onFailure { e ->
                    if (generation != membersGeneration) return@onFailure
                    _state.update { s ->
                        s.copy(
                            members = if (reset) emptyList() else s.members,
                            membersEnd = true,
                            membersLoadingMore = false,
                            error = e.toUserError(tr("Не удалось выполнить действие")).message,
                        )
                    }
                }
        }
    }

    // ── Добавление участников ──

    private var addSearchJob: Job? = null
    private var addSearchGeneration = 0

    fun startAddSearch() {
        addSearchJob?.cancel()
        _state.update { it.copy(addQuery = "", addCandidates = null, addCandidatesLoading = true) }
        loadAddCandidates("")
    }

    fun setAddQuery(query: String) {
        _state.update { it.copy(addQuery = query) }
        addSearchJob?.cancel()
        addSearchJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(300)
            loadAddCandidates(query)
        }
    }

    private fun loadAddCandidates(query: String) {
        val generation = ++addSearchGeneration
        _state.update { it.copy(addCandidatesLoading = true) }
        viewModelScope.launch {
            safeCall { repository.addCandidates(chatId, query) }
                .onSuccess { candidates ->
                    if (generation != addSearchGeneration) return@onSuccess
                    chatRepository.preloadAvatars(candidates.mapNotNull { it.photoFileId })
                    _state.update { it.copy(addCandidates = candidates, addCandidatesLoading = false) }
                }
                .onFailure { e ->
                    if (generation != addSearchGeneration) return@onFailure
                    _state.update { it.copy(addCandidates = emptyList(), addCandidatesLoading = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
                }
        }
    }

    fun closeAddSearch() {
        addSearchJob?.cancel()
        addSearchGeneration++
        _state.update { it.copy(addQuery = "", addCandidates = null, addCandidatesLoading = false) }
    }

    fun addMembers(userIds: List<Long>) {
        if (userIds.isEmpty()) return
        viewModelScope.launch {
            safeCall { repository.addMembers(chatId, userIds) }
                .onSuccess { failures ->
                    val added = userIds.size - failures.size
                    if (failures.isEmpty()) {
                        _state.update { it.copy(notice = "Добавлено: $added") }
                    } else {
                        val text = buildString {
                            if (added > 0) append("Добавлено: $added. ")
                            append(failures.joinToString("; ") { "${it.name}: ${it.reason}" })
                        }
                        _state.update { it.copy(error = text) }
                    }
                    loadMembers(reset = true)
                }
                .onFailure(::fail)
        }
    }

    // ── Действия с участником ──

    fun banMember(userId: Long, bannedUntilDate: Int, revokeMessages: Boolean) = viewModelScope.launch {
        safeCall { repository.banMember(chatId, userId, bannedUntilDate, revokeMessages) }
            .onSuccess {
                _state.update { it.copy(notice = "Участник забанен") }
                loadMembers(reset = true)
            }
            .onFailure(::fail)
    }

    fun unbanMember(userId: Long) = viewModelScope.launch {
        safeCall { repository.unbanMember(chatId, userId) }
            .onSuccess {
                _state.update { it.copy(notice = "Участник разбанен") }
                loadMembers(reset = true)
            }
            .onFailure(::fail)
    }

    fun promoteMember(userId: Long, rights: AdminRightsState) = viewModelScope.launch {
        safeCall { repository.setAdministrator(chatId, userId, rights) }
            .onSuccess {
                _state.update { it.copy(notice = "Права администратора обновлены") }
                loadMembers(reset = true)
            }
            .onFailure(::fail)
    }

    fun demoteMember(userId: Long) = viewModelScope.launch {
        safeCall { repository.demoteMember(chatId, userId) }
            .onSuccess {
                _state.update { it.copy(notice = "Участник больше не администратор") }
                loadMembers(reset = true)
            }
            .onFailure(::fail)
    }

    fun deleteMessagesBySender(userId: Long) = viewModelScope.launch {
        safeCall { repository.deleteMessagesBySender(chatId, userId) }
            .onSuccess { _state.update { it.copy(notice = "Сообщения участника удалены") } }
            .onFailure(::fail)
    }

    fun transferOwnership(userId: Long, password: String) = viewModelScope.launch {
        safeCall { repository.transferOwnership(chatId, userId, password) }
            .onSuccess {
                _state.update { it.copy(notice = "Владение чатом передано") }
                loadMembers(reset = true)
            }
            .onFailure(::fail)
    }

    fun upgradeBasicGroup() = viewModelScope.launch {
        safeCall { repository.upgradeBasicGroupToSupergroup(chatId) }
            .onSuccess {
                _state.update { it.copy(notice = "Группа преобразована в супергруппу") }
            }
            .onFailure(::fail)
    }

    fun setMuted(userId: Long, muted: Boolean) = viewModelScope.launch {
        safeCall { repository.setMuted(chatId, userId, muted) }
            .onSuccess {
                _state.update { it.copy(notice = if (muted) "Участник ограничен" else "Ограничения сняты") }
                loadMembers(reset = true)
            }
            .onFailure(::fail)
    }

    private fun loadStats() = viewModelScope.launch {
        safeCall { repository.stats(chatId) }
            .onSuccess { r ->
                _state.update { it.copy(stats = r, statsLoaded = true, statsError = null) }
                if (r.boost != null) loadBoosts()
            }
            .onFailure { e -> _state.update { it.copy(statsLoaded = true, statsError = e.message ?: "Статистика недоступна") } }
    }

    private var boostsJob: Job? = null

    /** Список бустов требует прав администратора; при ошибке секция просто скрывается. */
    private fun loadBoosts() {
        if (boostsJob?.isActive == true || _state.value.boosts != null) return
        boostsJob = viewModelScope.launch {
            safeCall { repository.chatBoosts(chatId) }
                .onSuccess { page ->
                    val slotsCount = runCatching { repository.availableBoostSlotIds().size }.getOrDefault(0)
                    _state.update {
                        it.copy(
                            boosts = page.items,
                            boostsTotal = page.totalCount,
                            boostsNextOffset = page.nextOffset,
                            boostsEnd = page.nextOffset.isEmpty(),
                            availableBoostSlots = slotsCount,
                        )
                    }
                }
                .onFailure { _state.update { it.copy(boosts = emptyList(), boostsEnd = true) } }
        }
    }

    /** Бустит этот канал всеми свободными премиум-слотами и перечитывает статистику и список бустов. */
    fun boostChat() {
        viewModelScope.launch {
            safeCall {
                val ids = repository.availableBoostSlotIds()
                check(ids.isNotEmpty()) { tr("Нет доступных слотов для буста") }
                repository.boostChat(chatId, ids)
            }.onSuccess {
                _state.update { it.copy(boosts = null, boostsNextOffset = "", availableBoostSlots = 0) }
                loadBoosts()
                loadStats()
            }
        }
    }

    fun loadMoreBoosts() {
        val current = _state.value
        if (current.boosts == null || current.boostsLoadingMore || current.boostsEnd) return
        if (boostsJob?.isActive == true) return
        _state.update { it.copy(boostsLoadingMore = true) }
        boostsJob = viewModelScope.launch {
            safeCall { repository.chatBoosts(chatId, offset = current.boostsNextOffset) }
                .onSuccess { page ->
                    _state.update { s ->
                        s.copy(
                            boosts = (s.boosts.orEmpty() + page.items).distinctBy { it.id },
                            boostsTotal = page.totalCount,
                            boostsNextOffset = page.nextOffset,
                            boostsEnd = page.nextOffset.isEmpty(),
                            boostsLoadingMore = false,
                        )
                    }
                }
                .onFailure { _state.update { it.copy(boostsLoadingMore = false, boostsEnd = true) } }
        }
    }

    fun setAutoDelete(seconds: Int) = viewModelScope.launch {
        val before = _state.value.autoDelete
        _state.update { it.copy(autoDelete = seconds) }
        safeCall { repository.setAutoDeleteTime(chatId, seconds) }
            .onFailure { e -> _state.update { it.copy(autoDelete = before, error = e.toUserError(tr("Не удалось выполнить действие")).message) } }
    }

    companion object {
        private const val MEMBER_PAGE_SIZE = 50

        fun factory(
            repository: GroupAdminRepository,
            chatRepository: ChatRepository,
            chatId: Long,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { GroupAdminViewModel(repository, chatRepository, chatId) }
        }
    }
}
