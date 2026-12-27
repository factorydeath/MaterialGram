package app.materialgram.feature.contacts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.toUserError
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.ContactItem
import app.materialgram.feature.chat.data.FileState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactsUiState(
    val contacts: List<ContactItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class ContactsViewModel(private val repository: ChatRepository) : ViewModel() {
    private val _state = MutableStateFlow(ContactsUiState())
    val state: StateFlow<ContactsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val list = repository.loadContacts().sortedBy { it.name.lowercase() }
                _state.update { it.copy(contacts = list, loading = false, error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserError(tr("Не удалось загрузить контакты")).message) }
            }
        }
    }

    /** Открывает личный чат с контактом и возвращает id чата в [onResult]. */
    fun openChat(userId: Long, onResult: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repository.openPrivateChat(userId))
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun addContact(phone: String, firstName: String, lastName: String, onOpened: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                val chatId = repository.addContactByPhone(phone, firstName, lastName)
                refresh()
                onOpened(chatId)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun removeContact(userId: Long) {
        viewModelScope.launch {
            try {
                repository.removeContact(userId)
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    companion object {
        fun factory(repository: ChatRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ContactsViewModel(repository) }
        }
    }
}
