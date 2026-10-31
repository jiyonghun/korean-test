package com.signkorean.app

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class Outline(val left: Float, val top: Float, val width: Float, val height: Float)

data class PhotoTransform(
    val scale: Float,
    val translateX: Float,
    val translateY: Float,
    val outline: Outline,
)

private const val SwipeCueStartRatio = .32f
private const val SwipeCommitRatio = .5f

fun swipeCueProgress(dx: Float, width: Float): Float {
    require(width > 0f)
    return ((abs(dx) / width - SwipeCueStartRatio) / (SwipeCommitRatio - SwipeCueStartRatio))
        .coerceIn(0f, 1f)
}

fun acceptSwipe(
    dx: Float,
    dy: Float,
    width: Float,
    cancelled: Boolean,
): Boolean =
    !cancelled &&
        abs(dx) > abs(dy) * 1.25f &&
        abs(dx) >= width * SwipeCommitRatio

fun photoTransform(
    width: Float,
    height: Float,
    sourceWidth: Float,
    sourceHeight: Float,
    box: List<Float>,
    wordLength: Int,
    whole: Boolean,
    zoom: Float = 1f,
    region: List<Float>? = null,
    minGlyph: Float = 24f,
    panX: Float = 0f,
    panY: Float = 0f,
): PhotoTransform {
    require(listOf(width, height, sourceWidth, sourceHeight, zoom).all { it.isFinite() && it > 0 })
    require(box.size == 4 && box.all { it.isFinite() })
    val fit = min(width / sourceWidth, height / sourceHeight)
    val iw = sourceWidth * fit
    val ih = sourceHeight * fit
    val ox = (width - iw) / 2
    val oy = (height - ih) / 2
    val px = max(box[2] * .1f, 6f / sourceWidth)
    val py = max(box[3] * .04f, 6f / sourceHeight)
    val x = (box[0] - px).coerceAtLeast(0f)
    val y = (box[1] - py).coerceAtLeast(0f)
    val right = (box[0] + box[2] + px).coerceAtMost(1f)
    val bottom = (box[1] + box[3] + py).coerceAtMost(1f)
    val padded = listOf(x, y, right - x, bottom - y)
    val bounds = region ?: padded
    val needsZoom = region != null || box[2] * iw / wordLength.coerceAtLeast(1) < minGlyph
    // QA-17: "Focus on word" always moves closer to the target, even when the word is already legible.
    val focus = !whole
    val factor =
        (if (!focus) 1f
        else if (needsZoom)
            min(width / (bounds[2] * iw * 1.15f), height / (bounds[3] * ih * 1.25f))
                .coerceIn(1f, 8f)
        else
            min(width * .6f / (bounds[2] * iw), height * .6f / (bounds[3] * ih))
                .coerceIn(1f, 2f)) * zoom
    val cx = if (focus) ox + (bounds[0] + bounds[2] / 2) * iw else width / 2
    val cy = if (focus) oy + (bounds[1] + bounds[3] / 2) * ih else height / 2
    val maxX = max((iw * factor - width) / 2, 0f)
    val maxY = max((ih * factor - height) / 2, 0f)
    val tx = ((width / 2 - cx) * factor + panX).coerceIn(-maxX, maxX)
    val ty = ((height / 2 - cy) * factor + panY).coerceIn(-maxY, maxY)
    return PhotoTransform(
        factor,
        tx,
        ty,
        Outline(
            width / 2 + (ox + x * iw - width / 2) * factor + tx,
            height / 2 + (oy + y * ih - height / 2) * factor + ty,
            (right - x) * iw * factor,
            (bottom - y) * ih * factor,
        ),
    )
}
