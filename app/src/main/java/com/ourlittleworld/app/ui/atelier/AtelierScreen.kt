package com.ourlittleworld.app.ui.atelier

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ourlittleworld.app.domain.editor.PixelTool
import com.ourlittleworld.app.domain.model.PixelFrame
import kotlinx.coroutines.delay

private val atelierPalette = listOf(
    0xFFB9D7FF.toInt(), // sky blue
    0xFFD2C2FF.toInt(), // lavender
    0xFFA9B7FF.toInt(),
    0xFFE8C9FF.toInt(),
    0xFFF3E8FF.toInt(),
    0xFF8CC8D8.toInt(),
    0xFF354563.toInt(),
    0xFFFFFFFF.toInt(),
    0xFF22263D.toInt(),
    0xFFEA9EBD.toInt(),
)

@Composable
fun AtelierScreen(viewModel: AtelierViewModel, modifier: Modifier = Modifier) {
    val state = viewModel.state
    val context = LocalContext.current
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showColorDialog by remember { mutableStateOf(false) }
    var customHex by remember { mutableStateOf("#B9D7FF") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val bitmap = pendingBitmap
        if (uri != null && bitmap != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
            }.onSuccess {
                Toast.makeText(context, "Imagem exportada!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Não foi possível exportar a imagem.", Toast.LENGTH_LONG).show()
            }
        }
        bitmap?.recycle()
        pendingBitmap = null
    }

    val currentFrameDuration = state.document.frames.getOrNull(state.frameIndex)?.durationMs ?: 160
    LaunchedEffect(state.isPlaying, state.frameIndex, currentFrameDuration) {
        if (state.isPlaying) {
            delay(currentFrameDuration.toLong())
            viewModel.advanceFrame()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Ateliê", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Seu pequeno estúdio pixelado", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = viewModel::undo) {
                Icon(Icons.Filled.Undo, contentDescription = "Desfazer")
            }
            IconButton(onClick = viewModel::redo) {
                Icon(Icons.Filled.Redo, contentDescription = "Refazer")
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Tela", color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(16, 32, 64).forEach { canvasSize ->
                    val selected = state.document.width == canvasSize
                    OutlinedButton(
                        onClick = { viewModel.setCanvasSize(canvasSize) },
                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    ) { Text("${canvasSize}²") }
                }
            }
        }

        PixelCanvas(
            state = state,
            onCellTap = viewModel::applyTap,
            onStrokeStart = viewModel::beginStroke,
            onStrokeMove = viewModel::drawCell,
            onStrokeEnd = viewModel::endStroke,
            onViewportTransform = viewModel::transformViewport,
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Ferramentas", "Escolha como deseja editar")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ToolButton(PixelTool.PENCIL, state, viewModel, Icons.Filled.Brush, "Lápis")
                    ToolButton(PixelTool.ERASER, state, viewModel, Icons.Filled.Delete, "Borracha")
                    ToolButton(PixelTool.FILL, state, viewModel, Icons.Filled.FormatColorFill, "Balde")
                    ToolButton(PixelTool.PICKER, state, viewModel, Icons.Filled.Colorize, "Conta-gotas")
                    ToolButton(PixelTool.PAN, state, viewModel, Icons.Filled.PanTool, "Mover / zoom")
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Paleta", "Azuis, lavandas e cores para suas criações", Modifier.weight(1f))
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape)
                            .background(Color(state.selectedColor)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Cor selecionada", tint = contrastingColor(state.selectedColor))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    atelierPalette.forEach { color ->
                        val selected = color == state.selectedColor
                        Surface(
                            modifier = Modifier.size(if (selected) 38.dp else 32.dp),
                            shape = CircleShape,
                            color = Color(color),
                            border = BorderStroke(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF66718D),
                            ),
                            onClick = { viewModel.selectColor(color) },
                        ) {}
                    }
                    OutlinedButton(onClick = { showColorDialog = true }) { Text("+ Cor") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Camadas", "Organize partes diferentes do desenho", Modifier.weight(1f))
                    IconButton(onClick = viewModel::addLayer) {
                        Icon(Icons.Filled.Add, contentDescription = "Adicionar camada")
                    }
                }
                val currentFrame = state.document.frames.getOrNull(state.frameIndex)
                currentFrame?.layers?.forEach { layer ->
                    val selected = layer.id == state.selectedLayerId
                    Surface(
                        onClick = { viewModel.selectLayer(layer.id) },
                        color = if (selected) Color(0xFF293B5A) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(layer.name, modifier = Modifier.weight(1f).padding(start = 10.dp), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            IconButton(onClick = { viewModel.toggleLayerVisibility(layer.id) }) {
                                Icon(
                                    if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (layer.visible) "Ocultar camada" else "Mostrar camada",
                                )
                            }
                            IconButton(onClick = { viewModel.deleteLayer(layer.id) }, enabled = (currentFrame?.layers?.size ?: 1) > 1) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir camada")
                            }
                        }
                    }
                }
                val activeLayer = currentFrame?.layers?.firstOrNull { it.id == state.selectedLayerId }
                if (activeLayer != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Opacidade", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text("${(activeLayer.opacity * 100).toInt()}%", fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = activeLayer.opacity,
                        onValueChange = { viewModel.setLayerOpacity(activeLayer.id, it) },
                        valueRange = 0f..1f,
                    )
                }
                OutlinedButton(onClick = viewModel::clearLayer, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Limpar camada selecionada")
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Animação", "Quadros para criar movimentos", Modifier.weight(1f))
                    IconButton(onClick = { viewModel.setPlaying(!state.isPlaying) }) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pausar animação" else "Reproduzir animação",
                        )
                    }
                    IconButton(onClick = viewModel::addFrame) {
                        Icon(Icons.Filled.Add, contentDescription = "Adicionar quadro")
                    }
                    IconButton(onClick = { viewModel.deleteFrame(state.frameIndex) }, enabled = state.document.frames.size > 1) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir quadro")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.document.frames.forEachIndexed { index, frame ->
                        FrameThumbnail(
                            frame = frame,
                            width = state.document.width,
                            height = state.document.height,
                            index = index,
                            selected = index == state.frameIndex,
                            onClick = { viewModel.selectFrame(index) },
                        )
                    }
                }
                val duration = state.document.frames.getOrNull(state.frameIndex)?.durationMs ?: 160
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Duração do quadro", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("${duration} ms", fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { viewModel.setFrameDuration(it.toInt()) },
                    valueRange = 80f..600f,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GridOn, contentDescription = null)
                    Text("Grade", modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Switch(checked = state.showGrid, onCheckedChange = viewModel::setGridVisible)
                    Spacer(Modifier.width(12.dp))
                    Text("Onion skin", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Switch(checked = state.onionSkin, onCheckedChange = viewModel::setOnionSkin)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::zoomOut, enabled = state.zoom > 1f) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Diminuir zoom")
                    }
                    Text("${(state.zoom * 100).toInt()}%", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = viewModel::zoomIn, enabled = state.zoom < 5f) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Aumentar zoom")
                    }
                    TextButton(onClick = viewModel::resetView) { Text("Centralizar") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Exportar", "Leve suas criações para outros projetos")
                Button(
                    onClick = {
                        pendingBitmap = viewModel.renderCurrentFrame()
                        exportLauncher.launch("our-little-world-frame.png")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar quadro atual em PNG")
                }
                OutlinedButton(
                    onClick = {
                        pendingBitmap = viewModel.renderSpriteSheet()
                        exportLauncher.launch("our-little-world-spritesheet.png")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar spritesheet em PNG")
                }
                Text(
                    "O projeto é salvo automaticamente neste celular. A exportação PNG preserva a transparência.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showColorDialog) {
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text("Adicionar cor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Digite uma cor hexadecimal, por exemplo #9CB8FF.")
                    OutlinedTextField(
                        value = customHex,
                        onValueChange = { customHex = it },
                        singleLine = true,
                        label = { Text("HEX") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = runCatching { android.graphics.Color.parseColor(customHex.trim()) }.getOrNull()
                    if (parsed != null) {
                        viewModel.selectColor(parsed)
                        showColorDialog = false
                    } else {
                        Toast.makeText(context, "Cor inválida. Use #RRGGBB ou #AARRGGBB.", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Usar cor") }
            },
            dismissButton = {
                TextButton(onClick = { showColorDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ToolButton(
    tool: PixelTool,
    state: AtelierUiState,
    viewModel: AtelierViewModel,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    val selected = state.selectedTool == tool
    Surface(
        onClick = { viewModel.selectTool(tool) },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0xFF334969) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(title, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FrameThumbnail(
    frame: PixelFrame,
    width: Int,
    height: Int,
    index: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color(0xFF334969) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val image = remember(frame, width, height) { frameImage(frame, width, height) }
            Image(
                bitmap = image,
                contentDescription = null,
                filterQuality = FilterQuality.None,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF18233A)),
            )
            Text("${index + 1}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun contrastingColor(argb: Int): Color {
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    val luminance = (0.299 * red + 0.587 * green + 0.114 * blue) / 255.0
    return if (luminance > 0.58) Color(0xFF28324B) else Color.White
}
