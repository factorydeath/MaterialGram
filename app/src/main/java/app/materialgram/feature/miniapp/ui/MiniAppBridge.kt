package app.materialgram.feature.miniapp.ui

import androidx.core.net.toUri

import android.annotation.SuppressLint

import android.net.Uri
import android.os.Handler
import android.os.Looper
import app.materialgram.core.logging.AppLog
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/**
 * Мост Telegram Web Apps. В отличие от `addJavascriptInterface`, объект моста
 * доступен только главному фрейму и только на ожидаемом origin мини-приложения:
 * сторонний iframe внутри страницы не может вызвать методы клиента.
 */
internal class MiniAppBridge(private val onEvent: (String, JSONObject) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    /** true — мост установлен; false — WebView не поддерживает безопасный WebMessageListener. */
    @SuppressLint("RequiresFeature")
    fun attach(web: WebView, allowedOrigin: String): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            AppLog.w(TAG, "WEB_MESSAGE_LISTENER is not supported by this WebView")
            return false
        }
        WebViewCompat.addWebMessageListener(
            web,
            JS_OBJECT,
            setOf(allowedOrigin),
            object : WebViewCompat.WebMessageListener {
                override fun onPostMessage(
                    view: WebView,
                    message: androidx.webkit.WebMessageCompat,
                    sourceOrigin: Uri,
                    isMainFrame: Boolean,
                    replyProxy: androidx.webkit.JavaScriptReplyProxy,
                ) {
                    // События принимаем только из главного фрейма своего origin.
                    if (!isMainFrame) return
                    val raw = message.data ?: return
                    val envelope = runCatching { JSONObject(raw) }.getOrNull() ?: return
                    val type = envelope.optString("type")
                    if (type.isEmpty()) return
                    val data = when (val d = envelope.opt("data")) {
                        is JSONObject -> d
                        is String -> runCatching { JSONObject(if (d.isBlank()) "{}" else d) }
                            .getOrDefault(JSONObject())
                        else -> JSONObject()
                    }
                    main.post { onEvent(type, data) }
                }
            },
        )
        return true
    }

    companion object {
        private const val TAG = "MaterialGramMiniApp"

        /** Имя JS-объекта, который androidx.webkit создаёт в главном фрейме. */
        const val JS_OBJECT = "MaterialGramWebBridge"

        /**
         * Ставит в главный фрейм совместимый `TelegramWebviewProxy`, который библиотека
         * telegram-web-app.js ожидает увидеть. Сам Java-объект в страницу не внедряется.
         */
        fun injectShim(web: WebView) {
            web.evaluateJavascript(SHIM, null)
        }

        /** Origin в виде scheme://host[:port]; null — URL не http(s). */
        fun originOf(url: String): String? = runCatching {
            val uri = url.toUri()
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "https" && scheme != "http") return null
            val host = uri.host?.lowercase() ?: return null
            buildString {
                append(scheme).append("://").append(host)
                if (uri.port != -1) append(':').append(uri.port)
            }
        }.getOrNull()

        private val SHIM = """
            (function () {
              try {
                if (window.TelegramWebviewProxy && window.TelegramWebviewProxy.__materialgram) return;
                window.TelegramWebviewProxy = {
                  __materialgram: true,
                  postEvent: function (type, data) {
                    try {
                      window.$JS_OBJECT.postMessage(JSON.stringify({ type: type, data: data }));
                    } catch (e) {}
                  }
                };
              } catch (e) {}
            })();
        """.trimIndent()
    }
}

/** Отправляет событие в страницу мини-приложения. */
internal fun WebView.sendEvent(type: String, data: JSONObject = JSONObject()) {
    evaluateJavascript(
        "window.Telegram&&window.Telegram.WebView&&window.Telegram.WebView.receiveEvent(${JSONObject.quote(type)},$data)",
        null,
    )
}
