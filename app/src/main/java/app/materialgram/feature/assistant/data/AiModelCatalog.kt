package app.materialgram.feature.assistant.data

import app.materialgram.BuildConfig

/** Единственная модель ассистента: облачный NVIDIA Nemotron без локальных файлов и загрузок. */
enum class AiModel(
    val id: String,
    val title: String,
    val note: String,
    val remote: Boolean = true,
) {
    CLOUD(
        id = "cloud",
        title = "Nemotron 3 Ultra 550B",
        note = "Облачная модель NVIDIA: нужен интернет, локальные файлы не используются.",
    );

    val configured: Boolean
        get() = BuildConfig.AI_CLOUD_BASE_URL.startsWith("https://") &&
            BuildConfig.AI_CLOUD_MODEL.isNotBlank() &&
            BuildConfig.AI_CLOUD_API_KEY.isNotBlank()

    companion object {
        val DEFAULT: AiModel get() = CLOUD
        fun fromId(@Suppress("UNUSED_PARAMETER") id: String?): AiModel = CLOUD
    }
}
