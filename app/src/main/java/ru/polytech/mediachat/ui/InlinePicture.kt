package ru.polytech.mediachat.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Movie
import android.os.SystemClock
import android.view.View
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import ru.polytech.mediachat.R

@Composable
internal fun InlinePicture(animated: Boolean) {
    AndroidView(
        factory = { context ->
            if (animated) GifPreview(context) else ImageView(context).apply {
                setImageResource(R.raw.task)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
        },
        modifier = Modifier.fillMaxWidth().aspectRatio(if (animated) 376f / 254 else 615f / 157)
    )
}

@Suppress("DEPRECATION")
private class GifPreview(context: Context) : View(context) {
    private val movie = resources.openRawResource(R.raw.back_to_school).use { Movie.decodeStream(it) }
    private val startedAt = SystemClock.uptimeMillis()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frame = movie ?: return
        val scale = minOf(width.toFloat() / frame.width(), height.toFloat() / frame.height())
        frame.setTime(((SystemClock.uptimeMillis() - startedAt) % frame.duration().coerceAtLeast(1)).toInt())
        canvas.save()
        canvas.translate((width - frame.width() * scale) / 2, (height - frame.height() * scale) / 2)
        canvas.scale(scale, scale)
        frame.draw(canvas, 0f, 0f)
        canvas.restore()
        postInvalidateDelayed(50)
    }
}
