@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.ourlittleworld.app

import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

private val navy = Color(0xFF171B30)
private val lavender = Color(0xFFD8CCFF)
private val sky = Color(0xFFB9D8FF)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AtelierApp() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtelierApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("atelier", Context.MODE_PRIVATE) }
    var grid by rememberSaveable { mutableIntStateOf(32) }
    var colorArgb by rememberSaveable { mutableIntStateOf(0xFF8E9EFF.toInt()) }
    var eraser by rememberSaveable { mutableStateOf(false) }
    // Um desenho salvo para cada tamanho de tela; chave = y * grid + x
    val pixels = remember(grid) {
        mutableStateMapOf<Int, Color>().apply {
            prefs.getString("desenho$grid", "").orEmpty().split(';').forEach { item ->
                val parts = item.split(',')
                if (parts.size == 2) put(parts[0].toInt(), Color(parts[1].toInt()))
            }
        }
    }
    val palette = remember {
        listOf(Color(0xFF171B30), Color.White, sky, lavender, Color(0xFF8E9EFF), Color(0xFFB6E3D2), Color(0xFFFFB7CE), Color(0xFFFFD58A))
    }

    fun save() {
        val data = pixels.entries.joinToString(";") { "${it.key},${it.value.toArgb()}" }
        prefs.edit().putString("desenho$grid", data).apply()
    }

    // Pinta a linha inteira entre dois toques, para traços rápidos não falharem
    fun paint(from: Offset, to: Offset, width: Int, height: Int) {
        val cell = minOf(width, height).toFloat() / grid
        if (cell <= 0f) return
        val left = (width - cell * grid) / 2
        val top = (height - cell * grid) / 2
        val steps = ceil((to - from).getDistance() / (cell / 2)).toInt().coerceAtLeast(1)
        for (i in 0..steps) {
            val p = lerp(from, to, i / steps.toFloat())
            val x = floor((p.x - left) / cell).toInt()
            val y = floor((p.y - top) / cell).toInt()
            if (x in 0 until grid && y in 0 until grid) {
                if (eraser) pixels.remove(y * grid + x) else pixels[y * grid + x] = Color(colorArgb)
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = lavender, secondary = sky, background = navy, surface = Color(0xFF242941))) {
        Scaffold(
            containerColor = navy,
            topBar = {
                TopAppBar(
                    title = { Text("Our Little World  ✦  Ateliê") },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = navy, titleContentColor = lavender)
                )
            }
        ) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Seu pequeno estúdio de pixel art", color = sky, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(16, 32, 64).forEach { n ->
                        FilterChip(selected = grid == n, onClick = { grid = n }, label = { Text("${n}×${n}") })
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { pixels.clear(); save() }) { Text("Limpar") }
                }
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF20263D), RoundedCornerShape(18.dp)).padding(8.dp)) {
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(grid, eraser, colorArgb) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                var last = down.position
                                paint(last, last, size.width, size.height)
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    paint(last, change.position, size.width, size.height)
                                    last = change.position
                                    change.consume()
                                }
                                save()
                            }
                        }
                    ) {
                        val cell = minOf(size.width, size.height) / grid
                        val left = (size.width - cell * grid) / 2
                        val top = (size.height - cell * grid) / 2
                        drawRect(Color(0xFF303751), Offset(left, top), Size(cell * grid, cell * grid))
                        pixels.forEach { (key, c) ->
                            drawRect(c, Offset(left + (key % grid) * cell, top + (key / grid) * cell), Size(cell, cell))
                        }
                        for (i in 0..grid) {
                            drawLine(Color(0xFF414966), Offset(left + i * cell, top), Offset(left + i * cell, top + cell * grid), .5f)
                            drawLine(Color(0xFF414966), Offset(left, top + i * cell), Offset(left + cell * grid, top + i * cell), .5f)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !eraser, onClick = { eraser = false }, label = { Text("Lápis") },
                        leadingIcon = { Icon(Icons.Default.Edit, null) })
                    FilterChip(selected = eraser, onClick = { eraser = true }, label = { Text("Borracha") },
                        leadingIcon = { Icon(Icons.Default.AutoFixOff, null) })
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(palette) { c ->
                        Surface(
                            onClick = { colorArgb = c.toArgb(); eraser = false },
                            shape = RoundedCornerShape(50),
                            color = c,
                            border = if (colorArgb == c.toArgb()) BorderStroke(3.dp, Color.White) else null,
                            modifier = Modifier.size(34.dp)
                        ) {}
                    }
                }
                Text("Feito com carinho para vocês dois  ♥", color = lavender, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
