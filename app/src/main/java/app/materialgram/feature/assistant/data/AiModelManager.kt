package app.materialgram.feature.assistant.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AiModelState {
    data object CloudReady : AiModelState
    data class Error(val message: String) : AiModelState
}

/** Состояние единственной модели ассистента — облачной NVIDIA Nemotron. */
class AiModelManager {
    private val _state = MutableStateFlow<AiModelState>(initialState())
    val state: StateFlow<AiModelState> = _state.asStateFlow()

    private fun initialState(): AiModelState = if (AiModelConfig.configured) {
        AiModelState.CloudReady
    } else {
        AiModelState.Error("Ключ NVIDIA API не задан. Укажите NVIDIA_API_KEY при сборке.")
    }
}
