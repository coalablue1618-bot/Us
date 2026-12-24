package com.ourlittleworld.app.ui.atelier

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ourlittleworld.app.data.local.PixelProjectStore
import com.ourlittleworld.app.domain.editor.PixelTool
import com.ourlittleworld.app.domain.model.PixelDocument
import com.ourlittleworld.app.domain.model.PixelFrame
import com.ourlittleworld.app.domain.model.PixelLayer
import com.ourlittleworld.app.domain.model.compositeFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.util.ArrayDeque

private const val MAX_HISTORY = 60

data class AtelierUiState(
    val document: PixelDocument = PixelDocument.newDocument(),
    val frameIndex: Int = 0,
    val selectedLayerId: String = "",
    val selectedTool: PixelTool = PixelTool.PENCIL,
    val selectedColor: Int = 0xFFD8C5FF.toInt(),
    val showGrid: Boolean = true,
    val onionSkin: Boolean = false,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val isPlaying: Boolean = false,
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PixelProjectStore(application)
    private val undoStack = ArrayDeque<PixelDocument>()
    private val redoStack = ArrayDeque<PixelDocument>()
    private var strokeOpen = false

    // Um único gravador: pedidos acumulados viram só a gravação mais recente
    private val saveRequests = Channel<PixelDocument>(Channel.CONFLATED)

    var state by mutableStateOf(
        AtelierUiState(
            document = store.load() ?: PixelDocument.newDocument(),
        ),
    )
        private set

    init {
        val firstLayer = state.document.frames.first().layers.first()
        state = state.copy(selectedLayerId = firstLayer.id)
        viewModelScope.launch(Dispatchers.IO) {
            for (document in saveRequests) runCatching { store.save(document) }
        }
    }

    fun setCanvasSize(size: Int) {
        if (size !in setOf(16, 32, 64)) return
        if (state.document.width == size && state.document.height == size) return
        pushUndoSnapshot()
        val document = PixelDocument.newDocument(size, size)
        state = state.copy(
            document = document,
            frameIndex = 0,
            selectedLayerId = document.frames.first().layers.first().id,
            isPlaying = false,
        )
        persist()
    }

    fun setLayerOpacity(layerId: String, opacity: Float) {
        val frame = currentFrame() ?: return
        val layer = frame.layers.firstOrNull { it.id == layerId } ?: return
        updateCurrentFrame(frame.copy(layers = frame.layers.map {
            if (it.id == layerId) it.copy(opacity = opacity.coerceIn(0f, 1f)) else it
        }))
        persist()
    }

    fun selectTool(tool: PixelTool) {
        state = state.copy(selectedTool = tool)
    }

    fun selectColor(color: Int) {
        state = state.copy(selectedColor = color)
    }

    fun setGridVisible(visible: Boolean) {
        state = state.copy(showGrid = visible)
    }

    fun setOnionSkin(enabled: Boolean) {
        state = state.copy(onionSkin = enabled)
    }

    fun zoomIn() {
        state = state.copy(zoom = (state.zoom * 1.25f).coerceAtMost(5f))
    }

    fun zoomOut() {
        state = state.copy(zoom = (state.zoom / 1.25f).coerceAtLeast(1f))
        if (state.zoom <= 1f) state = state.copy(panX = 0f, panY = 0f)
    }

    fun resetView() {
        state = state.copy(zoom = 1f, panX = 0f, panY = 0f)
    }

    fun panBy(dx: Float, dy: Float) {
        state = state.copy(panX = state.panX + dx, panY = state.panY + dy)
    }

    fun transformViewport(zoomChange: Float, dx: Float, dy: Float) {
        state = state.copy(
            zoom = (state.zoom * zoomChange).coerceIn(1f, 5f),
            panX = state.panX + dx,
            panY = state.panY + dy,
        )
    }

    fun beginStroke() {
        if (!strokeOpen) {
            pushUndoSnapshot()
            strokeOpen = true
        }
    }

    fun endStroke() {
        if (strokeOpen) {
            strokeOpen = false
            persist()
        }
    }

    fun applyTap(x: Int, y: Int) {
        when (state.selectedTool) {
            PixelTool.PENCIL, PixelTool.ERASER -> {
                beginStroke()
                drawCell(x, y)
                endStroke()
            }
            PixelTool.FILL -> fillAt(x, y)
            PixelTool.PICKER -> pickColor(x, y)
            PixelTool.PAN -> Unit
        }
    }

    fun drawCell(x: Int, y: Int) {
        val document = state.document
        if (x !in 0 until document.width || y !in 0 until document.height) return
        if (state.selectedTool != PixelTool.PENCIL && state.selectedTool != PixelTool.ERASER) return
        val frame = currentFrame() ?: return
        val layerIndex = frame.layers.indexOfFirst { it.id == state.selectedLayerId }
            .takeIf { it >= 0 } ?: 0
        val layer = frame.layers.getOrNull(layerIndex) ?: return
        val index = y * document.width + x
        val newColor = if (state.selectedTool == PixelTool.ERASER) 0 else state.selectedColor
        if (layer.pixels.getOrElse(index) { 0 } == newColor) return

        val pixels = layer.pixels.copyOf()
        pixels[index] = newColor
        replaceActiveLayer(layer.copy(pixels = pixels), persistAfter = false)
    }

    private fun fillAt(x: Int, y: Int) {
        val document = state.document
        if (x !in 0 until document.width || y !in 0 until document.height) return
        val frame = currentFrame() ?: return
        val layerIndex = frame.layers.indexOfFirst { it.id == state.selectedLayerId }
            .takeIf { it >= 0 } ?: 0
        val layer = frame.layers.getOrNull(layerIndex) ?: return
        val startIndex = y * document.width + x
        val target = layer.pixels[startIndex]
        val replacement = state.selectedColor
        if (target == replacement) return

        pushUndoSnapshot()
        val pixels = layer.pixels.copyOf()
        val queue = ArrayDeque<Int>()
        val visited = BooleanArray(pixels.size)
        queue.add(startIndex)
        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            if (index !in pixels.indices || visited[index] || pixels[index] != target) continue
            visited[index] = true
            pixels[index] = replacement
            val cellX = index % document.width
            val cellY = index / document.width
            if (cellX > 0) queue.add(index - 1)
            if (cellX < document.width - 1) queue.add(index + 1)
            if (cellY > 0) queue.add(index - document.width)
            if (cellY < document.height - 1) queue.add(index + document.width)
        }
        replaceActiveLayer(layer.copy(pixels = pixels), persistAfter = true)
    }

    private fun pickColor(x: Int, y: Int) {
        val document = state.document
        if (x !in 0 until document.width || y !in 0 until document.height) return
        val frame = currentFrame() ?: return
        val composite = compositeFrame(frame, document.width, document.height)
        val color = composite[y * document.width + x]
        if (color != 0) state = state.copy(selectedColor = color)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(state.document)
        val previous = undoStack.removeLast()
        val restoredFrameIndex = state.frameIndex.coerceIn(0, previous.frames.lastIndex)
        state = state.copy(
            document = previous,
            frameIndex = restoredFrameIndex,
            selectedLayerId = validLayerId(previous, restoredFrameIndex, state.selectedLayerId),
            isPlaying = false,
        )
        persist()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(state.document)
        val next = redoStack.removeLast()
        val restoredFrameIndex = state.frameIndex.coerceIn(0, next.frames.lastIndex)
        state = state.copy(
            document = next,
            frameIndex = restoredFrameIndex,
            selectedLayerId = validLayerId(next, restoredFrameIndex, state.selectedLayerId),
            isPlaying = false,
        )
        persist()
    }

    fun addLayer() {
        val frame = currentFrame() ?: return
        pushUndoSnapshot()
        val layer = PixelLayer(
            name = "Camada ${frame.layers.size + 1}",
            pixels = IntArray(state.document.width * state.document.height),
        )
        updateCurrentFrame(frame.copy(layers = frame.layers + layer))
        state = state.copy(selectedLayerId = layer.id)
        persist()
    }

    fun selectLayer(layerId: String) {
        val exists = currentFrame()?.layers?.any { it.id == layerId } == true
        if (exists) state = state.copy(selectedLayerId = layerId)
    }

    fun toggleLayerVisibility(layerId: String) {
        val frame = currentFrame() ?: return
        val layer = frame.layers.firstOrNull { it.id == layerId } ?: return
        pushUndoSnapshot()
        updateCurrentFrame(frame.copy(layers = frame.layers.map {
            if (it.id == layerId) it.copy(visible = !it.visible) else it
        }))
        persist()
    }

    fun deleteLayer(layerId: String) {
        val frame = currentFrame() ?: return
        if (frame.layers.size <= 1) return
        pushUndoSnapshot()
        val remaining = frame.layers.filterNot { it.id == layerId }
        updateCurrentFrame(frame.copy(layers = remaining))
        if (state.selectedLayerId == layerId) state = state.copy(selectedLayerId = remaining.last().id)
        persist()
    }

    fun addFrame() {
        val frame = currentFrame() ?: return
        pushUndoSnapshot()
        val duplicate = PixelFrame(
            layers = frame.layers.map(PixelLayer::deepCopy),
            durationMs = frame.durationMs,
        )
        state = state.copy(document = state.document.copy(frames = state.document.frames + duplicate), frameIndex = state.document.frames.size)
        persist()
    }

    fun selectFrame(index: Int) {
        if (index !in state.document.frames.indices) return
        val frame = state.document.frames[index]
        val selected = frame.layers.firstOrNull { it.id == state.selectedLayerId }?.id ?: frame.layers.first().id
        state = state.copy(frameIndex = index, selectedLayerId = selected)
    }

    fun deleteFrame(index: Int) {
        if (state.document.frames.size <= 1 || index !in state.document.frames.indices) return
        pushUndoSnapshot()
        val frames = state.document.frames.toMutableList().also { it.removeAt(index) }
        val newIndex = state.frameIndex.coerceAtMost(frames.lastIndex)
        val newFrame = frames[newIndex]
        state = state.copy(
            document = state.document.copy(frames = frames),
            frameIndex = newIndex,
            selectedLayerId = newFrame.layers.first().id,
            isPlaying = false,
        )
        persist()
    }

    fun setFrameDuration(durationMs: Int) {
        val frame = currentFrame() ?: return
        val updated = frame.copy(durationMs = durationMs.coerceIn(40, 2000))
        updateCurrentFrame(updated)
        persist()
    }

    fun setPlaying(playing: Boolean) {
        state = state.copy(isPlaying = playing)
    }

    fun advanceFrame() {
        if (state.document.frames.isNotEmpty()) {
            val next = (state.frameIndex + 1) % state.document.frames.size
            selectFrame(next)
        }
    }

    fun clearLayer() {
        val frame = currentFrame() ?: return
        val layer = frame.layers.firstOrNull { it.id == state.selectedLayerId } ?: return
        if (layer.pixels.all { it == 0 }) return
        pushUndoSnapshot()
        replaceActiveLayer(layer.copy(pixels = IntArray(state.document.width * state.document.height)), persistAfter = true)
    }

    fun renderCurrentFrame(): Bitmap {
        val doc = state.document
        val frame = doc.frames[state.frameIndex.coerceIn(0, doc.frames.lastIndex)]
        return Bitmap.createBitmap(compositeFrame(frame, doc.width, doc.height), doc.width, doc.height, Bitmap.Config.ARGB_8888)
    }

    fun renderSpriteSheet(): Bitmap {
        val doc = state.document
        val sheet = Bitmap.createBitmap(doc.width * doc.frames.size, doc.height, Bitmap.Config.ARGB_8888)
        doc.frames.forEachIndexed { index, frame ->
            val frameBitmap = Bitmap.createBitmap(compositeFrame(frame, doc.width, doc.height), doc.width, doc.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(sheet)
            canvas.drawBitmap(frameBitmap, (index * doc.width).toFloat(), 0f, null)
            frameBitmap.recycle()
        }
        return sheet
    }

    private fun replaceActiveLayer(layer: PixelLayer, persistAfter: Boolean) {
        val frame = currentFrame() ?: return
        val updatedFrame = frame.copy(layers = frame.layers.map { if (it.id == layer.id) layer else it })
        updateCurrentFrame(updatedFrame)
        if (persistAfter) persist()
    }

    private fun updateCurrentFrame(frame: PixelFrame) {
        val frames = state.document.frames.toMutableList()
        if (state.frameIndex !in frames.indices) return
        frames[state.frameIndex] = frame
        state = state.copy(document = state.document.copy(frames = frames))
    }

    private fun currentFrame(): PixelFrame? = state.document.frames.getOrNull(state.frameIndex)

    private fun pushUndoSnapshot() {
        undoStack.addLast(state.document)
        while (undoStack.size > MAX_HISTORY) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun validLayerId(document: PixelDocument, frameIndex: Int, requested: String): String {
        val layers = document.frames.getOrNull(frameIndex)?.layers.orEmpty()
        return layers.firstOrNull { it.id == requested }?.id ?: layers.firstOrNull()?.id.orEmpty()
    }

    private fun persist() {
        saveRequests.trySend(state.document)
    }
}
