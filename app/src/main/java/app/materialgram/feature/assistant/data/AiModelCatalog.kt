package app.materialgram.feature.assistant.data

import app.materialgram.BuildConfig

/** Проверка конфигурации единственной модели ассистента — облачной NVIDIA Nemotron. */
internal object AiModelConfig {
    val configured: Boolean
        get() = BuildConfig.AI_CLOUD_BASE_URL.startsWith("https://") &&
            BuildConfig.AI_CLOUD_MODEL.isNotBlank() &&
            BuildConfig.AI_CLOUD_API_KEY.isNotBlank()
}
