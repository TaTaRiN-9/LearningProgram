package ru.polytech.mediachat

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.polytech.mediachat.data.Chat
import ru.polytech.mediachat.data.ChatRepository
import ru.polytech.mediachat.data.ChatSummary
import ru.polytech.mediachat.data.Message

data class ChatUiState(
    val chats: List<ChatSummary> = emptyList(),
    val selectedChat: Chat? = null,
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val sending: Boolean = false,
    val error: String? = null
)

class ChatViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = ChatRepository(application)
    private val databaseAccess = Mutex()
    private val mutableState = MutableStateFlow(ChatUiState())
    val state = mutableState.asStateFlow()

    init {
        loadChats()
    }

    fun loadChats() {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            databaseAccess.withLock {
                try {
                    val chats = repository.chats()
                    val restoredId = savedState.get<Long>(SELECTED_CHAT)
                    val selected = chats.firstOrNull { it.chat.id == restoredId }?.chat
                    val messages = selected?.let { repository.messages(it.id) }.orEmpty()
                    mutableState.value = ChatUiState(chats, selected, messages, loading = false)
                } catch (_: SQLiteException) {
                    mutableState.update { it.copy(loading = false, error = "Не удалось загрузить чаты.") }
                }
            }
        }
    }

    fun openChat(chat: Chat) {
        savedState[SELECTED_CHAT] = chat.id
        mutableState.update {
            it.copy(selectedChat = chat, messages = emptyList(), loading = true, error = null)
        }
        viewModelScope.launch {
            databaseAccess.withLock {
                if (mutableState.value.selectedChat?.id != chat.id) return@withLock
                try {
                    val messages = repository.messages(chat.id)
                    updateSelected(chat.id) { it.copy(messages = messages, loading = false) }
                } catch (_: SQLiteException) {
                    updateSelected(chat.id) { it.copy(loading = false, error = "Не удалось загрузить сообщения.") }
                }
            }
        }
    }

    fun closeChat() {
        savedState.remove<Long>(SELECTED_CHAT)
        mutableState.update {
            it.copy(selectedChat = null, messages = emptyList(), loading = false, error = null)
        }
    }

    fun sendText(chatId: Long, draft: String, onSaved: () -> Unit) {
        val current = mutableState.value
        if (current.selectedChat?.id != chatId || current.sending || current.loading || draft.isBlank()) return

        mutableState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            databaseAccess.withLock {
                try {
                    val message = repository.addText(chatId, draft)
                    mutableState.update { state ->
                        state.copy(
                            chats = state.chats.map { summary ->
                                if (summary.chat.id == chatId) summary.copy(latest = message) else summary
                            },
                            messages = if (state.selectedChat?.id == chatId && !state.loading) {
                                listOf(message) + state.messages
                            } else {
                                state.messages
                            },
                            sending = false
                        )
                    }
                    onSaved()
                } catch (_: SQLiteException) {
                    mutableState.update { it.copy(sending = false) }
                    updateSelected(chatId) { it.copy(error = "Не удалось сохранить сообщение. Повторите попытку.") }
                }
            }
        }
    }

    private fun updateSelected(chatId: Long, transform: (ChatUiState) -> ChatUiState) {
        mutableState.update { if (it.selectedChat?.id == chatId) transform(it) else it }
    }

    override fun onCleared() {
        repository.close()
    }

    private companion object {
        const val SELECTED_CHAT = "selectedChat"
    }
}
