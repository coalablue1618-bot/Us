package com.ourlittleworld.app.ui.atelier

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.ourlittleworld.app.domain.model.PixelFrame
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.ourlittleworld.app.domain.editor.PixelTool
import com.ourlittleworld.app.domain.model.compositeFrame
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@androidx.compose.runtime.Composable
fun PixelCanvas(
    state: AtelierUiState,
    onCellTap: (Int, Int) -> Unit,
    onStrokeStart: () -> Unit,
    onStrokeMove: (Int, Int) -> Unit,
    onStrokeEnd: () -> Unit,
    onViewportTransform: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestState by rememberUpdatedState(state)
    val gestureModifier = if (state.selectedTool == PixelTool.PAN) {
        // In navigation mode, one finger pans and a two-finger pinch zooms the canvas.
        Modifier.pointerInput(Unit) {
            detectTransformGestures { _, pan, zoomChange, _ ->
                onViewportTransform(zoomChange, pan.x, pan.y)
            }
        }
    } else {
        Modifier.pointerInput(state.selectedTool, state.document.width, state.document.height, state.frameIndex) {
            val draws = state.selectedTool == PixelTool.PENCIL || state.selectedTool == PixelTool.ERASER
            awaitEachGesture {
                val down = awaitFirstDown()
                val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
                // Fora da prancheta o toque continua rolando a tela
                var last = pointToCell(down.position, canvasSize, latestState) ?: return@awaitEachGesture
                down.consume()
                if (!draws) {
                    onCellTap(last.first, last.second)
                    return@awaitEachGesture
                }
                onStrokeStart()
                try {
                    onStrokeMove(last.first, last.second)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val cell = pointToCell(change.position, canvasSize, latestState) ?: continue
                        forEachCellOnLine(last, cell, onStrokeMove)
                        last = cell
                    }
                } finally {
                    onStrokeEnd()
                }
            }
        }
    }

    // A imagem só é recomposta quando o quadro muda, e é desenhada em uma única chamada
    val width = state.document.width
    val height = state.document.height
    val current = state.document.frames.getOrNull(state.frameIndex)
    val previous = if (state.onionSkin) state.document.frames.getOrNull(state.frameIndex - 1) else null
    val image = remember(current, width, height) { current?.let { frameImage(it, width, height) } }
    val onionImage = remember(previous, width, height) { previous?.let { frameImage(it, width, height) } }
    val checkerboard = remember(width, height) {
        val colors = IntArray(width * height) { if ((it % width + it / width) % 2 == 0) 0xFF30243F.toInt() else 0xFF261D33.toInt() }
        Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF17121F)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .then(gestureModifier),
        ) {
            val document = state.document
            val cellSize = min(size.width / document.width, size.height / document.height) * 0.82f * state.zoom
            val boardWidth = cellSize * document.width
            val boardHeight = cellSize * document.height
            val left = (size.width - boardWidth) / 2f + state.panX
            val top = (size.height - boardHeight) / 2f + state.panY
            val origin = IntOffset(left.roundToInt(), top.roundToInt())
            val target = IntSize(boardWidth.roundToInt(), boardHeight.roundToInt())
            fun drawPixels(bitmap: ImageBitmap, alpha: Float = 1f) = drawImage(
                image = bitmap,
                dstOffset = origin,
                dstSize = target,
                alpha = alpha,
                filterQuality = FilterQuality.None,
            )

            clipRect {
                drawPixels(checkerboard)
                onionImage?.let { drawPixels(it, 0.22f) }
                image?.let { drawPixels(it) }
            }

            if (state.showGrid && cellSize >= 4f) {
                val gridColor = Color(0x665F4C73)
                for (x in 0..document.width) {
                    val xPosition = left + x * cellSize
                    drawLine(gridColor, Offset(xPosition, top), Offset(xPosition, top + boardHeight), strokeWidth = 0.7f)
                }
                for (y in 0..document.height) {
                    val yPosition = top + y * cellSize
                    drawLine(gridColor, Offset(left, yPosition), Offset(left + boardWidth, yPosition), strokeWidth = 0.7f)
                }
            }
        }
    }
}

/** Todas as células entre dois pontos, para traços rápidos não deixarem buracos. */
private fun forEachCellOnLine(from: Pair<Int, Int>, to: Pair<Int, Int>, action: (Int, Int) -> Unit) {
    val steps = maxOf(abs(to.first - from.first), abs(to.second - from.second))
    for (i in 1..steps) {
        val t = i / steps.toFloat()
        action(
            (from.first + (to.first - from.first) * t).roundToInt(),
            (from.second + (to.second - from.second) * t).roundToInt(),
        )
    }
}

internal fun frameImage(frame: PixelFrame, width: Int, height: Int): ImageBitmap =
    Bitmap.createBitmap(compositeFrame(frame, width, height), width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

private fun pointToCell(point: Offset, canvasSize: Size, state: AtelierUiState): Pair<Int, Int>? {
    val document = state.document
    val cellSize = min(canvasSize.width / document.width, canvasSize.height / document.height) * 0.82f * state.zoom
    val boardWidth = cellSize * document.width
    val boardHeight = cellSize * document.height
    val left = (canvasSize.width - boardWidth) / 2f + state.panX
    val top = (canvasSize.height - boardHeight) / 2f + state.panY
    val localX = point.x - left
    val localY = point.y - top
    if (localX < 0f || localY < 0f || localX >= boardWidth || localY >= boardHeight) return null
    return (localX / cellSize).toInt() to (localY / cellSize).toInt()
}
