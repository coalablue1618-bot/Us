package com.ourlittleworld.app.domain.model

import java.util.UUID

/** A single editable layer. Pixels are stored as Android ARGB integers; 0 means transparent. */
data class PixelLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val pixels: IntArray,
    val visible: Boolean = true,
    val opacity: Float = 1f,
) {
    fun deepCopy(): PixelLayer = copy(pixels = pixels.copyOf())
}

data class PixelFrame(
    val id: String = UUID.randomUUID().toString(),
    val layers: List<PixelLayer>,
    val durationMs: Int = 160,
) {
    fun deepCopy(): PixelFrame = copy(layers = layers.map(PixelLayer::deepCopy))
}

data class PixelDocument(
    val width: Int,
    val height: Int,
    val frames: List<PixelFrame>,
) {
    fun deepCopy(): PixelDocument = copy(frames = frames.map(PixelFrame::deepCopy))

    companion object {
        fun newDocument(width: Int = 32, height: Int = 32): PixelDocument {
            val baseLayer = PixelLayer(
                name = "Camada 1",
                pixels = IntArray(width * height),
            )
            return PixelDocument(
                width = width,
                height = height,
                frames = listOf(PixelFrame(layers = listOf(baseLayer))),
            )
        }
    }
}

/** Composites visible layers from bottom to top into one ARGB pixel array. */
fun compositeFrame(frame: PixelFrame, width: Int, height: Int): IntArray {
    val output = IntArray(width * height)
    frame.layers.filter { it.visible }.forEach { layer ->
        val opacity = layer.opacity.coerceIn(0f, 1f)
        for (index in output.indices) {
            val source = layer.pixels.getOrElse(index) { 0 }
            val sourceAlpha = ((source ushr 24) and 0xFF) / 255f * opacity
            if (sourceAlpha <= 0f) continue

            val destination = output[index]
            val destinationAlpha = ((destination ushr 24) and 0xFF) / 255f
            val outAlpha = sourceAlpha + destinationAlpha * (1f - sourceAlpha)
            if (outAlpha <= 0f) {
                output[index] = 0
                continue
            }

            val sourceRed = (source ushr 16) and 0xFF
            val sourceGreen = (source ushr 8) and 0xFF
            val sourceBlue = source and 0xFF
            val destinationRed = (destination ushr 16) and 0xFF
            val destinationGreen = (destination ushr 8) and 0xFF
            val destinationBlue = destination and 0xFF

            val red = ((sourceRed * sourceAlpha + destinationRed * destinationAlpha * (1f - sourceAlpha)) / outAlpha).toInt()
            val green = ((sourceGreen * sourceAlpha + destinationGreen * destinationAlpha * (1f - sourceAlpha)) / outAlpha).toInt()
            val blue = ((sourceBlue * sourceAlpha + destinationBlue * destinationAlpha * (1f - sourceAlpha)) / outAlpha).toInt()
            output[index] = ((outAlpha * 255f).toInt().coerceIn(0, 255) shl 24) or
                (red.coerceIn(0, 255) shl 16) or
                (green.coerceIn(0, 255) shl 8) or blue.coerceIn(0, 255)
        }
    }
    return output
}
