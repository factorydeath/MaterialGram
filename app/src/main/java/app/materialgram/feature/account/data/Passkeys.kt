package app.materialgram.feature.account.data

import android.app.Activity
import android.util.Base64
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import app.materialgram.core.i18n.tr
import org.json.JSONObject

/** Результат создания ключа доступа в системном менеджере учётных данных. */
class PasskeyAttestation(val clientDataJson: String, val attestationObject: ByteArray)

/** Пользователь закрыл системный диалог создания ключа. */
class PasskeyCancelled : Exception()

/** Создание ключа не удалось; [message] уже переведён и показывается пользователю. */
class PasskeyFailure(message: String, cause: Throwable? = null) : Exception(message, cause)

private fun b64urlDecode(value: String): ByteArray =
    Base64.decode(value, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

/**
 * Создаёт ключ доступа через Credential Manager по параметрам Telegram.
 * [optionsJson] — ответ `getPasskeyParameters`: либо сам `PublicKeyCredentialCreationOptions`, либо объект с полем `publicKey`.
 */
suspend fun createTelegramPasskey(activity: Activity, optionsJson: String): PasskeyAttestation {
    val root = try {
        JSONObject(optionsJson)
    } catch (e: org.json.JSONException) {
        throw PasskeyFailure(tr("Telegram вернул некорректные параметры ключа доступа"), e)
    }
    val publicKey = root.optJSONObject("publicKey") ?: root
    val response = try {
        CredentialManager.create(activity).createCredential(
            activity,
            CreatePublicKeyCredentialRequest(publicKey.toString()),
        )
    } catch (e: CreateCredentialCancellationException) {
        throw PasskeyCancelled()
    } catch (e: CreateCredentialNoCreateOptionException) {
        throw PasskeyFailure(tr("На устройстве нет менеджера паролей, который умеет создавать ключи доступа"), e)
    } catch (e: CreateCredentialProviderConfigurationException) {
        throw PasskeyFailure(tr("Менеджер паролей не настроен: включите его в настройках Android"), e)
    } catch (e: CreateCredentialException) {
        val detail = e.errorMessage?.toString().orEmpty()
        if (detail.contains("RP ID", ignoreCase = true) || detail.contains("assetlinks", ignoreCase = true)) {
            // Telegram выдаёт ключи только для домена telegram.org, а Android разрешает это лишь приложениям из его assetlinks.json.
            throw PasskeyFailure(tr("Android не разрешил этому приложению создать ключ для telegram.org: Telegram принимает ключи доступа только от своих официальных приложений"), e)
        }
        throw PasskeyFailure(tr("Не удалось создать ключ доступа: {0}", detail.ifEmpty { e.type }), e)
    }
    val json = (response as? CreatePublicKeyCredentialResponse)?.registrationResponseJson
        ?: throw PasskeyFailure(tr("Система вернула неожиданный ответ при создании ключа"))
    try {
        val inner = JSONObject(json).getJSONObject("response")
        return PasskeyAttestation(
            clientDataJson = String(b64urlDecode(inner.getString("clientDataJSON")), Charsets.UTF_8),
            attestationObject = b64urlDecode(inner.getString("attestationObject")),
        )
    } catch (e: org.json.JSONException) {
        throw PasskeyFailure(tr("Система вернула неполные данные ключа"), e)
    }
}
