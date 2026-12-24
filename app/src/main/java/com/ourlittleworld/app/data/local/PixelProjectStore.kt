package com.ourlittleworld.app.data.local

import android.content.Context
import android.util.AtomicFile
import android.util.Base64
import com.ourlittleworld.app.domain.model.PixelDocument
import com.ourlittleworld.app.domain.model.PixelFrame
import com.ourlittleworld.app.domain.model.PixelLayer
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Small local project store. The document is autosaved inside the app's private files directory. */
class PixelProjectStore(context: Context) {
    private val file = context.getFileStreamPath("atelier_autosave.json")

    fun save(document: PixelDocument) {
        val root = JSONObject()
            .put("width", document.width)
            .put("height", document.height)
        val frames = JSONArray()
        document.frames.forEach { frame ->
            val frameJson = JSONObject()
                .put("id", frame.id)
                .put("durationMs", frame.durationMs)
            val layers = JSONArray()
            frame.layers.forEach { layer ->
                layers.put(
                    JSONObject()
                        .put("id", layer.id)
                        .put("name", layer.name)
                        .put("visible", layer.visible)
                        .put("opacity", layer.opacity.toDouble())
                        .put("pixels", encodePixels(layer.pixels)),
                )
            }
            frameJson.put("layers", layers)
            frames.put(frameJson)
        }
        root.put("frames", frames)
        // AtomicFile: se o app fechar no meio da gravação, o desenho anterior continua inteiro
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(root.toString().toByteArray())
            atomic.finishWrite(output)
        } catch (error: Exception) {
            atomic.failWrite(output)
            throw error
        }
    }

    fun load(): PixelDocument? {
        return runCatching {
            val root = JSONObject(String(AtomicFile(file).readFully()))
            val width = root.getInt("width").coerceIn(1, 256)
            val height = root.getInt("height").coerceIn(1, 256)
            val framesJson = root.getJSONArray("frames")
            val frames = buildList {
                for (frameIndex in 0 until framesJson.length()) {
                    val frameJson = framesJson.getJSONObject(frameIndex)
                    val layersJson = frameJson.getJSONArray("layers")
                    val layers = buildList {
                        for (layerIndex in 0 until layersJson.length()) {
                            val layerJson = layersJson.getJSONObject(layerIndex)
                            add(
                                PixelLayer(
                                    id = layerJson.optString("id"),
                                    name = layerJson.optString("name", "Camada ${layerIndex + 1}"),
                                    pixels = decodePixels(layerJson.optString("pixels"), width * height),
                                    visible = layerJson.optBoolean("visible", true),
                                    opacity = layerJson.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                                ),
                            )
                        }
                    }
                    if (layers.isNotEmpty()) {
                        add(
                            PixelFrame(
                                id = frameJson.optString("id"),
                                layers = layers,
                                durationMs = frameJson.optInt("durationMs", 160).coerceIn(40, 2000),
                            ),
                        )
                    }
                }
            }
            if (frames.isEmpty()) null else PixelDocument(width, height, frames)
        }.getOrNull()
    }

    private fun encodePixels(pixels: IntArray): String {
        val buffer = ByteBuffer.allocate(pixels.size * Int.SIZE_BYTES).order(ByteOrder.BIG_ENDIAN)
        pixels.forEach { buffer.putInt(it) }
        return Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
    }

    private fun decodePixels(encoded: String, expectedSize: Int): IntArray {
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        return IntArray(expectedSize) { index ->
            if (buffer.remaining() >= Int.SIZE_BYTES) buffer.int else 0
        }
    }
}
