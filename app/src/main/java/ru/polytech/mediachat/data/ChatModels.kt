package ru.polytech.mediachat.data

enum class MessageKind(val label: String) {
    Text(""),
    Photo("Фото"),
    Animation("Анимация"),
    Video("Видео"),
    Audio("Аудио")
}

data class Chat(
    val id: Long,
    val title: String,
    val initials: String
)

data class ChatSummary(
    val chat: Chat,
    val latest: Message?
)

data class Message(
    val id: Long,
    val chatId: Long,
    val author: String,
    val body: String,
    val kind: MessageKind,
    val timeMillis: Long,
    val isMine: Boolean
) {
    val preview: String
        get() = if (kind == MessageKind.Text) body else "${kind.label} · $body"
}
