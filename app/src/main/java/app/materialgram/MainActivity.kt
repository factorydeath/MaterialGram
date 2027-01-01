package app.materialgram

import androidx.core.net.toUri

import androidx.core.content.edit

import android.annotation.SuppressLint

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.materialgram.core.di.AccountViewModelStores
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.materialgram.core.logging.AppLog
import app.materialgram.core.logging.CrashNoticeHost
import app.materialgram.feature.settings.appearance.HalloweenPromo
import app.materialgram.feature.settings.appearance.markHalloweenPromoSeen
import app.materialgram.feature.settings.appearance.shouldShowHalloweenPromo
import app.materialgram.feature.splash.ui.LaunchSplash
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import app.materialgram.core.ui.component.LocalOwnCustomBanner
import app.materialgram.core.ui.component.GlobalErrorHost
import app.materialgram.core.ui.globalMotionBlur
import app.materialgram.core.ui.component.OwnCustomBanner
import app.materialgram.core.ui.glass.LocalGlass
import app.materialgram.core.ui.glass.LocalPlates
import app.materialgram.core.ui.theme.MaterialGramTheme
import app.materialgram.core.ui.theme.isDarkTheme
import app.materialgram.feature.auth.data.AuthStep
import app.materialgram.feature.badge.ui.LocalBadgeChecker
import app.materialgram.feature.badge.ui.LocalCreatorUsers
import app.materialgram.feature.badge.ui.LocalGoldUsers
import app.materialgram.feature.badge.ui.LocalMaterialGramBanners
import app.materialgram.feature.badge.ui.LocalBadgeStyles
import app.materialgram.feature.badge.ui.LocalMaterialGramUsers
import app.materialgram.feature.notifications.ConnectionService
import app.materialgram.feature.notifications.NotificationCenter
import app.materialgram.feature.settings.player.MusicPlaybackService
import app.materialgram.feature.calls.ui.CallOverlay
import app.materialgram.feature.security.data.LockType
import app.materialgram.feature.security.ui.LockGate
import app.materialgram.navigation.MaterialGramNavHost

class MainActivity : ComponentActivity() {
    /** Текущий контейнер: при смене аккаунта подменяется на лету. */
    private val container get() = (application as MaterialGramApp).container

    private lateinit var notificationPermission: androidx.activity.result.ActivityResultLauncher<String>

    /** Тап по уведомлению несёт id чата: передаём его навигации. */
    private fun handleIntent(intent: Intent?) {
        // Ссылки t.me / tg:// из других приложений.
        if (intent?.action == Intent.ACTION_VIEW) {
            AppLog.i("MainActivity", "intent: open telegram/external link")
            intent.dataString?.let { container.pendingOpenUrl.value = it }
            intent.setData(null)
            return
        }
        if (intent != null && intent.getBooleanExtra(MusicPlaybackService.EXTRA_OPEN_MUSIC, false)) {
            AppLog.i("MainActivity", "intent: open music player")
            intent.removeExtra(MusicPlaybackService.EXTRA_OPEN_MUSIC)
            container.pendingOpenMusic.value = true
            return
        }
        if (intent == null || !intent.hasExtra(NotificationCenter.EXTRA_CHAT_ID)) return
        val target = container
        val chatId = intent.getLongExtra(NotificationCenter.EXTRA_CHAT_ID, 0L)
        intent.removeExtra(NotificationCenter.EXTRA_CHAT_ID)
        if (chatId == 0L || !target.notificationCenter.accepts(intent)) return
        AppLog.i("MainActivity", "intent: open chat from notification")
        target.notificationCenter.forgetChat(chatId)
        target.pendingOpenChat.value = chatId
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLog.section("Activity", "MainActivity.onCreate savedState=${savedInstanceState != null}")
        notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            AppLog.i("Activity", "notification permission granted=$it")
        }

        // Флаг защиты ставим до первого кадра, чтобы превью в «Недавних» не успело показать содержимое.
        applySecureFlag(
            container.appLock.settings.value.let {
                it.type != LockType.None && (it.secureScreen || container.appLock.locked.value)
            },
        )

        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val container by (application as MaterialGramApp).containerState.collectAsState()
            val accountStores = viewModel<AccountViewModelStores>()
            val baseTheme by container.settings.theme.collectAsState()
            val wallpaperStore = remember { app.materialgram.core.ui.wallpaper.WallpaperStore.get(applicationContext) }
            val adaptAccent by wallpaperStore.adaptAccent.collectAsState()
            val appWallpaper by wallpaperStore.appConfig.collectAsState()
            val chatWallpaper by wallpaperStore.config.collectAsState()
            // Акцент из обоев: пересчитывается при смене обоев, их цвета/света и переключателя.
            val wallpaperAccent by produceState<Int?>(null, adaptAccent, appWallpaper, chatWallpaper) {
                value = if (adaptAccent) wallpaperStore.accentColor() else null
            }
            val theme = remember(baseTheme, wallpaperAccent) {
                wallpaperAccent?.let { baseTheme.copy(dynamic = false, customAccent = it) } ?: baseTheme
            }
            val glass by container.settings.glass.collectAsState()
            val plates by container.plates.plates.collectAsState()
            val lock by container.appLock.settings.collectAsState()
            val locked by container.appLock.locked.collectAsState()
            val dark = isDarkTheme(theme)
            val secure = lock.type != LockType.None && lock.secureScreen
            val materialgramUsers by container.chatRepository.materialgramUsers.collectAsState()
            val goldUsers by container.chatRepository.goldUsers.collectAsState()
            val creatorUsers by container.chatRepository.creatorUsers.collectAsState()
            val materialgramBanners by container.chatRepository.banners.collectAsState()
            val badgeStyles by container.chatRepository.badgeStyles.collectAsState()
            val ownUserId by container.chatRepository.ownUserId.collectAsState()
            val customBannerVersion by container.settings.customBanner.collectAsState()
            val inCall by container.callManager.call.collectAsState()
            val authStep by container.authRepository.step.collectAsState(initial = AuthStep.Loading)
            val notifPrefs by container.settings.notifications.collectAsState()
            val startupError by container.startupError.collectAsState()
            // Масштаб интерфейса: меняем плотность для всего дерева (и dp, и sp).
            val uiScale = container.settings.chatPrefs.collectAsState().value.uiScale
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current
            val scaledDensity = remember(baseDensity, uiScale) {
                androidx.compose.ui.unit.Density(baseDensity.density * uiScale / 100f, baseDensity.fontScale)
            }
            var showSplash by rememberSaveable { mutableStateOf(savedInstanceState == null) }
            // Экран хеллоуинского ивента: один раз при запуске (при повороте не повторяется).
            var promoPending by rememberSaveable {
                mutableStateOf(savedInstanceState == null && shouldShowHalloweenPromo(this@MainActivity))
            }

            // После входа: запрашиваем разрешение на уведомления и поднимаем фоновое соединение.
            LaunchedEffect(authStep == AuthStep.Ready, notifPrefs.backgroundConnection) {
                if (authStep != AuthStep.Ready) return@LaunchedEffect
                val misc = getSharedPreferences("materialgram_misc", MODE_PRIVATE)
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED &&
                    !misc.getBoolean("notification_prompted", false)
                ) {
                    // Спрашиваем один раз: повторный запрос при каждом запуске раздражает,
                    // а после отказа система всё равно не покажет диалог.
                    misc.edit { putBoolean("notification_prompted", true) }
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (notifPrefs.backgroundConnection) {
                    ConnectionService.start(this@MainActivity)
                    askIgnoreBatteryOptimizations()
                }
            }

            // Секретный чат открыт — защищаем окно; настройка блокировки — защищает и диалоги.
            val secretOpen by app.materialgram.core.ui.SecureScreen.count.collectAsState()
            LaunchedEffect(secure, secretOpen > 0, locked) {
                app.materialgram.core.ui.SecureScreen.global.value = secure
                // Пока приложение заблокировано, прячем содержимое и из «Недавних»,
                // даже если пользователь не включил отдельную настройку «Скрывать содержимое».
                applySecureFlag(secure || locked)
            }

            // Входящий звонок должен быть виден и на заблокированном экране.
            LaunchedEffect(inCall != null) {
                setShowWhenLocked(inCall != null)
                setTurnScreenOn(inCall != null)
            }

            // Иконки статус-бара и навигации должны быть контрастны выбранной теме,
            // даже если она отличается от системной.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            MaterialGramTheme(settings = theme) {
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides scaledDensity,
                    LocalGlass provides glass,
                    LocalPlates provides plates,
                    LocalMaterialGramUsers provides materialgramUsers,
                    LocalGoldUsers provides goldUsers,
                    LocalCreatorUsers provides creatorUsers,
                    LocalMaterialGramBanners provides materialgramBanners,
                    LocalBadgeStyles provides badgeStyles,
                    LocalOwnCustomBanner provides
                            if (ownUserId != 0L && customBannerVersion > 0L) OwnCustomBanner(ownUserId, customBannerVersion) else null,
                    LocalBadgeChecker provides container.chatRepository::checkBadge,
                ) {
                    Box(Modifier.fillMaxSize().globalMotionBlur()) {
                        LockGate(container.appLock, promptEnabled = !showSplash) {
                            // Смена аккаунта: новое поколение контейнера сбрасывает навигацию, rememberSaveable и ViewModel.
                            val storesOwner = remember(container.generation) { accountStores.ownerFor(container.generation) }
                            CompositionLocalProvider(LocalViewModelStoreOwner provides storesOwner) {
                                key(container.generation) { MaterialGramNavHost(container) }
                            }
                        }
                        // Заставка при холодном запуске (при повороте экрана не повторяется).
                        if (showSplash) LaunchSplash(onFinished = { showSplash = false })
                        // Ошибки действий из любого экрана: объяснение, подробности и повтор.
                        GlobalErrorHost()
                        // Прошлый запуск упал: предлагаем сразу отправить диагностику (после заставки).
                        if (!showSplash) CrashNoticeHost()
                        // Рассказ про ивент: после заставки и входа в аккаунт, один раз.
                        if (promoPending && !showSplash && authStep == AuthStep.Ready) {
                            HalloweenPromo(
                                onClose = {
                                    markHalloweenPromoSeen(this@MainActivity)
                                    promoPending = false
                                },
                            )
                        }
                        // Необязательный шаг старта упал (прокси, данные аккаунта): не прячем ошибку.
                        startupError?.takeIf { !showSplash }?.let { message ->
                            StartupErrorBanner(
                                message = message,
                                onRetry = { container.retryStartup() },
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }
                        // Звонок рисуется поверх замка: иначе экран блокировки перекрывает
                        // входящий вызов и кнопки «Принять/Отклонить» становятся недоступны.
                        CallOverlay(container.callManager, container.chatRepository)
                    }
                }
            }
        }
    }

    /** Без исключения из оптимизации батареи система усыпляет сеть, и сообщения приходят с большой задержкой. Спрашиваем один раз. */
    // MaterialGram ставится из GitHub и живёт в фоне (звонки, сообщения) — запрос оправдан вне Play.
    @SuppressLint("BatteryLife")
    private fun askIgnoreBatteryOptimizations() {
        val pm = getSystemService(android.os.PowerManager::class.java) ?: return
        val misc = getSharedPreferences("materialgram_misc", MODE_PRIVATE)
        if (pm.isIgnoringBatteryOptimizations(packageName) || misc.getBoolean("battery_prompted", false)) return
        misc.edit { putBoolean("battery_prompted", true) }
        runCatching {
            AppLog.i("Activity", "request battery optimization exemption")
            startActivity(
                Intent(
                    android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    "package:$packageName".toUri(),
                ),
            )
        }.onFailure { AppLog.w("Activity", "cannot request battery optimization exemption", it) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val activeCall = container.callManager.call.value
        if (activeCall != null && activeCall.isVideo && activeCall.phase == app.materialgram.feature.calls.data.CallPhase.ACTIVE &&
            !container.callManager.uiMinimized
        ) {
            // PiP может отказать (многооконный режим, устройство без PiP, окно не в нужном состоянии):
            // исключение отсюда роняло приложение прямо посреди звонка.
            if (!packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
            if (isInMultiWindowMode || isInPictureInPictureMode) return
            runCatching {
                val params = android.app.PictureInPictureParams.Builder()
                    .setAspectRatio(android.util.Rational(9, 16))
                    .build()
                enterPictureInPictureMode(params)
            }.onFailure { AppLog.w("Activity", "enter Picture-in-Picture failed", it) }
        }
    }

    override fun onStart() {
        super.onStart()
        AppLog.section("Activity", "MainActivity.onStart")
        // appVisible и блокировка живут на ProcessLifecycleOwner (см. MaterialGramApp): здесь только
        // то, что привязано к конкретной Activity.
        app.materialgram.core.ui.OwnContactMask.startWatching(this)
    }

    override fun onStop() {
        super.onStop()
        AppLog.section("Activity", "MainActivity.onStop")
        app.materialgram.core.ui.OwnContactMask.stopWatching(this)
    }

    override fun onDestroy() {
        AppLog.section("Activity", "MainActivity.onDestroy finishing=$isFinishing")
        super.onDestroy()
    }

    private fun applySecureFlag(secure: Boolean) {
        // Скриншоты разрешены везде, кроме секретных чатов (их флаг держит SecureWindowEffect).
        if (secure || app.materialgram.core.ui.SecureScreen.count.value > 0) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

@Composable
private fun StartupErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onRetry) { Text("Повторить") }
        }
    }
}
