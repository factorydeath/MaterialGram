package app.materialgram.feature.auth.ui

import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.core.i18n.tr
import androidx.compose.ui.graphics.Color
import app.materialgram.feature.splash.ui.HalloweenEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VpnKey
import app.materialgram.core.ui.component.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.Warning
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import app.materialgram.core.ui.component.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.component.openExternally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.materialgram.core.telegram.ConnectionStatus
import app.materialgram.core.ui.glass.LocalGlass
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.glass.rememberBackdropState
import app.materialgram.feature.auth.data.AuthStep
import app.materialgram.feature.auth.data.CodeVia
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    /** Есть другой аккаунт, в который уже входили: показываем «Назад» (null — возвращаться некуда). */
    onBack: (() -> Unit)? = null,
) {
    val realStep by viewModel.step.collectAsState()
    val editPhone by viewModel.editPhone.collectAsState()
    // «Изменить номер» / «Войти по номеру»: поле телефона показываем поверх шага кода или QR.
    // Пришли на экран номера из QR: показываем обычный экран входа (с «Прокси» и «QR-код»), а не режим «изменить номер».
    val fromQr = realStep is AuthStep.QrLogin
    val step = if (editPhone && (realStep is AuthStep.EnterCode || realStep is AuthStep.QrLogin)) AuthStep.EnterPhone else realStep
    val ui by viewModel.ui.collectAsState()
    val connection by viewModel.connectionStatus.collectAsState()
    // Перед отправкой номера один раз просим разрешения на звонки (порт onNextPressed из официального клиента).
    val phoneGate = rememberCallPermissionGate(onReady = viewModel::submitPhone)
    val proxies by viewModel.proxies.collectAsState()
    val activeProxyId by viewModel.activeProxyId.collectAsState()
    val proxyError by viewModel.proxyError.collectAsState()
    val activeProxy = proxies.firstOrNull { it.id == activeProxyId }
    var showProxy by remember { mutableStateOf(false) }
    var showApiKeys by remember { mutableStateOf(false) }
    var showFeatures by remember { mutableStateOf(false) }
    val backdrop = rememberBackdropState()
    val glassSettings = LocalGlass.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Пружины Expressive: пространственные для движения, «эффектные» для прозрачности.
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val moveSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    // Последний текст ошибки остаётся на экране, пока плашка плавно скрывается.
    var lastError by remember { mutableStateOf("") }
    LaunchedEffect(ui.error) { ui.error?.let { lastError = it } }

    // Системная «назад» на экране номера, открытом из шага кода или QR, возвращает на этот шаг.
    androidx.activity.compose.BackHandler(enabled = editPhone) { viewModel.cancelEditPhone() }

    Box(Modifier.fillMaxSize()) {
        AuthBackground(Modifier.backdropSource(backdrop))

        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val minHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = if (onBack != null) 68.dp else 24.dp,
                        bottom = 24.dp,
                    ),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val halloween = HalloweenEvent.isActive()
                Text(
                    "MaterialGram",
                    style = MaterialTheme.typography.displaySmallEmphasized,
                    color = if (halloween) Color(0xFFFF8A1F) else Color.Unspecified,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (halloween) "🎃 Happy Halloween! Telegram, настроенный под вас"
                    else "Telegram, настроенный под вас",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(32.dp))

                AuthGlassCard(backdrop) {
                    val connLabel = when (connection) {
                        ConnectionStatus.WaitingForNetwork -> tr("Нет сети — проверьте интернет или прокси")
                        ConnectionStatus.ConnectingToProxy -> tr("Подключение к прокси…")
                        ConnectionStatus.Connecting -> tr("Подключение к Telegram…")
                        ConnectionStatus.Updating, ConnectionStatus.Ready -> null
                    }
                    AnimatedVisibility(visible = connLabel != null && step != AuthStep.Loading && step != AuthStep.MissingCredentials) {
                        TextButton(onClick = { showProxy = true }) {
                            Text(connLabel.orEmpty(), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (proxyError != null) {
                        Text(
                            proxyError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (slideInHorizontally(moveSpec) { it / 3 } + fadeIn(fx))
                                .togetherWith(slideOutHorizontally(moveSpec) { -it / 3 } + fadeOut(fx))
                        },
                        label = "authStepTransition",
                    ) { s ->
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            when (s) {
                                AuthStep.Loading, AuthStep.Ready -> Box(
                                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) { LoadingIndicator(contained = true) }

                                AuthStep.MissingCredentials -> ApiCredentialsSetupCard(
                                    initialId = viewModel.savedApiCredentials().first.takeIf { it > 0 }?.toString().orEmpty(),
                                    initialHash = viewModel.savedApiCredentials().second,
                                    busy = ui.busy,
                                    onSave = { id, hash -> viewModel.saveApiCredentials(id, hash) },
                                    onProxy = { showProxy = true },
                                )

                                AuthStep.EnterPhone -> {
                                    val inner = 6.dp
                                    val outer = 28.dp
                                    AuthInputStep(
                                        kind = AuthFieldKind.Phone,
                                        title = "Вход",
                                        subtitle = "Введите номер телефона",
                                        label = "Номер телефона",
                                        hint = "В международном формате, например +380…",
                                        busy = ui.busy,
                                        onEdit = viewModel::clearError,
                                        onSubmit = phoneGate::request,
                                        onCancelBusy = viewModel::cancelRequest,
                                        bottomContent = if (editPhone && !fromQr) null else ({
                                            // Три кнопки вплотную (connected group M3): «Далее» сверху, «Прокси» и «QR-код» под ней.
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                FilledTonalButton(
                                                    onClick = { showProxy = true },
                                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                                    shape = RoundedCornerShape(inner, inner, inner, outer),
                                                ) {
                                                    androidx.compose.material3.Icon(
                                                        Icons.Filled.VpnKey,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        if (activeProxy == null) "Прокси" else "Прокси •",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = viewModel::startQr,
                                                    enabled = !ui.busy,
                                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                                    shape = RoundedCornerShape(inner, inner, outer, inner),
                                                ) {
                                                    androidx.compose.material3.Icon(
                                                        Icons.Filled.QrCodeScanner,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        "QR-код",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }),
                                    )
                                    if (editPhone && !fromQr) {
                                        Spacer(Modifier.height(8.dp))
                                        TextButton(onClick = viewModel::cancelEditPhone, enabled = !ui.busy) { Text("Отмена") }
                                    }
                                }

                                is AuthStep.QrLogin -> {
                                    AuthQrStep(link = s.link)
                                    Spacer(Modifier.height(4.dp))
                                    TextButton(onClick = viewModel::startEditPhone, enabled = !ui.busy) {
                                        Text("Войти по номеру телефона")
                                    }
                                }

                                is AuthStep.EnterCode -> {
                                    AuthInputStep(
                                        kind = AuthFieldKind.Code,
                                        title = "Код подтверждения",
                                        subtitle = (when (s.via) {
                                            CodeVia.Telegram -> tr("Мы отправили его в приложение Telegram на другом вашем устройстве. Нет другого устройства — запросите SMS ниже")
                                            CodeVia.Sms -> tr("Мы отправили его SMS-сообщением")
                                            CodeVia.Call -> tr("Вам позвонят и продиктуют код")
                                            CodeVia.MissedCall -> tr("Вам поступит пропущенный звонок — введите последние цифры номера звонившего")
                                            CodeVia.Fragment -> tr("Код отправлен через Fragment (раздел «Мои номера» на fragment.com)")
                                            CodeVia.Firebase -> tr("Telegram отправил код через Google — неофициальные клиенты его получить не могут. Запросите SMS ниже или войдите по QR-коду")
                                            CodeVia.Unknown -> tr("Мы отправили код на ваш номер")
                                        }) + if (s.phoneHint.isNotBlank()) "\n" + tr("Номер: {0}", s.phoneHint) else "",
                                        label = "Код",
                                        busy = ui.busy,
                                        onEdit = viewModel::clearError,
                                        onSubmit = viewModel::submitCode,
                                        onCancelBusy = viewModel::cancelRequest,
                                        bottomContent = {
                                            // Как на шаге номера: «Далее» сверху, под ней две кнопки вплотную (connected group M3).
                                            val inner = 6.dp
                                            val outer = 28.dp
                                            val pad = PaddingValues(horizontal = 12.dp)
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                FilledTonalButton(
                                                    onClick = viewModel::startEditPhone,
                                                    enabled = !ui.busy,
                                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                                    shape = RoundedCornerShape(inner, inner, inner, outer),
                                                    contentPadding = pad,
                                                ) {
                                                    androidx.compose.material3.Icon(
                                                        Icons.Filled.Edit,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        "Изменить номер",
                                                        maxLines = 1,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = viewModel::startQr,
                                                    enabled = !ui.busy,
                                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                                    shape = RoundedCornerShape(inner, inner, outer, inner),
                                                    contentPadding = pad,
                                                ) {
                                                    androidx.compose.material3.Icon(
                                                        Icons.Filled.QrCodeScanner,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        "QR-код",
                                                        maxLines = 1,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        },
                                    )
                                    // Код приходит не всегда в Telegram: даём запросить его повторно (SMS / звонок)
                                    // после таймаута, который назвал сервер.
                                    var left by remember(s.timeoutSec, s.canResend, s.via, s.nextVia, s.phoneHint) {
                                        mutableIntStateOf(s.timeoutSec)
                                    }
                                    LaunchedEffect(s.timeoutSec, s.canResend, s.via, s.nextVia, s.phoneHint) {
                                        while (left > 0) {
                                            delay(1_000)
                                            left--
                                        }
                                    }
                                    if (s.canResend) {
                                        TextButton(onClick = viewModel::resendCode, enabled = left <= 0 && !ui.busy) {
                                            Text(
                                                if (left > 0) tr("Запросить код ещё раз через {0} с", left)
                                                else when (s.nextVia) {
                                                    CodeVia.Sms -> "Не пришёл код? Отправить по SMS"
                                                    CodeVia.Call, CodeVia.MissedCall -> "Не пришёл код? Получить звонок"
                                                    else -> "Не пришёл код? Отправить ещё раз"
                                                },
                                            )
                                        }
                                    }
                                    // Опечатка в номере — главная причина «код не приходит»: «Изменить номер» и «QR-код» — в группе кнопок выше.
                                }

                                is AuthStep.EnterPassword -> AuthInputStep(
                                    kind = AuthFieldKind.Password,
                                    title = "Облачный пароль",
                                    subtitle = "Включена двухэтапная проверка",
                                    label = "Пароль",
                                    hint = s.hint.takeIf { it.isNotEmpty() }?.let { tr("Подсказка: {0}", it) },
                                    busy = ui.busy,
                                    onEdit = viewModel::clearError,
                                    onSubmit = viewModel::submitPassword,
                                    onCancelBusy = viewModel::cancelRequest,
                                )

                                is AuthStep.Unsupported -> AuthNotice(
                                    icon = Icons.Filled.Info,
                                    title = "Способ входа пока не поддерживается",
                                    text = s.description,
                                )

                                is AuthStep.StartupError -> AuthNotice(
                                    icon = Icons.Filled.Warning,
                                    title = "Не удалось запустить TDLib",
                                    text = s.description,
                                    actionLabel = "Повторить",
                                    onAction = { viewModel.retryStartup() },
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = ui.error != null,
                        enter = fadeIn(fx) + expandVertically(sizeSpec),
                        exit = fadeOut(fx) + shrinkVertically(sizeSpec),
                    ) {
                        AuthErrorBanner(lastError)
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    "Неофициальный клиент Telegram",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showFeatures = true }) {
                    androidx.compose.material3.Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Что умеет MaterialGram")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!(step == AuthStep.EnterPhone && (!editPhone || fromQr))) {
                        TextButton(onClick = { showProxy = true }) {
                            Text(
                                if (activeProxy == null) "Прокси" else tr("Прокси: {0}", activeProxy.title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (step !is AuthStep.MissingCredentials) {
                        TextButton(onClick = { showApiKeys = true }) {
                            Text("Ключи API", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Размытие фона под системными барами, как на остальных экранах.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topInset)
                .glass(backdrop, glassSettings, RectangleShape),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomInset)
                .glass(backdrop, glassSettings, RectangleShape),
        )

        if (onBack != null) {
            // Системная кнопка «назад» тоже отменяет добавление аккаунта.
            androidx.activity.compose.BackHandler(enabled = !editPhone, onBack = onBack)
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(8.dp),
            ) {
                androidx.compose.material3.Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                )
            }
        }

        phoneGate.Dialog()

        if (showFeatures) {
            AuthFeaturesSheet(onDismiss = { showFeatures = false })
        }

        if (showProxy) {
            ProxyManagerDialog(
                proxies = proxies,
                activeId = activeProxyId,
                onSelect = viewModel::selectProxy,
                onSave = viewModel::saveProxy,
                onDelete = viewModel::deleteProxy,
                error = proxyError,
                onDismiss = {
                    showProxy = false
                    viewModel.clearProxyError()
                },
            )
        }

        if (showApiKeys) {
            val (curId, curHash) = remember { viewModel.savedApiCredentials() }
            var idText by remember { mutableStateOf(curId.takeIf { it > 0 }?.toString().orEmpty()) }
            var hashText by remember { mutableStateOf(curHash) }
            app.materialgram.core.ui.component.AppDialog(
                onDismissRequest = { showApiKeys = false },
                title = { Text("Ключи API Telegram") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Укажите свои TG_API_ID и TG_API_HASH с my.telegram.org (API development tools).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = idText,
                            onValueChange = { idText = it.filter(Char::isDigit).take(12) },
                            label = { Text("TG_API_ID") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = hashText,
                            onValueChange = { hashText = it.trim().take(64) },
                            label = { Text("TG_API_HASH") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    DialogActionButton(
                        text = "Сохранить",
                        enabled = idText.isNotBlank() && hashText.length >= 16,
                        onClick = {
                            showApiKeys = false
                            viewModel.saveApiCredentials(idText, hashText)
                        },
                    )
                },
                dismissButton = {
                    DialogActionButton(text = "Отмена", onClick = { showApiKeys = false }, primary = false)
                },
            )
        }
    }
}

@Composable
private fun ApiCredentialsSetupCard(
    initialId: String,
    initialHash: String,
    busy: Boolean,
    onSave: (String, String) -> Unit,
    onProxy: () -> Unit,
) {
    val context = LocalContext.current
    var apiId by remember(initialId) { mutableStateOf(initialId) }
    var apiHash by remember(initialHash) { mutableStateOf(initialHash) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Icon(Icons.Filled.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Ключи API Telegram", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Для подключения к серверам Telegram введите свои API ID и API Hash из раздела API development tools на my.telegram.org.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = apiId,
                onValueChange = { apiId = it.filter(Char::isDigit).take(12) },
                label = { Text("API ID (число)") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = apiHash,
                onValueChange = { apiHash = it.trim().take(64) },
                label = { Text("API Hash") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSave(apiId, apiHash) },
                enabled = !busy && apiId.isNotBlank() && apiHash.length >= 16,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Сохранить и подключиться", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { openExternally(context, "https://my.telegram.org") }) {
                    Text("my.telegram.org", maxLines = 1)
                }
                TextButton(onClick = onProxy) {
                    Text("Прокси", maxLines = 1)
                }
            }
        }
    }
}