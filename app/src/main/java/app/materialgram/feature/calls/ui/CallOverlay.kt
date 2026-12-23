package app.materialgram.feature.calls.ui

import app.materialgram.core.i18n.tr
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.materialgram.core.settings.GlassSettings
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.glass.BackdropState
import app.materialgram.core.ui.glass.LocalGlass
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.rememberReduceMotion
import app.materialgram.feature.calls.data.ActiveCall
import app.materialgram.feature.calls.data.AudioRoute
import app.materialgram.feature.calls.data.CallManager
import app.materialgram.feature.calls.data.CallPhase
import app.materialgram.feature.calls.data.TgCallsEngine
import app.materialgram.feature.chat.data.ChatRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Полноэкранный экран видео/аудио звонка: кнопки с подписями и анимации появления, нажатий и смены состояний. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CallOverlay(manager: CallManager, chats: ChatRepository, backdrop: BackdropState) {
    val context = LocalContext.current
    val call by manager.call.collectAsState()
    val route by manager.route.collectAsState()

    fun has(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    // Какой ответ выбрал пользователь, пока шёл запрос разрешений («Видео» или «Голос»).
    var pendingVideo by remember { mutableStateOf(false) }
    val acceptPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (has(Manifest.permission.RECORD_AUDIO)) {
            // Без разрешения на камеру принимаем звонок без видео, а не роняем его.
            manager.accept(withVideo = pendingVideo && has(Manifest.permission.CAMERA))
        } else {
            Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
        }
    }

    val requestPermissions: (Boolean) -> Unit = { withVideo ->
        // Bluetooth не обязателен: без него звонок идёт через динамик, поэтому его отказ не должен
        // заново открывать системное окно при каждом ответе.
        val required = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (withVideo) add(Manifest.permission.CAMERA)
        }
        if (required.all(::has)) {
            manager.accept(withVideo = withVideo)
        } else {
            pendingVideo = withVideo
            val ask = required.filterNot(::has) +
                    listOfNotNull(Manifest.permission.BLUETOOTH_CONNECT.takeUnless(::has))
            acceptPermissions.launch(ask.toTypedArray())
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            manager.toggleCamera(true)
        } else {
            Toast.makeText(context, tr("Нужен доступ к камере"), Toast.LENGTH_SHORT).show()
        }
    }
    val onToggleCamera: (Boolean) -> Unit = { enable ->
        if (!enable || has(Manifest.permission.CAMERA)) {
            manager.toggleCamera(enable)
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }
    val remoteVideoFlow = remember(manager.engine) {
        (manager.engine as? TgCallsEngine)?.remoteVideoActive ?: MutableStateFlow(false)
    }
    val remoteVideo by remoteVideoFlow.collectAsState()
    val frontFlow = remember(manager.engine) {
        (manager.engine as? TgCallsEngine)?.frontCamera ?: MutableStateFlow(true)
    }
    val frontCamera by frontFlow.collectAsState()

    // Последний звонок держим, чтобы экран успел проиграть анимацию закрытия.
    var lastCall by remember { mutableStateOf<ActiveCall?>(null) }
    if (call != null) lastCall = call

    val base = LocalGlass.current
    val overlayGlass = remember(base) {
        GlassSettings(blurRadius = maxOf(base.blurRadius, 40f), opacity = 0.55f)
    }

    // Свёрнутый звонок — это плавающая панель поверх любого экрана: чаты остаются доступны,
    // звук живёт в CallManager и не зависит от навигации.
    var minimized by rememberSaveable { mutableStateOf(false) }
    var minimizedCallId by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(call?.id) {
        val id = call?.id ?: return@LaunchedEffect
        if (minimizedCallId != id) {
            minimizedCallId = id
            minimized = false
        }
    }
    LaunchedEffect(minimized) { manager.uiMinimized = minimized }
    BackHandler(enabled = call != null && !minimized) { minimized = true }

    MaterialExpressiveTheme(motionScheme = MotionScheme.expressive()) {
        AnimatedVisibility(
            visible = call != null,
            enter = fadeIn(tween(260)) +
                slideInVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { it / 8 } +
                scaleIn(initialScale = 0.95f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 10 } + scaleOut(tween(220), targetScale = 0.97f),
        ) {
            val c = lastCall ?: return@AnimatedVisibility
            if (minimized) {
                Box(Modifier.fillMaxSize()) {
                    MiniCallBar(
                        c = c,
                        manager = manager,
                        chats = chats,
                        onExpand = { minimized = false },
                        onAccept = requestPermissions,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            } else {
                CallContent(
                    c = c,
                    manager = manager,
                    chats = chats,
                    backdrop = backdrop,
                    glass = overlayGlass,
                    route = route,
                    remoteVideo = remoteVideo,
                    frontCamera = frontCamera,
                    onAccept = requestPermissions,
                    onToggleCamera = onToggleCamera,
                    onMinimize = { minimized = true },
                )
            }
        }
    }
}

@Composable
private fun MiniCallBar(
    c: ActiveCall,
    manager: CallManager,
    chats: ChatRepository,
    onExpand: () -> Unit,
    onAccept: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val green = Color(0xFF2EB85C)
    val incoming = !c.isOutgoing && c.phase == CallPhase.RINGING

    var elapsed by remember(c.startedAtMillis) { mutableStateOf(0) }
    LaunchedEffect(c.startedAtMillis, c.phase) {
        val start = c.startedAtMillis ?: return@LaunchedEffect
        while (c.phase == CallPhase.ACTIVE) {
            elapsed = ((System.currentTimeMillis() - start) / 1000).toInt()
            delay(500)
        }
    }
    val status = when {
        c.phase == CallPhase.ACTIVE -> "%d:%02d".format(elapsed / 60, elapsed % 60)
        incoming -> if (c.isVideo) tr("Входящий видеозвонок") else tr("Входящий звонок")
        c.phase == CallPhase.CONNECTING -> c.message ?: tr("Соединение…")
        else -> c.message ?: tr("Звонок")
    }

    Surface(
        onClick = onExpand,
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerHigh.copy(alpha = 0.97f),
        contentColor = scheme.onSurface,
        tonalElevation = 4.dp,
        shadowElevation = 10.dp,
        modifier = modifier.widthIn(max = 560.dp).fillMaxWidth(),
    ) {
        Row(
            Modifier.heightIn(min = 58.dp).padding(start = 9.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FileAvatar(
                title = c.title,
                fileId = c.avatarFileId,
                fileState = { id -> chats.fileState(id) },
                size = 40.dp,
                shape = CircleShape,
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.title.ifBlank { tr("Звонок") },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (c.phase == CallPhase.ACTIVE) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(green))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        status,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (incoming) {
                    MiniCallButton(Icons.Filled.CallEnd, tr("Отклонить"), scheme.error, scheme.onError) { manager.hangUp() }
                    MiniCallButton(Icons.Filled.Call, tr("Ответить"), green, Color.White) { onAccept(c.isVideo) }
                } else {
                    MiniCallButton(
                        icon = if (c.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        label = if (c.muted) tr("Включить микрофон") else tr("Выключить микрофон"),
                        container = if (c.muted) scheme.primary else scheme.surfaceContainerHighest,
                        content = if (c.muted) scheme.onPrimary else scheme.onSurface,
                    ) { manager.setMuted(!c.muted) }
                    MiniCallButton(Icons.Filled.CallEnd, tr("Завершить"), scheme.error, scheme.onError) { manager.hangUp() }
                    MiniCallButton(
                        Icons.Filled.OpenInFull,
                        tr("Развернуть звонок"),
                        scheme.secondaryContainer,
                        scheme.onSecondaryContainer,
                    ) { onExpand() }
                }
            }
        }
    }
}

@Composable
private fun MiniCallButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = Modifier.size(42.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun CallContent(
    c: ActiveCall,
    manager: CallManager,
    chats: ChatRepository,
    backdrop: BackdropState,
    glass: GlassSettings,
    route: AudioRoute,
    remoteVideo: Boolean,
    frontCamera: Boolean,
    onAccept: (Boolean) -> Unit,
    onToggleCamera: (Boolean) -> Unit,
    onMinimize: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var elapsed by remember(c.startedAtMillis) { mutableStateOf(0) }
    LaunchedEffect(c.startedAtMillis, c.phase) {
        val start = c.startedAtMillis ?: return@LaunchedEffect
        while (c.phase == CallPhase.ACTIVE) {
            elapsed = ((System.currentTimeMillis() - start) / 1000).toInt()
            delay(500)
        }
    }

    val status = when {
        c.phase == CallPhase.ACTIVE -> "%d:%02d".format(elapsed / 60, elapsed % 60)
        c.phase == CallPhase.RINGING && !c.isOutgoing -> if (c.isVideo) "Входящий видеозвонок" else "Входящий звонок"
        else -> c.message ?: ""
    }
    val incoming = !c.isOutgoing && c.phase == CallPhase.RINGING
    // Ключ смены текста: таймер не перерисовывается каждую секунду, анимируется только смена этапа.
    val statusKey = if (c.phase == CallPhase.ACTIVE) "timer" else status

    Box(
        Modifier
            .fillMaxSize()
            .glass(backdrop, glass, RectangleShape, scheme.surfaceContainerLowest)
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
    ) {
        // Входящий звонок получает живой градиентный фон: он появляется только на время звонка
        // и не тратит ресурсы, когда звонок уже принят.
        if (incoming) {
            IncomingCallAura(
                primary = scheme.primary,
                tertiary = scheme.tertiary,
                base = scheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 1. Удалённый видеопоток. Флаг «собеседник шлёт видео» приходит раньше кадров (а иногда кадры не
        // приходят вовсе), поэтому аватар прячем только после первого реально отрисованного кадра.
        val wantRemote = c.phase == CallPhase.ACTIVE && remoteVideo
        var remoteFrameShown by remember(c.id) { mutableStateOf(false) }
        LaunchedEffect(wantRemote) { if (!wantRemote) remoteFrameShown = false }
        val showRemote = wantRemote && remoteFrameShown
        if (wantRemote) {
            VideoSurface(
                videoSinkSetter = { sink -> (manager.engine as? TgCallsEngine)?.remoteVideoSink = sink },
                modifier = Modifier.fillMaxSize(),
                onFirstFrame = { remoteFrameShown = true },
            )
        }

        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Свернуть звонок в плавающую панель, чтобы вернуться в чаты.
            Surface(
                onClick = onMinimize,
                shape = CircleShape,
                color = scheme.surfaceContainerHigh.copy(alpha = 0.9f),
                contentColor = scheme.onSurface,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp).size(44.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.CloseFullscreen,
                        contentDescription = tr("Свернуть звонок"),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // 2. Аватар, имя и статус: при видео плавно уходят, пока нет кадра — на экране.
            AnimatedVisibility(
                visible = !showRemote,
                enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.92f, animationSpec = tween(250)),
                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f, animationSpec = tween(200)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(top = 60.dp, start = 24.dp, end = if (c.isVideo && c.phase == CallPhase.ACTIVE) 124.dp else 24.dp, bottom = 240.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CallAvatar(c, chats, ringing = incoming)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        c.title.ifEmpty { "Звонок" },
                        style = MaterialTheme.typography.headlineLargeEmphasized,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    AnimatedContent(
                        targetState = statusKey,
                        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(160))) },
                        label = "callStatus",
                    ) { key ->
                        // Для активного звонка ключ — "timer": текст берём из живого статуса, чтобы он шёл каждую секунду.
                        val text = if (key == "timer") status else key
                        if (text.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = if (c.phase == CallPhase.ACTIVE) scheme.primaryContainer else scheme.secondaryContainer,
                                contentColor = if (c.phase == CallPhase.ACTIVE) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
                            ) {
                                Text(
                                    text,
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = (c.phase == CallPhase.ACTIVE || c.phase == CallPhase.CONNECTING) &&
                                c.message == null && c.emojis.isNotEmpty(),
                        enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(24.dp))
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface,
                            ) {
                                Column(
                                    Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(c.emojis.joinToString("  "), fontSize = 32.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Сверьте эмодзи с собеседником",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Своё видео: плавно появляется, перетаскивается и пружинно возвращается в угол.
            AnimatedVisibility(
                visible = c.isVideo && c.phase == CallPhase.ACTIVE,
                enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.8f, animationSpec = tween(250)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                val scope = rememberCoroutineScope()
                val offsetX = remember { Animatable(0f) }
                val offsetY = remember { Animatable(0f) }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                        .padding(top = 60.dp, end = 12.dp, bottom = 12.dp, start = 12.dp)
                        .size(96.dp, 136.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(2.dp, scheme.surfaceContainerHighest, RoundedCornerShape(28.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    scope.launch { offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                                    scope.launch { offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offsetX.snapTo(offsetX.value + dragAmount.x)
                                        offsetY.snapTo(offsetY.value + dragAmount.y)
                                    }
                                },
                            )
                        },
                ) {
                    VideoSurface(
                        videoSinkSetter = { sink -> (manager.engine as? TgCallsEngine)?.localVideoSink = sink },
                        isOverlay = true,
                        mirror = frontCamera,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // 4. Кнопки (M3 Expressive): входящий — связанная группа сегментов, активный — панель переключателей и широкая «Завершить».
            val green = Color(0xFF2EB85C)
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedContent(
                    targetState = incoming,
                    transitionSpec = {
                        (fadeIn(tween(220)) +
                            slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it / 4 } +
                            scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)))
                            .togetherWith(fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.96f))
                    },
                    label = "callControls",
                ) { isIncoming ->
                    if (isIncoming) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CallSegmentButton(
                                icon = Icons.Filled.CallEnd,
                                label = "Отклонить",
                                onClick = { manager.hangUp() },
                                container = scheme.error,
                                content = scheme.onError,
                                modifier = Modifier.weight(1f),
                                leftEdge = true,
                            )
                            CallSegmentButton(
                                icon = Icons.Filled.Call,
                                label = "Голос",
                                onClick = { onAccept(false) },
                                container = green,
                                content = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            CallSegmentButton(
                                icon = Icons.Filled.Videocam,
                                label = "Видео",
                                onClick = { onAccept(true) },
                                container = green,
                                content = Color.White,
                                modifier = Modifier.weight(1f),
                                rightEdge = true,
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(36.dp),
                                color = scheme.surfaceContainer.copy(alpha = 0.92f),
                            ) {
                                Row(
                                    Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    CallActionButton(
                                        icon = if (c.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        label = if (c.muted) "Включить" else "Микрофон",
                                        onClick = { manager.setMuted(!c.muted) },
                                        active = c.muted,
                                    )
                                    CallActionButton(
                                        icon = if (c.isVideo) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                        label = "Камера",
                                        onClick = { onToggleCamera(!c.isVideo) },
                                        active = c.isVideo,
                                    )
                                    AnimatedVisibility(
                                        visible = c.phase == CallPhase.ACTIVE,
                                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.6f) + expandHorizontally(),
                                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.6f) + shrinkHorizontally(),
                                    ) {
                                        val (routeIcon, routeLabel) = when (route) {
                                            AudioRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp to "Динамик"
                                            AudioRoute.BLUETOOTH -> Icons.Filled.Bluetooth to "Bluetooth"
                                            AudioRoute.EARPIECE -> Icons.Filled.PhoneInTalk to "Разговор"
                                        }
                                        CallActionButton(
                                            icon = routeIcon,
                                            label = routeLabel,
                                            onClick = { manager.cycleRoute() },
                                            active = route != AudioRoute.EARPIECE,
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = c.isVideo,
                                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.6f) + expandHorizontally(),
                                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.6f) + shrinkHorizontally(),
                                    ) {
                                        CallActionButton(
                                            icon = Icons.Filled.Cameraswitch,
                                            label = "Перевернуть",
                                            onClick = { manager.switchCamera() },
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            CallWideButton(
                                icon = Icons.Filled.CallEnd,
                                label = "Завершить",
                                onClick = { manager.hangUp() },
                                container = scheme.error,
                                content = scheme.onError,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Живой фон входящего звонка: два мягких цветовых пятна и градиент, без размытия и лишних слоёв. */
@Composable
private fun IncomingCallAura(
    primary: Color,
    tertiary: Color,
    base: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val transition = rememberInfiniteTransition(label = "incomingAura")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "incomingAuraPhase",
    )
    val p = if (reduceMotion) 0.34f else phase
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primary.copy(alpha = 0.22f),
                    base,
                    tertiary.copy(alpha = 0.18f),
                ),
                start = Offset(w * (0.10f + 0.65f * p), 0f),
                end = Offset(w * (0.90f - 0.65f * p), h),
            ),
        )
        val firstCenter = Offset(w * (0.24f + 0.16f * p), h * 0.20f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.30f), Color.Transparent),
                center = firstCenter,
                radius = w * 0.62f,
            ),
            radius = w * 0.62f,
            center = firstCenter,
        )
        val secondCenter = Offset(w * (0.80f - 0.14f * p), h * 0.56f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.26f), Color.Transparent),
                center = secondCenter,
                radius = w * 0.55f,
            ),
            radius = w * 0.55f,
            center = secondCenter,
        )
    }
}

/** Аватар в форме Cookie на «солнечном» фоне M3 Expressive. Во время входящего — дышит и пускает кольца. */
@Composable
private fun CallAvatar(c: ActiveCall, chats: ChatRepository, ringing: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = rememberReduceMotion()
    val transition = rememberInfiniteTransition(label = "callAvatarPulse")
    val firstRing by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "callRing1",
    )
    val secondRing by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, delayMillis = 1000, easing = LinearEasing), RepeatMode.Restart),
        label = "callRing2",
    )
    val breathe by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "callBreathe",
    )
    Box(Modifier.size(232.dp), contentAlignment = Alignment.Center) {
        if (ringing) {
            Canvas(Modifier.size(300.dp)) {
                val baseRadius = 116.dp.toPx()
                val extra = if (reduceMotion) 0f else 34.dp.toPx()
                val alpha = if (reduceMotion) 0.18f else null
                listOf(firstRing, secondRing).forEach { p ->
                    drawCircle(
                        color = scheme.primary.copy(alpha = alpha ?: ((1f - p) * 0.32f)),
                        radius = baseRadius + 5.dp.toPx() + p * extra,
                        style = Stroke(2.dp.toPx()),
                    )
                }
            }
        }
        Box(
            Modifier.graphicsLayer {
                val s = if (ringing && !reduceMotion) breathe else 1f
                scaleX = s
                scaleY = s
            },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(232.dp)
                    .clip(MaterialShapes.Sunny.toShape())
                    .background(scheme.secondaryContainer),
            )
            FileAvatar(
                title = c.title,
                fileId = c.avatarFileId,
                fileState = { id -> chats.fileState(id) },
                size = 168.dp,
                shape = MaterialShapes.Cookie9Sided.toShape(),
            )
        }
    }
}
