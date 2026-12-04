package app.materialgram.feature.assistant.data

import app.materialgram.BuildConfig

/**
 * Четыре нейросети на выбор: три локальные (MediaPipe .task, litert-community) и одна облачная
 * через NVIDIA API. Ссылки и размеры локальных моделей берутся из local.properties
 * (AI_URL_* / AI_SIZE_*). Файл модели и [template] обязаны совпадать.
 */
enum class AiModel(
    val id: String,
    val title: String,
    val approxSizeMb: Int,
    val template: AiChatTemplate,
    /** Контекст модели в токенах: должен совпадать с ekv в имени файла (ekv1280 → 1280). */
    val maxTokens: Int,
    val minRamGb: Int,
    val note: String,
    val url: String,
    val expectedSize: Long,
    /** SHA-256 файла модели; пустая строка только у облачной модели. */
    val sha256: String,
    /** true — модель работает через интернет, файл скачивать не нужно. */
    val remote: Boolean = false,
) {
    QWEN(
        "qwen", "Qwen 2.5 0.5B", 547, AiChatTemplate.CHATML, 1280, 0,
        "Быстрая и лёгкая. Русский слабее, зато работает почти на любом телефоне.",
        BuildConfig.AI_URL_QWEN, BuildConfig.AI_SIZE_QWEN, BuildConfig.AI_SHA256_QWEN,
    ),
    GEMMA(
        "gemma", "Gemma 3 1B", 555, AiChatTemplate.GEMMA, 2048, 0,
        "Лучший русский и следование инструкциям среди лёгких моделей.",
        BuildConfig.AI_URL_GEMMA, BuildConfig.AI_SIZE_GEMMA, BuildConfig.AI_SHA256_GEMMA,
    ),
    DEEPSEEK(
        "deepseek", "DeepSeek R1 Distill 1.5B", 1834, AiChatTemplate.DEEPSEEK, 4096, 6,
        "Умеет рассуждать, но отвечает дольше и греет телефон. Нужно от 6 ГБ ОЗУ.",
        BuildConfig.AI_URL_DEEPSEEK, BuildConfig.AI_SIZE_DEEPSEEK, BuildConfig.AI_SHA256_DEEPSEEK,
    ),
    CLOUD(
        "cloud", "Nemotron 3 Ultra 550B", 0, AiChatTemplate.CHATML, 32768, 0,
        "Облачная модель NVIDIA: самый сильный ответ, но нужен интернет. Переписка уходит на сервер NVIDIA.",
        BuildConfig.AI_CLOUD_BASE_URL, 0L, "",
        remote = true,
    );

    /** У локальной модели должна быть ссылка, у облачной — адрес API, имя модели и ключ. */
    val configured: Boolean get() = if (remote) {
        url.startsWith("https://") &&
            BuildConfig.AI_CLOUD_MODEL.isNotBlank() &&
            BuildConfig.AI_CLOUD_API_KEY.isNotBlank()
    } else {
        url.startsWith("https://") && sha256.length == 64
    }

    companion object {
        /** По умолчанию Gemma 3 1B (лучший русский), иначе первая настроенная. */
        val DEFAULT: AiModel get() = GEMMA.takeIf { it.configured } ?: entries.firstOrNull { it.configured } ?: QWEN

        fun fromId(id: String?): AiModel = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
