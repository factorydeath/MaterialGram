package app.materialgram.feature.assistant.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AiModelState {
    data object CloudReady : AiModelState
    data class Error(val message: String) : AiModelState
}

/** Управляет единственной облачной моделью; локальные модели и загрузка файлов отсутствуют. */
class AiModelManager(context: Context) {
    private val model = AiModel.CLOUD
    private val _selected = MutableStateFlow(model)
    val selected: StateFlow<AiModel> = _selected.asStateFlow()

    private val _state = MutableStateFlow<AiModelState>(initialState())
    val state: StateFlow<AiModelState> = _state.asStateFlow()

    val isConfigured: Boolean get() = model.configured
    val isDownloaded: Boolean get() = false

    private fun initialState(): AiModelState = if (model.configured) {
        AiModelState.CloudReady
    } else {
        AiModelState.Error("Ключ NVIDIA API не задан. Укажите NVIDIA_API_KEY при сборке.")
    }

    fun isDownloaded(@Suppress("UNUSED_PARAMETER") model: AiModel): Boolean = false
    fun select(@Suppress("UNUSED_PARAMETER") model: AiModel) { _state.value = initialState() }
    fun download() { _state.value = initialState() }
    fun cancelDownload() = Unit
    fun delete() = Unit
}
