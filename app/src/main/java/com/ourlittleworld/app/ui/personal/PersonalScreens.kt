package com.ourlittleworld.app.ui.personal

import android.net.Uri
import android.widget.ImageView
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MemoryEntry(val id: Long, val title: String, val note: String, val date: String)

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("OUR LITTLE WORLD", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("Um mundo pequenininho,\nfeito por nós. ♡", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Um cantinho para desenhar, jogar e guardar os momentos que são só nossos.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8E3FF)), shape = RoundedCornerShape(22.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("feito com carinho", color = Color(0xFF514B70), style = MaterialTheme.typography.labelMedium)
                    Text("Cada pixel conta uma história.", color = Color(0xFF343052), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
                Text("✦ ♡ ✦", color = Color(0xFF8A78C9), style = MaterialTheme.typography.titleLarge)
            }
        }
        Text("O que vamos fazer hoje?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        HomeFeatureRow("Ateliê", "Criar pixel art e animações", "✎")
        HomeFeatureRow("Jogos", "Nossa estante de jogos retrô", "♡")
        HomeFeatureRow("Nosso Mundo", "Guardar lembranças especiais", "✦")
        HomeFeatureRow("Galeria", "Rever nossas imagens favoritas", "▧")
        Spacer(Modifier.weight(1f))
        Text("feito por nós, para nós.", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun HomeFeatureRow(title: String, subtitle: String, symbol: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(symbol, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.padding(start = 13.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun OurWorldScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("our_little_world_memories", 0) }
    val entries = remember {
        mutableStateListOf<MemoryEntry>().apply {
            val array = runCatching { JSONArray(prefs.getString("entries", "[]")) }.getOrDefault(JSONArray())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(MemoryEntry(item.optLong("id", i.toLong()), item.optString("title"), item.optString("note"), item.optString("date")))
            }
        }
    }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    fun persist() {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().put("id", entry.id).put("title", entry.title).put("note", entry.note).put("date", entry.date))
        }
        prefs.edit().putString("entries", array.toString()).apply()
    }

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nosso Mundo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Pequenas coisas que merecem ficar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.Favorite, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Guardar uma lembrança", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("O que aconteceu?") }, singleLine = true)
                OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Conte um pouquinho (opcional)") }, minLines = 2)
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val date = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())
                            entries.add(0, MemoryEntry(System.currentTimeMillis(), title.trim(), note.trim(), date))
                            persist()
                            title = ""
                            note = ""
                            Toast.makeText(context, "Lembrança guardada. ♡", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = title.isNotBlank()
                ) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Guardar no nosso mundo")
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Nossa linha do tempo", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            Text("${entries.size} lembranças", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(22.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("♡", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.displaySmall)
                    Text("A primeira lembrança ainda está esperando.", fontWeight = FontWeight.SemiBold)
                    Text("Comecem guardando um momento especial de hoje.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(entries, key = { it.id }) { entry ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(entry.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                if (entry.note.isNotBlank()) Text(entry.note, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(entry.date, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { entries.remove(entry); persist() }) {
                                Icon(Icons.Filled.DeleteOutline, "Apagar lembrança")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("our_little_world_gallery", 0) }
    val images = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getStringSet("images", emptySet()).orEmpty()) }
    }
    fun persist() { prefs.edit().putStringSet("images", images.toSet()).apply() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            if (images.none { it == uri.toString() }) {
                images.add(0, uri.toString())
                persist()
                Toast.makeText(context, "Adicionada à nossa galeria! ♡", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nossa Galeria", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Desenhos, fotos e pedacinhos da nossa história.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.PhotoLibrary, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
        }
        Button(onClick = { picker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
            Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Adicionar imagem")
        }
        Text("${images.size} imagens guardadas", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        if (images.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(22.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✧", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.displaySmall)
                    Text("A galeria está esperando por vocês.", fontWeight = FontWeight.SemiBold)
                    Text("Adicionem desenhos exportados do Ateliê ou fotos favoritas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(images, key = { it }) { imageUri ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            AndroidView(
                                modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp)),
                                factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(android.graphics.Color.rgb(24, 32, 52)) } },
                                update = { view -> runCatching { view.setImageURI(Uri.parse(imageUri)) } }
                            )
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Uma lembrança nossa ♡", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                                IconButton(onClick = { images.remove(imageUri); persist() }) { Icon(Icons.Filled.DeleteOutline, "Remover imagem") }
                            }
                        }
                    }
                }
            }
        }
    }
}
