package app.materialgram.ota

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import java.io.File
import java.security.MessageDigest

/** Проверка скачанного APK перед установкой: размер, sha256, пакет, версия и подпись. */
internal class ApkVerifier(context: Context, private val config: OtaConfig) {
    private val appContext = context.applicationContext

    /** Бросает IllegalStateException с понятным текстом, если файл ставить нельзя. */
    fun verify(file: File, info: UpdateInfo) {
        if (info.sizeBytes > 0) {
            check(file.length() == info.sizeBytes) {
                config.tr("файл скачался не полностью ({0} из {1} байт)", file.length(), info.sizeBytes)
            }
        }
        // Fail-closed: без контрольной суммы целостность доказать нечем, установку не начинаем.
        val expected = info.sha256?.takeIf { it.length == 64 }
            ?: error(config.tr("в релизе нет SHA-256 для APK — обновление отклонено"))
        check(sha256(file).equals(expected, ignoreCase = true)) { config.tr("контрольная сумма не совпала, файл повреждён") }

        val pm = appContext.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val apk = pm.getPackageArchiveInfo(file.path, flags) ?: error(config.tr("файл не похож на APK"))
        check(apk.packageName == appContext.packageName) { config.tr("чужой пакет {0}", apk.packageName) }

        // Источник истины — реально установленный пакет, а не данные конфига, которые могли устареть.
        val installed = pm.getPackageInfo(appContext.packageName, flags)
        val installedCode = installed.longVersionCode
        check(apk.longVersionCode > installedCode) {
            config.tr("в релизе {0} лежит APK {1} (код {2}), ", info.versionName, apk.versionName, apk.longVersionCode) +
                config.tr("а установлена {0} (код {1}). Загрузите в релиз свежую сборку", installed.versionName, installedCode)
        }

        check(signers(apk).intersect(signers(installed)).isNotEmpty()) {
            config.tr("APK подписан другим ключом, Android не установит его поверх. Соберите release тем же ключом materialgram.jks")
        }
    }

    /** Проверка скачанного ZIP-архива (до распаковки): размер и sha256 самого архива. */
    fun verifyArchive(file: File, info: UpdateInfo) {
        if (info.packedSizeBytes > 0) {
            check(file.length() == info.packedSizeBytes) {
                config.tr("архив скачался не полностью ({0} из {1} байт)", file.length(), info.packedSizeBytes)
            }
        }
        val expected = info.packedSha256?.takeIf { it.length == 64 }
            ?: error(config.tr("в релизе нет SHA-256 для архива — обновление отклонено"))
        check(sha256(file).equals(expected, ignoreCase = true)) { config.tr("контрольная сумма не совпала, файл повреждён") }
    }

    private fun signers(info: PackageInfo): Set<String> {
        val si = info.signingInfo ?: return emptySet()
        val certs = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
        return certs.orEmpty().map { sha256(it.toByteArray()) }.toSet()
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
