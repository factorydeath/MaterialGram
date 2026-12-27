package app.materialgram.feature.auth.ui

import app.materialgram.core.logging.AppLog
import app.materialgram.core.i18n.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.core.settings.ProxyEntry
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.telegram.ConnectionStatus
import app.materialgram.feature.auth.data.AccountAlreadyAddedException
import app.materialgram.feature.auth.data.AuthRepository
import app.materialgram.feature.auth.data.AuthStep
import app.materialgram.feature.auth.data.CodeVia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class AuthViewModel(
    private val repository: AuthRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val step: StateFlow<AuthStep> = repository.step
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthStep.Loading)
    val connectionStatus: StateFlow<ConnectionStatus> = repository.connectionStatus

    /** Ошибка прокси: показывается в диалоге настроек и под статусом соединения. */
    val proxyError: StateFlow<String?> = repository.proxyError

    /** Сохранённые прокси и активный (то же хранилище, что и в «Данные и память»). */
    val proxies: StateFlow<List<ProxyEntry>> = settings.proxies
    val activeProxyId: StateFlow<String?> = settings.activeProxyId

    data class Ui(val busy: Boolean = false, val error: String? = null)

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()

    /** true — пользователь нажал «Изменить номер» / «Войти по номеру» и видит поле телефона поверх шага кода или QR. */
    private val _editPhone = MutableStateFlow(false)
    val editPhone: StateFlow<Boolean> = _editPhone.asStateFlow()

    private var activeJob: Job? = null

    init {
        // Сервер выбрал Firebase-SMS, который сторонний клиент получить не может: сразу просим другой способ,
        // как это делает официальный клиент (LoginActivity.resendCodeFromSafetyNet).
        viewModelScope.launch {
            repository.step.filterIsInstance<AuthStep.EnterCode>().collect { s ->
                if (s.via == CodeVia.Firebase && s.canResend) repository.fallbackFromFirebase()
            }
        }
    }

    fun submitPhone(phone: String) = run(onDone = { _editPhone.value = false }) { repository.sendPhone(phone) }
    fun submitCode(code: String) = run { repository.sendCode(code) }
    fun resendCode() = run { repository.resendCode() }
    fun submitPassword(password: String) = run { repository.sendPassword(password) }

    /** Повторная инициализация TDLib после ошибки запуска. */
    fun retryStartup() = run { repository.retryStartup() }

    fun clearProxyError() = repository.clearProxyError()

    fun cancelRequest() {
        activeJob?.cancel()
        activeJob = null
        _ui.update { Ui() }
    }

    fun startQr() {
        // QR уже запрошен (мы лишь «заглянули» на экран номера из QR) — просто возвращаемся к нему.
        if (step.value is AuthStep.QrLogin) {
            _ui.update { Ui() }
            _editPhone.value = false
            return
        }
        run(onDone = { _editPhone.value = false }) { repository.requestQr() }
    }
    fun startEditPhone() {
        cancelRequest()
        _editPhone.value = true
    }
    fun cancelEditPhone() {
        cancelRequest()
        _editPhone.value = false
    }

    /** Активный прокси в TDLib применяется автоматически (см. AppContainer.start). */
    fun saveProxy(entry: ProxyEntry) = settings.saveProxy(entry)
    fun deleteProxy(id: String) = settings.deleteProxy(id)
    fun selectProxy(id: String?) = settings.selectProxy(id)

    fun savedApiCredentials(): Pair<Int, String> = settings.getCustomApiCredentials()

    fun saveApiCredentials(apiIdRaw: String, apiHashRaw: String) {
        val id = apiIdRaw.trim().toIntOrNull()
        val hash = apiHashRaw.trim()
        if (id == null || id <= 0 || hash.length < 16) {
            _ui.update { it.copy(error = tr("Укажите корректные TG_API_ID и TG_API_HASH с my.telegram.org")) }
            return
        }
        settings.saveCustomApiCredentials(id, hash)
        run { repository.retryTdlibParameters() }
    }

    /** Ошибка исчезает, как только пользователь начинает править поле. */
    fun clearError() {
        _ui.update { if (it.error != null) it.copy(error = null) else it }
    }

    private fun run(onDone: () -> Unit = {}, block: suspend () -> Unit) {
        activeJob?.cancel()
        // LAZY + identity check: отменённая задача не должна сбрасывать busy/error новой.
        val job = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            _ui.update { Ui(busy = true) }
            try {
                withTimeout(AUTH_REQUEST_TIMEOUT_MS) { block() }
                _ui.update { Ui() }
                onDone()
            } catch (e: CancellationException) {
                if (activeJob !== kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]) return@launch
                if (e is kotlinx.coroutines.TimeoutCancellationException) {
                    AppLog.w("MaterialGramAuth", "auth request timed out")
                    _ui.update {
                        Ui(error = tr("Сервер Telegram не отвечает. Проверьте интернет или включите прокси"))
                    }
                } else {
                    _ui.update { Ui() }
                }
            } catch (e: Exception) {
                AppLog.w("MaterialGramAuth", "auth request failed: ${e.message}", e)
                if (activeJob !== kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]) return@launch
                _ui.update { Ui(error = humanize(e.message)) }
            }
        }
        activeJob = job
        job.start()
    }

    private fun humanize(raw: String?): String {
        val m = raw.orEmpty()
        return when {
            m.contains(AccountAlreadyAddedException.MESSAGE, true) ->
                tr("Этот номер уже добавлен в MaterialGram. Переключитесь на него в списке аккаунтов")
            m.contains("PHONE_NUMBER_INVALID", true) -> tr("Неверный номер телефона")
            m.contains("PHONE_NUMBER_BANNED", true) -> tr("Этот номер заблокирован в Telegram")
            m.contains("PHONE_CODE_EMPTY", true) || m.contains("PHONE_CODE_INVALID", true) -> tr("Неверный код")
            m.contains("PHONE_CODE_EXPIRED", true) -> tr("Код устарел, запросите новый")
            m.contains("PASSWORD_HASH_INVALID", true) -> tr("Неверный пароль")
            m.contains("PHONE_NUMBER_FLOOD", true) ->
                tr("С этим номером слишком часто удаляли и создавали аккаунт. Подождите несколько дней")
            m.contains("FLOOD", true) || m.contains("Too Many Requests", true) -> tr("Слишком много попыток, подождите немного")
            m.isBlank() -> tr("Неизвестная ошибка")
            else -> m
        }
    }

    companion object {
        private const val AUTH_REQUEST_TIMEOUT_MS = 25_000L

        fun factory(repository: AuthRepository, settings: SettingsRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AuthViewModel(repository, settings) }
        }
    }
}