package app.materialgram.ota

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Обновление изнутри клиента (OTA). Источник — GitHub Releases репозитория [OtaConfig.githubRepo]:
 *  - релиз `v1.4.4-r` или бета `v1.4.4-b2`, в нём `MaterialGram-<тег>.apk` и `Update-<тег>.json`;
 *  - канал Release видит только релизы, Beta — самую свежую сборку из обоих;
 *  - APK скачивается с докачкой (Range), проверяется размер, sha256, пакет и подпись.
 *
 * Внутри: [OtaClient] — сеть, [ApkVerifier] — проверка файла, [ApkInstaller] — установка; здесь только состояние.
 */
class AppUpdater(
    context: Context,
    private val scope: CoroutineScope,
    private val config: OtaConfig,
) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.cacheDir, "updates")

    private val client = OtaClient(config)
    private val verifier = ApkVerifier(appContext, config)
    private val installer = ApkInstaller(appContext, config)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val prefs = appContext.getSharedPreferences("materialgram_update", Context.MODE_PRIVATE)

    private val _channel = MutableStateFlow(
        UpdateChannel.entries.firstOrNull { it.key == prefs.getString("channel", null) }
            ?: if (config.isReleaseBuild) UpdateChannel.Release else UpdateChannel.Beta,
    )
    val channel: StateFlow<UpdateChannel> = _channel.asStateFlow()

    fun setChannel(c: UpdateChannel) {
        synchronized(jobLock) {
            if (c == _channel.value || _state.value is UpdateState.Downloading) return
            job?.cancel()
            job = null
            prefs.edit().putString("channel", c.key).apply()
            _channel.value = c
            _postponed.value = null
            _state.value = UpdateState.Idle
        }
        check()
    }

    private val _postponed = MutableStateFlow<String?>(null)

    /** Версия, для которой пользователь нажал «Позже» (до перезапуска приложения). */
    val postponedVersion: StateFlow<String?> = _postponed.asStateFlow()

    fun postpone() {
        val info = when (val s = _state.value) {
            is UpdateState.Available -> s.info
            is UpdateState.Ready -> s.info
            else -> return
        }
        _postponed.value = info.versionName
    }

    private val jobLock = Any()
    private var job: Job? = null

    fun check() {
        synchronized(jobLock) {
            if (job?.isActive == true) return
            // Уже скачанное или качающееся обновление не сбрасываем повторной проверкой.
            if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Ready) return
            _state.value = UpdateState.Checking
            val expectedChannel = _channel.value
            job = scope.launch {
                try {
                    val info = withContext(Dispatchers.IO) { client.fetchLatest(expectedChannel, installId()) }
                    _state.value = if (info != null && info.isNewerThan(config)) {
                        UpdateState.Available(info)
                    } else {
                        UpdateState.UpToDate
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    _state.value = UpdateState.Error(
                        config.tr("Не удалось проверить обновления: {0}", e.message ?: e.javaClass.simpleName),
                    )
                }
            }
        }
    }

    /** Для фонового воркера: не трогает [state]. null — обновления нет или не удалось проверить. */
    suspend fun peek(): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            client.fetchLatest(_channel.value, installId())?.takeIf { it.isNewerThan(config) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
    }

    fun download() {
        synchronized(jobLock) {
            val info = (_state.value as? UpdateState.Available)?.info ?: return
            _state.value = UpdateState.Downloading(info, 0f)
            job = scope.launch {
                try {
                    val file = withContext(Dispatchers.IO) { downloadApk(info) }
                    _state.value = UpdateState.Ready(info, file)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    _state.value = UpdateState.Error(
                        config.tr("Не удалось скачать: {0}", e.message ?: e.javaClass.simpleName),
                    )
                }
            }
        }
    }

    /** Запускает установку. Если нет разрешения «Установка неизвестных приложений» — открывает его настройку. */
    fun install(): Boolean {
        val ready = _state.value as? UpdateState.Ready ?: return false
        return installer.install(ready.file)
    }

    // ---------- баннер ----------

    private var bannerCache: Pair<String, Bitmap>? = null

    /** Скачивает баннер релиза (кэшируется до перезапуска). null — если не удалось загрузить. */
    suspend fun loadBanner(url: String): Bitmap? = withContext(Dispatchers.IO) {
        bannerCache?.takeIf { it.first == url }?.second
            ?: runCatching { client.read(url) { BitmapFactory.decodeStream(it) } }
                .getOrNull()
                ?.also { bannerCache = url to it }
    }

    // ---------- скачивание ----------

    /** Случайный идентификатор установки: нужен серверу только для поэтапной раздачи (rollout), личных данных нет. */
    private fun installId(): String =
        prefs.getString("install_id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("install_id", it).apply()
        }

    private suspend fun downloadApk(info: UpdateInfo): File {
        // Не тратим трафик и не запускаем установку, если проверить файл нечем (fail-closed).
        check(!info.sha256.isNullOrBlank()) { config.tr("в релизе нет SHA-256 для APK — обновление отклонено") }
        if (info.packed) {
            check(!info.packedSha256.isNullOrBlank()) { config.tr("в релизе нет SHA-256 для архива — обновление отклонено") }
        }
        dir.mkdirs()
        val id = info.versionName.replace(Regex("[^A-Za-z0-9.-]"), "_")
        val target = File(dir, "materialgram-$id.apk")
        val tmp = File(dir, "materialgram-$id.part") // APK или ZIP — как лежит на сервере
        val unpacked = File(dir, "materialgram-$id.apk.tmp")
        // Чужие версии убираем, а свою недокачанную часть оставляем — докачаем с места обрыва.
        dir.listFiles()?.forEach { if (it != target && it != tmp) it.delete() }

        if (target.exists()) {
            if (runCatching { verifier.verify(target, info) }.isSuccess) return target
            target.delete()
        }

        client.download(info, tmp) { _state.value = UpdateState.Downloading(info, it) }

        if (info.packed) {
            try {
                verifier.verifyArchive(tmp, info)
                ApkArchive.extractApk(tmp, unpacked, if (info.sizeBytes > 0) info.sizeBytes else MAX_APK_BYTES, config)
            } catch (e: Throwable) {
                tmp.delete() // повреждённый архив докачивать бессмысленно
                unpacked.delete()
                throw e
            }
            tmp.delete()
            try {
                verifier.verify(unpacked, info)
            } catch (e: Throwable) {
                unpacked.delete()
                throw e
            }
            check(unpacked.renameTo(target)) { config.tr("не удалось сохранить файл") }
            return target
        }

        try {
            verifier.verify(tmp, info)
        } catch (e: Throwable) {
            tmp.delete() // повреждённый файл докачивать бессмысленно
            throw e
        }
        check(tmp.renameTo(target)) { config.tr("не удалось сохранить файл") }
        return target
    }

    private companion object {
        const val MAX_APK_BYTES = 2L * 1024 * 1024 * 1024
    }
}
