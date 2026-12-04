package app.materialgram.feature.update

import app.materialgram.BuildConfig
import app.materialgram.core.i18n.tr
import app.materialgram.ota.OtaConfig

/** Настройки модуля :ota из BuildConfig приложения и системы переводов. */
fun materialgramOtaConfig(): OtaConfig = OtaConfig(
    githubRepo = "factorydeath/MaterialGram",
    versionCode = BuildConfig.VERSION_CODE,
    versionName = BuildConfig.VERSION_NAME,
    isReleaseBuild = BuildConfig.RELEASE_TYPE == "release",
    fileProviderAuthority = "${BuildConfig.APPLICATION_ID}.files",
    translate = { tr(it) },
)