package com.signkorean.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.signkorean.core.Card

@Composable
fun SignPhoto(
    card: Card,
    whole: Boolean,
    zoom: Float = 1f,
    region: List<Float>? = null,
    modifier: Modifier = Modifier,
    onDoubleTap: () -> Unit = {},
    onErrorText: String = "Photo unavailable",
    onRetryText: String = "Try again",
    panX: Float = 0f,
    panY: Float = 0f,
    onTransform: ((Float, Float, Float) -> Unit)? = null,
    onLoaded: () -> Unit = {},
    showOutline: Boolean = true,
) {
    var failed by remember(card.id) { mutableStateOf(false) }
    var attempt by remember(card.id) { mutableIntStateOf(0) }
    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clipToBounds()
            .pointerInput(card.id) { detectTapGestures(onDoubleTap = { onDoubleTap() }) }
            .pointerInput(card.id, onTransform != null) {
                if (onTransform != null)
                    detectTransformGestures { _, pan, scale, _ -> onTransform(scale, pan.x, pan.y) }
            }
    ) {
        val density = LocalDensity.current
        val cw = with(density) { maxWidth.toPx() }
        val ch = with(density) { maxHeight.toPx() }
        if (cw <= 0 || ch <= 0) return@BoxWithConstraints
        val transform =
            photoTransform(
                cw,
                ch,
                card.width.toFloat(),
                card.height.toFloat(),
                card.box,
                card.korean.length,
                whole,
                zoom,
                region,
                24 * density.density,
                panX,
                panY,
            )
        val factor = transform.scale
        val tx = transform.translateX
        val ty = transform.translateY
        key(attempt) {
            AsyncImage(
                model = "file:///android_asset/${card.photo}",
                contentDescription = card.korean,
                contentScale = ContentScale.Fit,
                onError = { failed = true },
                onSuccess = {
                    failed = false
                    onLoaded()
                },
                modifier =
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = factor
                        scaleY = factor
                        translationX = tx
                        translationY = ty
                        transformOrigin = TransformOrigin.Center
                    },
            )
        }
        if (region == null && showOutline)
            Canvas(Modifier.fillMaxSize()) {
                val r = transform.outline
                // QA-17: dim the area around the target and draw a thick white + black double line.
                val dim = Color.Black.copy(alpha = .22f)
                val top = r.top.coerceIn(0f, size.height)
                val bottom = (r.top + r.height).coerceIn(0f, size.height)
                val left = r.left.coerceIn(0f, size.width)
                val right = (r.left + r.width).coerceIn(0f, size.width)
                drawRect(dim, Offset.Zero, Size(size.width, top))
                drawRect(dim, Offset(0f, bottom), Size(size.width, size.height - bottom))
                drawRect(dim, Offset(0f, top), Size(left, bottom - top))
                drawRect(dim, Offset(right, top), Size(size.width - right, bottom - top))
                val w = 3.dp.toPx()
                drawRect(
                    Color.Black,
                    Offset(r.left - w, r.top - w),
                    Size(r.width + 2 * w, r.height + 2 * w),
                    style = Stroke(w * .7f),
                )
                drawRect(
                    Color.White,
                    Offset(r.left - w / 2, r.top - w / 2),
                    Size(r.width + w, r.height + w),
                    style = Stroke(w),
                )
            }
        if (failed)
            Column(
                Modifier.align(Alignment.Center)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                Text(onErrorText)
                TextButton(
                    onClick = {
                        failed = false
                        attempt++
                    }
                ) {
                    Text(onRetryText)
                }
            }
    }
}
