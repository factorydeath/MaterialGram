package app.materialgram.navigation

import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.core.i18n.tr
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.materialgram.core.di.AppContainer
import app.materialgram.core.logging.AppLog
import app.materialgram.core.telegram.TgLinkHandler
import app.materialgram.core.telegram.TgLinkResult
import app.materialgram.core.telegram.joinByInvite
import app.materialgram.core.ui.adaptive.DetailRoute
import app.materialgram.feature.settings.SettingsDetailPane
import app.materialgram.feature.settings.SettingsPage
import app.materialgram.core.ui.adaptive.TwoPaneShell
import app.materialgram.core.ui.adaptive.decodeDetail
import app.materialgram.core.ui.adaptive.encodeDetail
import app.materialgram.core.ui.adaptive.rememberIsTwoPane
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.feature.miniapp.ui.LocalOpenMiniApp
import app.materialgram.feature.miniapp.ui.MiniAppHost
import app.materialgram.feature.miniapp.ui.MiniAppRequest
import app.materialgram.core.ui.component.LocalOpenHashtag
import app.materialgram.core.ui.component.LocalOpenUsername
import app.materialgram.feature.chat.search.ui.HashtagSearchScreen
import app.materialgram.core.ui.component.isTelegramUrl
import app.materialgram.core.ui.component.isWebUrl
import app.materialgram.core.ui.component.normalizeUrl
import app.materialgram.core.ui.component.openExternally
import app.materialgram.feature.auth.data.AuthStep
import app.materialgram.feature.auth.ui.AuthScreen
import app.materialgram.feature.auth.ui.AuthViewModel
import app.materialgram.feature.browser.ui.BrowserScreen
import app.materialgram.feature.browser.instantview.InstantViewScreen
import app.materialgram.feature.browser.instantview.isInstantViewHost
import app.materialgram.feature.chat.comments.navigation.commentsRoute
import app.materialgram.feature.chat.ui.ChatOrTopics
import app.materialgram.feature.groupadmin.ui.GroupAdminScreen
import app.materialgram.feature.groupadmin.ui.GroupAdminViewModel
import app.materialgram.feature.main.ui.MainScreen
import app.materialgram.feature.profile.ui.ProfileScreen
import app.materialgram.feature.profile.ui.ProfileViewModel
import app.materialgram.feature.stories.ui.StoriesScreen
import app.materialgram.feature.stories.ui.StoryViewerViewModel
import kotlinx.coroutines.launch

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_AUTH = "auth"
private const val ROUTE_CHATS = "chats"
private const val ROUTE_CHAT = "chat/{chatId}?messageId={messageId}&topicId={topicId}"
private const val ROUTE_PROFILE = "profile/{chatId}"
private const val ROUTE_GROUP_ADMIN = "groupadmin/{chatId}"
private const val ROUTE_BROWSER = "browser/{url}"
private const val ROUTE_HASHTAG = "hashtag/{tag}"
private const val ROUTE_IV = "iv/{url}"
private const val ROUTE_STORIES = "stories/{chatId}/{storyId}"
private val READY_ROUTES = setOf(
    ROUTE_CHATS,
    ROUTE_CHAT,
    ROUTE_PROFILE,
    ROUTE_GROUP_ADMIN,
    ROUTE_BROWSER,
    ROUTE_HASHTAG,
    ROUTE_IV,
    ROUTE_STORIES,
    app.materialgram.feature.chat.comments.navigation.COMMENTS_ROUTE,
)

private const val NavMillis = 320
private const val FadeMillis = 220

@Composable
fun MaterialGramNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val step by container.authRepository.step.collectAsState(initial = AuthStep.Loading)

    // Пишем в фон каждый переход между разделами: по логу видно, где пользователь был перед сбоем.
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            AppLog.section("Navigation", "route=${destination.route.orEmpty()}")
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    // Планшет / разложенный фолд: список слева, чат или профиль справа (стек хранится строкой).
    val twoPane = rememberIsTwoPane()
    val twoPaneNow = rememberUpdatedState(twoPane)
    var detailRaw by rememberSaveable { mutableStateOf("") }
    val detail = remember(detailRaw) { decodeDetail(detailRaw) }
    val detailNow = rememberUpdatedState(detail)
    val setDetail: (List<DetailRoute>) -> Unit = remember { { list -> detailRaw = list.encodeDetail() } }
    val goBackSafe: () -> Unit = remember(navController) {
        {
            if (!navController.popBackStack()) {
                navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
            }
        }
    }
    fun openChat(chatId: Long, messageId: Long = 0L, topicId: Int = 0) {
        if (twoPaneNow.value) {
            if (navController.currentDestination?.route != ROUTE_CHATS) {
                navController.popBackStack(ROUTE_CHATS, inclusive = false)
            }
            setDetail(listOf(DetailRoute.Chat(chatId, messageId, topicId)))
        } else {
            val route = when {
                messageId != 0L && topicId != 0 -> "chat/$chatId?messageId=$messageId&topicId=$topicId"
                messageId != 0L -> "chat/$chatId?messageId=$messageId"
                topicId != 0 -> "chat/$chatId?topicId=$topicId"
                else -> "chat/$chatId"
            }
            navController.navigate(route)
        }
    }

    // Сложили / разложили устройство: переносим открытые чат и профиль между режимами.
    LaunchedEffect(twoPane) {
        if (step != AuthStep.Ready) return@LaunchedEffect
        if (twoPane) {
            val curRoute = navController.currentDestination?.route
            if (curRoute == ROUTE_GROUP_ADMIN || curRoute == app.materialgram.feature.chat.comments.navigation.COMMENTS_ROUTE) {
                return@LaunchedEffect
            }
            val items = listOfNotNull(navController.previousBackStackEntry, navController.currentBackStackEntry)
                .mapNotNull { it.toDetailRoute() }
            if (items.isNotEmpty()) {
                detailRaw = items.encodeDetail()
                navController.popBackStack(ROUTE_CHATS, inclusive = false)
            }
        } else {
            val items = decodeDetail(detailRaw)
            if (items.isNotEmpty()) {
                detailRaw = ""
                // Страницы настроек в одноколоночном режиме не переносим: настройки там — вкладка главного экрана.
                items.filterNot { it is DetailRoute.Settings }.forEach { r ->
                    navController.navigate(
                        when (r) {
                            is DetailRoute.Settings -> return@forEach
                            is DetailRoute.Chat -> "chat/${r.chatId}?messageId=${r.messageId}&topicId=${r.topicId}"
                            is DetailRoute.Profile -> "profile/${r.chatId}"
                        },
                    )
                }
            }
        }
    }

    // Авторизация управляет верхним уровнем навигации: вошли -> чаты, вышли -> экран входа.
    LaunchedEffect(step) {
        val current = navController.currentDestination?.route
        when (step) {
            AuthStep.Ready -> if (current !in READY_ROUTES) {
                navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
            }
            AuthStep.Loading -> Unit
            else -> if (current != ROUTE_AUTH) {
                navController.navigate(ROUTE_AUTH) { popUpTo(0) { inclusive = true } }
            }
        }
    }

    // Тап по уведомлению: открываем нужный чат поверх списка, когда вход выполнен и приложение разблокировано.
    val appLocked by container.appLock.locked.collectAsState()
    val pendingChat by container.pendingOpenChat.collectAsState()
    LaunchedEffect(pendingChat, step, appLocked) {
        val id = pendingChat ?: return@LaunchedEffect
        if (step != AuthStep.Ready || appLocked) return@LaunchedEffect
        if (navController.currentDestination?.route !in READY_ROUTES) {
            navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
        }
        if (twoPane) setDetail(listOf(DetailRoute.Chat(id))) else navController.navigate("chat/$id") { launchSingleTop = true }
        container.pendingOpenChat.value = null
    }

    // Тап по медиауведомлению: возвращаемся к списку, а раздел «Музыка» откроет MainScreen.
    val pendingMusic by container.pendingOpenMusic.collectAsState()
    LaunchedEffect(pendingMusic, step, appLocked) {
        if (!pendingMusic || step != AuthStep.Ready || appLocked) return@LaunchedEffect
        val route = navController.currentDestination?.route
        if (route !in READY_ROUTES) {
            navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
        } else if (route != ROUTE_CHATS) {
            navController.navigate(ROUTE_CHATS) {
                popUpTo(ROUTE_CHATS) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    val context = LocalContext.current
    val inAppBrowser by container.settings.inAppBrowser.collectAsState()
    val scope = rememberCoroutineScope()
    var joinPrompt by remember { mutableStateOf<TgLinkResult.JoinInvite?>(null) }
    // Мини-приложение (Telegram Web App), открытое поверх любого экрана.
    var miniApp by remember { mutableStateOf<MiniAppRequest?>(null) }
    var openedNftGift by remember { mutableStateOf<app.materialgram.feature.gift.data.UpgradedGiftDetails?>(null) }
    val openMiniApp: (MiniAppRequest) -> Unit = remember { { r -> miniApp = r } }
    val linkHandler = remember(container) { TgLinkHandler(container.telegram.client) }

    // Ссылки t.me / tg:// разбираем через TDLib и открываем прямо в клиенте; обычные — в браузере.
    val openLink: (String) -> Unit = remember(inAppBrowser, navController, context, linkHandler) {
        { raw: String ->
            val url = normalizeUrl(raw)
            val openWeb = {
                if (inAppBrowser && isWebUrl(url)) navController.navigate("browser/${Uri.encode(url)}")
                else openExternally(context, url)
            }
            // Instant View: у telegra.ph — из сети, у остальных сайтов — если страница уже закэширована TDLib.
            val openWebOrInstantView: () -> Unit = {
                if (!isWebUrl(url)) openWeb()
                else {
                    scope.launch {
                        val iv = runCatching {
                            container.chatRepository.loadInstantView(url, onlyLocal = !isInstantViewHost(url))
                        }.onFailure { AppLog.w("Navigation", "instant view load failed", it) }.getOrNull()
                        if (iv != null) navController.navigate("iv/${Uri.encode(url)}") else openWeb()
                    }
                }
            }
            if (isTelegramUrl(url)) {
                scope.launch {
                    when (val r = runCatching { linkHandler.resolve(url) }
                        .onFailure { AppLog.w("Navigation", "telegram link resolve failed", it) }
                        .getOrDefault(TgLinkResult.Failed)) {
                        is TgLinkResult.OpenChat -> openChat(r.chatId, r.messageId, r.topicId)
                        is TgLinkResult.OpenProfile -> if (twoPaneNow.value) {
                            if (navController.currentDestination?.route != ROUTE_CHATS) {
                                navController.popBackStack(ROUTE_CHATS, inclusive = false)
                            }
                            setDetail(detailNow.value + DetailRoute.Profile(r.chatId))
                        } else {
                            navController.navigate("profile/${r.chatId}")
                        }
                        is TgLinkResult.OpenStory -> navController.navigate("stories/${r.chatId}/${r.storyId}")
                        is TgLinkResult.OpenInstantView -> navController.navigate("iv/${Uri.encode(r.url)}")
                        is TgLinkResult.OpenUpgradedGift -> {
                            runCatching { container.giftRepository.upgradedGift(r.slug) }
                                .onSuccess { openedNftGift = it }
                                .onFailure { e ->
                                    AppLog.w("Navigation", "upgraded gift load failed", e)
                                    Toast.makeText(context, tr("Не удалось загрузить NFT-подарок"), Toast.LENGTH_SHORT).show()
                                }
                        }
                        is TgLinkResult.JoinInvite -> joinPrompt = r
                        is TgLinkResult.MiniApp -> miniApp = MiniAppRequest(
                            chatId = r.chatId,
                            botUserId = r.botUserId,
                            botName = r.botName,
                            shortName = r.shortName,
                            startParameter = r.startParameter,
                            fromLink = true,
                        )
                        // Не открываем t.me ссылки снаружи браузером: показываем понятное сообщение, если такой тип пока не поддержан.
                        is TgLinkResult.OpenUrl -> Toast.makeText(context, tr("Эта ссылка Telegram пока не поддерживается"), Toast.LENGTH_SHORT).show()
                        TgLinkResult.Failed -> Toast.makeText(context, tr("Чат, канал или ссылка не найдены"), Toast.LENGTH_SHORT).show()
                    }
                }
            } else openWebOrInstantView()
        }
    }
    val openLinkNow = rememberUpdatedState(openLink)

    // Ссылка пришла снаружи (браузер, другое приложение): открываем после входа и разблокировки.
    val pendingUrl by container.pendingOpenUrl.collectAsState()
    LaunchedEffect(pendingUrl, step, appLocked) {
        val url = pendingUrl ?: return@LaunchedEffect
        if (step != AuthStep.Ready || appLocked) return@LaunchedEffect
        if (navController.currentDestination?.route !in READY_ROUTES) {
            navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
        }
        container.pendingOpenUrl.value = null
        openLinkNow.value(url)
    }

    joinPrompt?.let { invite ->
        AppDialog(
            onDismissRequest = { joinPrompt = null },
            title = { Text("Вступить в чат?") },
            text = { Text(invite.title.ifBlank { "Приглашение в чат" }) },
            confirmButton = {
                DialogActionButton(text = "Вступить", onClick = {
                    joinPrompt = null
                    scope.launch {
                        val id = runCatching { container.telegram.client.joinByInvite(invite.url) }
                            .onFailure { AppLog.w("Navigation", "join by invite failed", it) }
                            .getOrNull()
                        if (id != null) openChat(id, 0L, 0)
                        else Toast.makeText(context, tr("Не удалось вступить"), Toast.LENGTH_SHORT).show()
                    }
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { joinPrompt = null }, primary = false) },
        )
    }

    // Тап по @username: ищем в Telegram. Пользователь или бот — профиль (в планшетном режиме в правой панели),
    // публичный канал или группа (id отрицательный) — сразу сам чат, как в обычном Telegram.
    val openUsername: (String) -> Unit = remember(navController, context) {
        { username: String ->
            scope.launch {
                val id = runCatching { container.chatRepository.resolveUsername(username) }
                    .onFailure { AppLog.w("Navigation", "username resolve failed", it) }
                    .getOrNull()
                if (id == null) {
                    Toast.makeText(context, tr("@{0} не найден", username), Toast.LENGTH_SHORT).show()
                } else if (id < 0) {
                    openChat(id, 0L)
                } else if (twoPaneNow.value) {
                    if (navController.currentDestination?.route != ROUTE_CHATS) {
                        navController.popBackStack(ROUTE_CHATS, inclusive = false)
                    }
                    setDetail(detailNow.value + DetailRoute.Profile(id))
                } else {
                    navController.navigate("profile/$id")
                }
            }
        }
    }

    // Тап по #хэштегу: отдельный экран поиска сообщений по тегу.
    val openHashtag: (String) -> Unit = remember(navController) {
        { tag: String -> navController.navigate("hashtag/" + android.net.Uri.encode(tag)) }
    }

    CompositionLocalProvider(
        LocalOpenLink provides openLink,
        LocalOpenUsername provides openUsername,
        LocalOpenHashtag provides openHashtag,
        LocalOpenMiniApp provides openMiniApp,
    ) {
        // Пружинное движение Expressive (spatial для сдвигов, effects для прозрачности); на слабых устройствах — прежние tween.
        val motion = MaterialTheme.motionScheme
        val lowTier = rememberDeviceTier() == DeviceTier.Low
        val slideSpec: FiniteAnimationSpec<IntOffset> =
            if (lowTier) tween(NavMillis, easing = FastOutSlowInEasing) else motion.defaultSpatialSpec()
        val fadeSpec: FiniteAnimationSpec<Float> =
            if (lowTier) tween(NavMillis / 2) else motion.defaultEffectsSpec()
        val slowFadeSpec: FiniteAnimationSpec<Float> =
            if (lowTier) tween(NavMillis) else motion.slowEffectsSpec()
        val baseFadeSpec: FiniteAnimationSpec<Float> =
            if (lowTier) tween(FadeMillis) else motion.defaultEffectsSpec()
        Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_SPLASH,
                // По умолчанию (заставка, вход) — плавное затухание.
                enterTransition = { fadeIn(baseFadeSpec) },
                exitTransition = { fadeOut(baseFadeSpec) },
                popEnterTransition = { fadeIn(baseFadeSpec) },
                popExitTransition = { fadeOut(baseFadeSpec) },
            ) {
                composable(ROUTE_SPLASH) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LoadingIndicator(contained = true)
                        }
                    }
                }
                composable(ROUTE_AUTH) {
                    val vm: AuthViewModel = viewModel(
                        factory = AuthViewModel.factory(container.authRepository, container.settings),
                    )
                    // Если добавляем аккаунт поверх уже существующего — даём вернуться назад.
                    val accounts by container.accountManager.accounts.collectAsState()
                    val activeId by container.accountManager.activeAccountId.collectAsState()
                    val previousId = remember(accounts, activeId) { container.accountManager.returnTargetId() }
                    AuthScreen(
                        viewModel = vm,
                        onBack = previousId?.let { id -> { container.accountManager.cancelAddAndRestart(id) } },
                    )
                }
                composable(
                    route = ROUTE_CHATS,
                    // Когда сверху открывается чат, главный экран слегка сдвигается влево и гаснет.
                    exitTransition = {
                        slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(slowFadeSpec)
                    },
                    popEnterTransition = {
                        slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(slowFadeSpec)
                    },
                ) {
                    // movableContentOf: вкладка, прокрутка и поиск не сбрасываются при складывании/раскладывании.
                    val mainPane = remember {
                        movableContentOf { selected: Long?, onOpenDetail: ((SettingsPage) -> Unit)?, settingsOnRight: Boolean ->
                            MainScreen(
                                container = container,
                                onOpenChat = { chatId -> openChat(chatId, 0L) },
                                onOpenMessage = { chatId, messageId -> openChat(chatId, messageId) },
                                selectedChatId = selected,
                                onOpenSettingsDetail = onOpenDetail,
                                detailShowsSettings = settingsOnRight,
                                onSettingsTabLeft = { if (detailNow.value.lastOrNull() is DetailRoute.Settings) setDetail(emptyList()) },
                                onOpenStories = { chatId, storyId -> navController.navigate("stories/$chatId/$storyId") },
                                onOpenProfile = { id ->
                                    if (twoPaneNow.value) setDetail(detailNow.value + DetailRoute.Profile(id))
                                    else navController.navigate("profile/$id")
                                },
                            )
                        }
                    }
                    val selectedChat = detail.firstNotNullOfOrNull { (it as? DetailRoute.Chat)?.chatId }
                    if (twoPane) {
                        val haptics = app.materialgram.core.ui.rememberHaptics()
                        val openSettingsDetail: (SettingsPage) -> Unit = { page ->
                            setDetail(listOf(DetailRoute.Settings(page.name)))
                        }
                        TwoPaneShell(
                            detail = detail.lastOrNull(),
                            listPane = { mainPane(selectedChat, openSettingsDetail, detail.lastOrNull() is DetailRoute.Settings) },
                            detailPane = { route -> DetailPane(route, detail, setDetail, container, navController) },
                        )
                        // Регистрируем после TwoPaneShell/MainScreen, чтобы «Назад» сначала закрывал правую панель.
                        BackHandler(enabled = detail.isNotEmpty()) {
                            haptics(app.materialgram.core.ui.Haptics.Kind.Tick)
                            setDetail(detail.dropLast(1))
                        }
                    } else {
                        mainPane(selectedChat, null, false)
                    }
                }
                composable(
                    route = ROUTE_STORIES,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }, navArgument("storyId") { type = NavType.IntType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments?.getLong("chatId") ?: 0L
                    val storyId = entry.arguments?.getInt("storyId") ?: 0
                    val vm: StoryViewerViewModel = viewModel(
                        key = "story-$chatId-$storyId",
                        factory = StoryViewerViewModel.factory(container.stories, container.chatRepository, chatId, storyId),
                    )
                    StoriesScreen(viewModel = vm, onBack = goBackSafe)
                }
                composable(
                    route = ROUTE_CHAT,
                    arguments = listOf(
                        navArgument("chatId") { type = NavType.LongType },
                        navArgument("messageId") {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                        navArgument("topicId") {
                            type = NavType.IntType
                            defaultValue = 0
                        },
                    ),
                    // Чат выезжает справа и уезжает обратно вправо.
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments!!.getLong("chatId")
                    val messageId = entry.arguments!!.getLong("messageId")
                    val topicId = entry.arguments!!.getInt("topicId")
                    ChatOrTopics(
                        container = container,
                        chatId = chatId,
                        messageId = messageId,
                        topicId = topicId,
                        onBack = goBackSafe,
                        onOpenTopic = { id -> navController.navigate("chat/$chatId?topicId=$id") },
                        onOpenChatProfile = { navController.navigate("profile/$chatId") },
                        onOpenProfile = { id -> navController.navigate("profile/$id") },
                        onCall = { userId, video -> container.callManager.startCall(userId, video) },
                        onOpenComments = { c, m -> navController.navigate("comments/$c/$m") },
                        onOpenForward = { c, m -> navController.navigate("chat/$c?messageId=$m") },
                    )
                }

                commentsRoute(navController, container)

                composable(
                    route = ROUTE_HASHTAG,
                    arguments = listOf(navArgument("tag") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val tag = entry.arguments?.getString("tag").orEmpty()
                    HashtagSearchScreen(
                        container = container,
                        tag = tag,
                        onBack = goBackSafe,
                        // На планшете чат открывается в правой панели, поэтому экран тега закрываем.
                        onOpenMessage = { c, m ->
                            if (twoPaneNow.value) navController.popBackStack()
                            openChat(c, m)
                        },
                    )
                }
                composable(
                    route = ROUTE_BROWSER,
                    arguments = listOf(navArgument("url") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    BrowserScreen(
                        initialUrl = entry.arguments?.getString("url").orEmpty(),
                        onClose = goBackSafe,
                    )
                }
                composable(
                    route = ROUTE_IV,
                    arguments = listOf(navArgument("url") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val ivUrl = entry.arguments?.getString("url").orEmpty()
                    InstantViewScreen(
                        container = container,
                        url = ivUrl,
                        onClose = goBackSafe,
                        onOpenInBrowser = { u ->
                            navController.popBackStack()
                            if (inAppBrowser) navController.navigate("browser/${Uri.encode(u)}")
                            else openExternally(context, u)
                        },
                        onOpenLink = { openLinkNow.value(it) },
                    )
                }
                composable(
                    route = ROUTE_PROFILE,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments!!.getLong("chatId")
                    val vm: ProfileViewModel = viewModel(
                        key = "profile-$chatId",
                        factory = ProfileViewModel.factory(container.chatRepository, container.giftRepository, chatId),
                    )
                    ProfileScreen(
                        viewModel = vm,
                        onBack = goBackSafe,
                        onOpenChat = {
                            // Если профиль открыт из этого же чата — просто возвращаемся, иначе открываем чат.
                            val prev = navController.previousBackStackEntry
                            if (prev?.destination?.route == ROUTE_CHAT && prev.arguments?.getLong("chatId") == chatId) {
                                goBackSafe()
                            } else {
                                navController.navigate("chat/$chatId")
                            }
                        },
                        onLeft = {
                            if (!navController.popBackStack(ROUTE_CHATS, inclusive = false)) {
                                navController.navigate(ROUTE_CHATS) { popUpTo(0) { inclusive = true } }
                            }
                        },
                        onCall = { userId, video -> container.callManager.startCall(userId, video) },
                        onOpenAdmin = { id -> navController.navigate("groupadmin/$id") },
                        onOpenChatId = { id -> navController.navigate("chat/$id") },
                        settings = container.settings,
                        accountManager = container.accountManager,
                    )
                }
                composable(
                    route = ROUTE_GROUP_ADMIN,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                    enterTransition = {
                        slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
                    },
                    popExitTransition = {
                        slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
                    },
                ) { entry ->
                    val chatId = entry.arguments!!.getLong("chatId")
                    val vm: GroupAdminViewModel = viewModel(
                        key = "groupadmin-$chatId",
                        factory = GroupAdminViewModel.factory(container.groupAdmin, container.chatRepository, chatId),
                    )
                    GroupAdminScreen(
                        viewModel = vm,
                        onBack = goBackSafe,
                        onOpenProfile = { id -> navController.navigate("profile/$id") },
                    )
                }
            }
            MiniAppHost(
                request = miniApp,
                repository = container.chatRepository,
                openLink = openLink,
                onClose = { miniApp = null },
            )
            openedNftGift?.let { nft ->
                app.materialgram.feature.gift.ui.GiftDetailsFullDialog(
                    standaloneUpgraded = nft,
                    canManage = false,
                    giftRepository = container.giftRepository,
                    chatRepository = container.chatRepository,
                    onDismiss = { openedNftGift = null },
                )
            }
        }
    }
}

private fun NavBackStackEntry.toDetailRoute(): DetailRoute? {
    val id = arguments?.getLong("chatId") ?: return null
    return when (destination.route) {
        ROUTE_CHAT -> DetailRoute.Chat(id, arguments?.getLong("messageId") ?: 0L, arguments?.getInt("topicId") ?: 0)
        ROUTE_PROFILE -> DetailRoute.Profile(id)
        else -> null
    }
}

/** Правая панель: чат или профиль, навигация — по собственному стеку. */
@Composable
private fun DetailPane(
    route: DetailRoute,
    stack: List<DetailRoute>,
    setStack: (List<DetailRoute>) -> Unit,
    container: AppContainer,
    navController: NavHostController,
) {
    when (route) {
        is DetailRoute.Settings -> {
            val page = runCatching { SettingsPage.valueOf(route.page) }.getOrDefault(SettingsPage.Home)
            SettingsDetailPane(
                page = page,
                canGoBack = stack.size > 1,
                container = container,
                onBack = { setStack(stack.dropLast(1)) },
                // «Домой» закрывает правую панель, остальные страницы кладутся в стек поверх текущей.
                onNavigate = { next ->
                    if (next == SettingsPage.Home) setStack(emptyList()) else setStack(stack + DetailRoute.Settings(next.name))
                },
                onOpenChat = { id -> setStack(listOf(DetailRoute.Chat(id))) },
            )
        }
        is DetailRoute.Chat -> {
            ChatOrTopics(
                container = container,
                chatId = route.chatId,
                messageId = route.messageId,
                topicId = route.topicId,
                onBack = { setStack(stack.dropLast(1)) },
                // Корневой чат правой панели не имеет «Назад»; чат, открытый из профиля, — имеет.
                showBack = stack.size > 1,
                onOpenTopic = { id -> setStack(stack + DetailRoute.Chat(route.chatId, 0L, id)) },
                onOpenChatProfile = { setStack(stack + DetailRoute.Profile(route.chatId)) },
                onOpenProfile = { id -> setStack(stack + DetailRoute.Profile(id)) },
                onCall = { userId, video -> container.callManager.startCall(userId, video) },
                onOpenComments = { c, m -> navController.navigate("comments/$c/$m") },
                onOpenForward = { c, m -> setStack(stack + DetailRoute.Chat(c, m)) },
            )
        }
        is DetailRoute.Profile -> {
            val vm: ProfileViewModel = viewModel(
                key = "profile-${route.chatId}",
                factory = ProfileViewModel.factory(container.chatRepository, container.giftRepository, route.chatId),
            )
            // На широкой панели профиль не растягиваем: колонка до 640dp по центру.
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(Modifier.widthIn(max = 640.dp).fillMaxHeight()) {
                    ProfileScreen(
                        viewModel = vm,
                        onBack = { setStack(stack.dropLast(1)) },
                        onOpenChat = {
                            val prev = stack.getOrNull(stack.size - 2)
                            if (prev is DetailRoute.Chat && prev.chatId == route.chatId) setStack(stack.dropLast(1))
                            else setStack(listOf(DetailRoute.Chat(route.chatId)))
                        },
                        onLeft = { setStack(emptyList()) },
                        onCall = { userId, video -> container.callManager.startCall(userId, video) },
                        onOpenAdmin = { id -> navController.navigate("groupadmin/$id") },
                        onOpenChatId = { id -> setStack(stack + DetailRoute.Chat(id)) },
                        settings = container.settings,
                        accountManager = container.accountManager,
                    )
                }
            }
        }
    }
}