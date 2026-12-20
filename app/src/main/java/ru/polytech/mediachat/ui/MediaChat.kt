package ru.polytech.mediachat.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.FilledIconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip

import kotlinx.coroutines.launch
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.polytech.mediachat.ChatUiState
import ru.polytech.mediachat.data.Chat
import ru.polytech.mediachat.data.ChatSummary
import ru.polytech.mediachat.data.Message
import ru.polytech.mediachat.data.MessageKind
import java.util.Date

private val chatColors = lightColorScheme(
    primary = Color(0xFF5333AD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DBFA),
    onPrimaryContainer = Color(0xFF29175D),
    background = Color(0xFFF7F2FC),
    surface = Color(0xFFFFF9FF),
    onSurface = Color(0xFF211631),
    onSurfaceVariant = Color(0xFF514567),
    surfaceVariant = Color(0xFFEDE5F6),
    outline = Color(0xFF827393),
    outlineVariant = Color(0xFFDED2F1)
)

@Composable
fun MediaChat(
    state: ChatUiState,
    openChat: (Chat) -> Unit,
    closeChat: () -> Unit,
    reloadChats: () -> Unit,
    sendText: (Long, String, () -> Unit) -> Unit
) {
    val selected = state.selectedChat
    BackHandler(enabled = selected != null, onBack = closeChat)

    MaterialTheme(colorScheme = chatColors) {
        Scaffold(
            containerColor = chatColors.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { insets ->
            Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) {
                if (selected == null) {
                    ChatList(state, reloadChats, openChat)
                } else {
                    key(selected.id) {
                        Conversation(state, selected, closeChat, { openChat(selected) }, sendText)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatList(
    state: ChatUiState,
    reload: () -> Unit,
    openChat: (Chat) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
            Box(Modifier.heightIn(min = 64.dp), contentAlignment = Alignment.CenterStart) {
                Text("MediaChat", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                "Чаты",
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
        }
        when {
            state.loading -> Loading(Modifier.weight(1f))
            state.error != null -> LoadError(state.error, reload, Modifier.weight(1f))
            else -> LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(state.chats, key = { _, summary -> summary.chat.id }) { index, summary ->
                    ChatRow(summary, emphasized = index == 0) { openChat(summary.chat) }
                }
            }
        }
    }
}

@Composable
private fun ChatRow(summary: ChatSummary, emphasized: Boolean, onClick: () -> Unit) {
    val latest = summary.latest
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (emphasized) chatColors.primaryContainer else chatColors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 80.dp).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Avatar(summary.chat.initials, emphasized)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    summary.chat.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val preview = latest?.let { if (it.isMine) "Вы: ${it.preview}" else it.preview }
                Text(
                    preview ?: "Пока нет сообщений",
                    color = chatColors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (latest != null) {
                Text(
                    messageTime(latest.timeMillis),
                    color = chatColors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.Top)
                )
            }
        }
    }
}

@Composable
private fun Avatar(initials: String, emphasized: Boolean) {
    Box(
        modifier = Modifier.size(48.dp).background(
            if (emphasized) chatColors.primary else chatColors.primaryContainer,
            RoundedCornerShape(20.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = if (emphasized) chatColors.onPrimary else chatColors.primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Conversation(
    state: ChatUiState,
    chat: Chat,
    close: () -> Unit,
    retry: () -> Unit,
    send: (Long, String, () -> Unit) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val newest = state.messages.firstOrNull()
    LaunchedEffect(newest?.id) {
        if (newest?.isMine == true) listState.scrollToItem(0)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Surface(color = chatColors.background) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = close,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = chatColors.surfaceVariant,
                        contentColor = chatColors.primary
                    ),
                    modifier = Modifier.semantics { contentDescription = "Назад" }
                ) {
                    BackArrow()
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    chat.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        when {
            state.loading -> Loading(Modifier.weight(1f))
            state.messages.isEmpty() && state.error != null ->
                LoadError(state.error, retry, Modifier.weight(1f))
            else -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (state.messages.isEmpty()) {
                        Text("Пока нет сообщений", color = chatColors.onSurfaceVariant)
                    } else {
                        LazyColumn(
                            state = listState,
                            reverseLayout = true,
                            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom)
                        ) {
                            items(state.messages, key = { it.id }, contentType = { it.kind }) {
                                MessageBubble(it)
                            }
                        }
                        if (listState.firstVisibleItemIndex > 0) {
                            FilledIconButton(
                                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                                    .semantics { contentDescription = "К последнему сообщению" }
                            ) { Text("↓") }
                        }
                    }
                }
            }
        }
        Surface(color = chatColors.background) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.error != null && state.messages.isNotEmpty()) {
                    Text(
                        state.error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Row(
                    Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 4000) draft = it },
                        label = { Text("Сообщение") },
                        enabled = !state.loading && !state.sending,
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = chatColors.surface,
                            unfocusedContainerColor = chatColors.surface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = { send(chat.id, draft) { draft = "" } },
                        enabled = draft.isNotBlank() && !state.loading && !state.sending,
                        modifier = Modifier.size(56.dp)
                            .semantics { contentDescription = "Отправить" }
                    ) {
                        SendArrow(MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 330.dp).fillMaxWidth(.83f),
            shape = RoundedCornerShape(20.dp),
            color = if (message.isMine) chatColors.primaryContainer else chatColors.surface
        ) {
            Column(
                Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (message.isMine) "Вы" else message.author,
                        color = chatColors.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(messageTime(message.timeMillis), color = chatColors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                if (message.kind == MessageKind.Text) {
                    Text(message.body, style = MaterialTheme.typography.bodyLarge)
                } else {
                    AttachmentCard(message)
                }

            }
        }
    }
}

@Composable
private fun AttachmentCard(message: Message) {
    var opened by remember { mutableStateOf(false) }
    if (opened) AttachmentPreview(message) { opened = false }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (pressed) chatColors.primaryContainer else chatColors.surfaceVariant)
            .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button, onClickLabel = "Открыть вложение") { opened = true }
            .padding(10.dp)
    ) {
        when (message.kind) {
            MessageKind.Photo -> InlinePicture(animated = false)
            MessageKind.Animation -> InlinePicture(animated = true)
            else -> Unit
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            AttachmentIcon(message.kind)
            Column(Modifier.weight(1f)) {
                Text(
                    message.kind.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = chatColors.primary
                )
                Text(message.body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AttachmentIcon(kind: MessageKind) {
    Canvas(Modifier.size(24.dp)) {
        val c = chatColors.primary
        val line = 1.8.dp.toPx()
        val w = size.width
        val h = size.height
        when (kind) {
            MessageKind.Photo, MessageKind.Animation -> {
                drawRect(c, Offset(w * .12f, h * .17f), Size(w * .76f, h * .66f), style = Stroke(line))
                drawCircle(c, w * .08f, Offset(w * .68f, h * .37f))
                drawPath(Path().apply {
                    moveTo(w * .17f, h * .74f)
                    lineTo(w * .43f, h * .46f)
                    lineTo(w * .75f, h * .75f)
                }, c, style = Stroke(line))
            }
            MessageKind.Video -> drawPath(Path().apply {
                moveTo(w * .28f, h * .16f)
                lineTo(w * .84f, h * .5f)
                lineTo(w * .28f, h * .84f)
                close()
            }, c, style = Stroke(line))
            MessageKind.Audio -> {
                listOf(.25f, .45f, .7f, .45f, .25f).forEachIndexed { index, length ->
                    val x = w * (.16f + index * .17f)
                    drawLine(
                        c, Offset(x, h * (.5f - length / 2)), Offset(x, h * (.5f + length / 2)),
                        line, StrokeCap.Round
                    )
                }
            }
            MessageKind.Text -> Unit
        }
    }
}

@Composable
private fun BackArrow() {
    Canvas(Modifier.size(24.dp)) {
        val color = chatColors.primary
        val width = size.width
        val mid = size.height / 2
        val tip = Offset(.22f * width, mid)
        val stroke = 2.dp.toPx()
        drawLine(color, tip, Offset(.82f * width, mid), stroke, StrokeCap.Round)
        drawLine(color, tip, Offset(.48f * width, mid - .26f * width), stroke, StrokeCap.Round)
        drawLine(color, tip, Offset(.48f * width, mid + .26f * width), stroke, StrokeCap.Round)
    }
}

@Composable
private fun SendArrow(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val width = size.width
        val mid = size.height / 2
        val tip = Offset(.79f * width, mid)
        val stroke = 2.dp.toPx()
        drawLine(color, Offset(.2f * width, mid), tip, stroke, StrokeCap.Round)
        drawLine(color, tip, Offset(.52f * width, mid - .27f * width), stroke, StrokeCap.Round)
        drawLine(color, tip, Offset(.52f * width, mid + .27f * width), stroke, StrokeCap.Round)
    }
}

@Composable
private fun Loading(modifier: Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun LoadError(message: String, retry: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message)
            Spacer(Modifier.height(8.dp))
            Button(onClick = retry) { Text("Повторить") }
        }
    }
}

@Composable
private fun messageTime(timeMillis: Long): String {
    val context = LocalContext.current
    return remember(context, timeMillis) { DateFormat.getTimeFormat(context).format(Date(timeMillis)) }
}

