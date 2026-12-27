package app.materialgram.feature.auth.data

import app.materialgram.core.logging.AppLog
import app.materialgram.core.i18n.tr
import app.materialgram.core.telegram.TelegramClient
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.util.PhoneNumbers
import app.materialgram.feature.account.data.AccountManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.g000sha256.tdl.dto.AuthorizationState
import dev.g000sha256.tdl.dto.AuthorizationStateReady
import dev.g000sha256.tdl.dto.AuthorizationStateWaitEmailAddress
import dev.g000sha256.tdl.dto.AuthorizationStateWaitEmailCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitRegistration
import dev.g000sha256.tdl.dto.AuthorizationStateWaitCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitOtherDeviceConfirmation
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPassword
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPhoneNumber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

/** Упрощённые шаги авторизации для UI. */
sealed interface AuthStep {
    data object Loading : AuthStep
    data object MissingCredentials : AuthStep
    data object EnterPhone : AuthStep
    /** Вход по QR: [link] (tg://login?token=…) TDLib сам обновляет, пока QR не отсканирован. */
    data class QrLogin(val link: String) : AuthStep
    /**
     * [via] — куда Telegram отправил код (по имени типа из codeInfo), [timeoutSec] — через сколько секунд
     * можно запросить код повторно другим способом, [canResend] — есть ли следующий способ доставки,
     * [nextVia] — какой именно (SMS / звонок), [phoneHint] — номер, на который ушёл код (чтобы заметить опечатку).
     */
    data class EnterCode(
        val phoneHint: String,
        val via: CodeVia = CodeVia.Unknown,
        val timeoutSec: Int = 0,
        val canResend: Boolean = false,
        val nextVia: CodeVia? = null,
    ) : AuthStep
    data class EnterPassword(val hint: String) : AuthStep
    data object Ready : AuthStep
    data class Unsupported(val description: String) : AuthStep
    /** TDLib не удалось инициализировать; [description] — текст ошибки, кнопка «Повторить» перезапускает. */
    data class StartupError(val description: String) : AuthStep
}

enum class CodeVia { Telegram, Sms, Call, MissedCall, Firebase, Fragment, Unknown }

/** Номер уже добавлен как аккаунт (в оригинале диалог «AccountAlreadyLoggedIn» с переключением). */
class AccountAlreadyAddedException(val accountId: String) : Exception(MESSAGE) {
    companion object {
        const val MESSAGE = "ACCOUNT_ALREADY_ADDED"
    }
}

class AuthRepository(
    private val telegram: TelegramClient,
    private val codeSettings: PhoneAuthSettingsFactory,
    private val accounts: AccountManager,
) {

    private val lastPhone = MutableStateFlow("")

    /** Fallback с Firebase уже пробовали для текущего номера (защита от цикла повторных запросов). */
    private var firebaseFallbackUsed = false

    val connectionStatus = telegram.connectionStatus

    /** Ошибка применения прокси из настроек; показывается на экране входа и в диалоге. */
    val proxyError: StateFlow<String?> = telegram.proxyError

    val step: Flow<AuthStep> = combine(
        telegram.authState,
        telegram.credentialsMissing,
        telegram.startupError,
        lastPhone,
    ) { state, missing, startupError, phone ->
        when {
            missing -> AuthStep.MissingCredentials
            startupError != null -> AuthStep.StartupError(startupError)
            else -> state.toStep(phone)
        }
    }

    /** Работает и из шага «код» (смена номера), и из шага QR (переход на вход по номеру). */
    suspend fun sendPhone(phone: String) {
        AppLog.section("Auth", "send phone requested")
        val raw = phone.trim()
        val digits = raw.filter { it.isDigit() }
        val normalized = if (raw.startsWith("+")) "+$digits" else digits

        // Как в LoginActivity: номер, который уже залогинен в другом аккаунте, второй раз не добавляем.
        val duplicate = accounts.accounts.value.firstOrNull {
            !it.isBlank && it.phone.isNotEmpty() && PhoneNumbers.same(digits, it.phone)
        }
        if (duplicate != null) throw AccountAlreadyAddedException(duplicate.id)

        firebaseFallbackUsed = false
        val settings = withContext(Dispatchers.IO) { codeSettings.create(digits) }
        telegram.client.setAuthenticationPhoneNumber(
            phoneNumber = normalized,
            settings = settings,
        ).getOrThrow()
        lastPhone.value = raw
    }

    /** Запрос QR-входа: дальше TDLib сам присылает AuthorizationStateWaitOtherDeviceConfirmation со ссылкой. */
    suspend fun requestQr() {
        AppLog.section("Auth", "QR login requested")
        telegram.client.requestQrCodeAuthentication(otherUserIds = longArrayOf()).getOrThrow()
    }

    /** Повторный запрос кода следующим способом (SMS / звонок), когда в Telegram код не пришёл. */
    suspend fun resendCode() {
        AppLog.section("Auth", "code resend requested")
        telegram.client.resendAuthenticationCode().getOrThrow()
    }

    /**
     * Порт `resendCodeFromSafetyNet`: сервер выбрал доставку кода через Firebase, а получить его можно только
     * с токеном Play Integrity для проекта Telegram, который у стороннего клиента недоступен. Официальный клиент
     * в таком случае сразу просит сервер выслать код другим способом — делаем то же, один раз на номер.
     * Ошибки глушим: если TDLib ещё не разрешает повтор (не истёк таймаут), пользователь увидит подсказку
     * на экране кода и сможет запросить SMS вручную.
     */
    suspend fun fallbackFromFirebase() {
        if (firebaseFallbackUsed) return
        firebaseFallbackUsed = true
        try {
            telegram.client.resendAuthenticationCode().getOrThrow()
            AppLog.i("MaterialGramAuth", "firebase fallback requested SMS/call")
        } catch (e: Exception) {
            AppLog.w("MaterialGramAuth", "firebase fallback failed: ${e.message}")
        }
    }

    suspend fun sendCode(code: String) {
        AppLog.section("Auth", "code check requested")
        telegram.client.checkAuthenticationCode(code = code.trim()).getOrThrow()
    }

    suspend fun sendPassword(password: String) {
        AppLog.section("Auth", "password check requested")
        telegram.client.checkAuthenticationPassword(password = password).getOrThrow()
    }

    suspend fun retryTdlibParameters() {
        telegram.retryTdlibParameters()
    }

    suspend fun retryStartup() {
        telegram.retryStartup()
    }

    fun clearProxyError() = telegram.clearProxyError()

    private fun Any?.toVia(): CodeVia {
        val n = this?.let { it::class.simpleName }.orEmpty()
        return when {
            n.contains("TelegramMessage") -> CodeVia.Telegram
            n.contains("Firebase") -> CodeVia.Firebase
            n.contains("Fragment") -> CodeVia.Fragment
            n.contains("MissedCall") -> CodeVia.MissedCall
            n.contains("FlashCall") -> CodeVia.Call
            n.contains("Sms") -> CodeVia.Sms
            n.contains("Call") -> CodeVia.Call
            else -> CodeVia.Unknown
        }
    }

    private fun AuthorizationState?.toStep(phone: String): AuthStep = when (this) {
        null -> AuthStep.Loading
        is AuthorizationStateWaitPhoneNumber -> AuthStep.EnterPhone
        is AuthorizationStateWaitOtherDeviceConfirmation -> AuthStep.QrLogin(link)
        is AuthorizationStateWaitCode -> {
            // Диагностика «код не приходит»: каким способом Telegram решил его доставить.
            AppLog.i(
                "MaterialGramAuth",
                "WaitCode: type=${codeInfo.type::class.simpleName} next=${codeInfo.nextType?.let { it::class.simpleName }} timeout=${codeInfo.timeout}",
            )
            val via = codeInfo.type.toVia()
            // Как в LoginActivity.fillNextCodeParams: для кода «в приложении» таймера нет, а для остальных способов
            // сервер иногда присылает 0 — тогда ждём стандартные 60 с, иначе «отправить ещё раз» нажмут сразу.
            val timeout = if (via == CodeVia.Telegram) codeInfo.timeout else codeInfo.timeout.takeIf { it > 0 } ?: DEFAULT_RESEND_TIMEOUT_SEC
            AuthStep.EnterCode(
                phoneHint = phone,
                via = via,
                timeoutSec = timeout,
                canResend = codeInfo.nextType != null,
                nextVia = codeInfo.nextType?.toVia(),
            )
        }
        is AuthorizationStateWaitPassword -> AuthStep.EnterPassword(hint = passwordHint)
        is AuthorizationStateReady -> AuthStep.Ready
        is AuthorizationStateWaitRegistration -> AuthStep.Unsupported(
            tr("Этот номер ещё не зарегистрирован в Telegram. Создайте аккаунт в официальном приложении, затем войдите здесь."),
        )
        is AuthorizationStateWaitEmailAddress, is AuthorizationStateWaitEmailCode -> AuthStep.Unsupported(
            tr("Вход и подтверждение по e-mail в этом клиенте пока не поддерживаются."),
        )
        else -> {
            // WaitTdlibParameters, Closing и т.п. — переходные состояния;
            // регистрация нового аккаунта и e-mail вход пока не поддерживаются.
            val name = this::class.simpleName.orEmpty()
            if (name.contains("WaitTdlibParameters") || name.contains("LoggingOut") || name.contains("Closing") || name.contains("Closed")) {
                AuthStep.Loading
            } else {
                AuthStep.Unsupported(name)
            }
        }
    }

    private companion object {
        const val DEFAULT_RESEND_TIMEOUT_SEC = 60
    }
}
