package ru.polytech.mediachat.ui

import android.media.MediaPlayer
import android.net.Uri

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ru.polytech.mediachat.R
import ru.polytech.mediachat.data.Message
import ru.polytech.mediachat.data.MessageKind

@Composable
internal fun AttachmentPreview(message: Message, close: () -> Unit) {
    var failed by remember { mutableStateOf(false) }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(220)) }

    Dialog(onDismissRequest = close) {
        Surface(
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                alpha = reveal.value
                val scale = 0.96f + 0.04f * reveal.value
                scaleX = scale
                scaleY = scale
            },
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 4.dp
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        message.body,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = close,
                        modifier = Modifier.size(48.dp).semantics { contentDescription = "Закрыть" }
                    ) {
                        val ink = MaterialTheme.colorScheme.primary
                        Canvas(Modifier.size(20.dp)) {
                            val inset = 4.dp.toPx()
                            val near = Offset(inset, inset)
                            val far = Offset(size.width - inset, size.height - inset)
                            val stroke = 2.dp.toPx()
                            drawLine(ink, near, far, stroke, StrokeCap.Round)
                            drawLine(ink, Offset(far.x, near.y), Offset(near.x, far.y), stroke, StrokeCap.Round)
                        }
                    }
                }
                if (failed) {
                    Text("Не удалось воспроизвести вложение.")
                } else when (message.kind) {
                    MessageKind.Photo -> InlinePicture(animated = false)
                    MessageKind.Animation -> InlinePicture(animated = true)
                    MessageKind.Video -> AndroidView(
                        factory = { context ->
                            VideoView(context).apply {
                                val controller = MediaController(context)
                                setMediaController(controller)
                                setOnErrorListener { _, _, _ -> failed = true; true }
                                setVideoURI(Uri.parse("android.resource://${context.packageName}/${R.raw.primer_v_stolbik}"))
                                start()
                            }
                        },
                        onRelease = { video ->
                            video.setMediaController(null)
                            video.stopPlayback()
                        },
                        modifier = Modifier.fillMaxWidth().height(320.dp)
                    )
                    MessageKind.Audio -> AudioPlayback { failed = true }
                    MessageKind.Text -> Unit
                }
            }
        }
    }
}

@Composable
private fun AudioPlayback(onError: () -> Unit) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val media = MediaPlayer.create(context, R.raw.song)
        if (media == null) {
            onError()
        } else {
            media.setOnCompletionListener { playing = false }
            media.setOnErrorListener { _, _, _ -> onError(); true }
            player = media
        }
        onDispose { media?.release() }
    }
    TextButton(
        enabled = player != null,
        onClick = {
            player?.let { media ->
                if (media.isPlaying) media.pause() else media.start()
                playing = media.isPlaying
            }
        }
    ) { Text(if (playing) "Пауза" else "Воспроизвести") }
}


