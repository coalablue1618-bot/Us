package com.ourlittleworld.app.ui.games

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.UUID

private data class GameEntry(val fileName: String, val name: String, val system: String)

@Composable
fun GamesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("our_little_world_games", 0) }
    val romDirectory = remember { File(context.filesDir, "roms").apply { mkdirs() } }
    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            prefs.getStringSet("roms", emptySet()).orEmpty().forEach { raw ->
                val p = raw.split("|", limit = 3)
                if (p.size == 3 && File(romDirectory, p[0]).isFile) add(GameEntry(p[0], p[1], p[2]))
            }
        }
    }
    var filter by remember { mutableStateOf("Todos") }
    fun systemFor(name: String): String? = when (name.substringAfterLast('.', "").lowercase()) {
        "gb" -> "Game Boy"
        "gbc" -> "Game Boy Color"
        "gba" -> "Game Boy Advance"
        "nds" -> "Nintendo DS"
        else -> null
    }
    fun persist() {
        prefs.edit().putStringSet("roms", games.map { "${it.fileName}|${it.name.replace("|", " ")}|${it.system}" }.toSet()).apply()
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: uri.lastPathSegment ?: "Jogo.gb"
            val system = systemFor(name)
            if (system == null) {
                Toast.makeText(context, "Formato não reconhecido. Use GB, GBC, GBA ou NDS.", Toast.LENGTH_LONG).show()
            } else {
                runCatching {
                    val fileName = UUID.randomUUID().toString() + "." + name.substringAfterLast('.').lowercase()
                    val target = File(romDirectory, fileName)
                    context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                        ?: error("Não foi possível ler o arquivo")
                    games.add(GameEntry(fileName, name, system))
                    persist()
                    Toast.makeText(context, "Jogo adicionado à nossa estante! ♡", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Não foi possível importar esse arquivo.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val visible = games.filter { filter == "Todos" || it.system.contains(filter, true) }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nosso cantinho gamer", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Uma coleção pequena, só nossa. ♡", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.SportsEsports, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8E3FF))) {
            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("A nossa estante", color = Color(0xFF343052), fontWeight = FontWeight.Bold)
                    Text("Importe seus jogos e abra aqui mesmo, sem outro emulador instalado.", color = Color(0xFF514B70), style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Filled.Favorite, null, tint = Color(0xFF8A78C9), modifier = Modifier.size(28.dp))
            }
        }
        Button(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
            Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Adicionar jogo à coleção")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Todos", "Game Boy", "Advance", "DS").forEach { option ->
                FilterChip(selected = filter == option, onClick = { filter = option }, label = { Text(option) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jogos guardados", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            Text("${visible.size} itens", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        if (visible.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✦", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Ainda não tem jogo por aqui", fontWeight = FontWeight.Bold)
                    Text("Importe um arquivo GB, GBC, GBA ou NDS para começar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(visible, key = { it.fileName }) { game ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFDCE8FF)), contentAlignment = Alignment.Center) {
                                Text("✦", color = Color(0xFF596A9C), style = MaterialTheme.typography.headlineSmall)
                            }
                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                Text(game.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text(game.system, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = {
                                context.startActivity(Intent(context, EmulatorActivity::class.java).apply {
                                    putExtra(EmulatorActivity.EXTRA_ROM_FILE, game.fileName)
                                    putExtra(EmulatorActivity.EXTRA_GAME_NAME, game.name)
                                    putExtra(EmulatorActivity.EXTRA_SYSTEM, game.system)
                                })
                            }) { Icon(Icons.Filled.PlayArrow, "Jogar agora", tint = MaterialTheme.colorScheme.primary) }
                            IconButton(onClick = {
                                File(romDirectory, game.fileName).delete()
                                games.remove(game)
                                persist()
                            }) { Icon(Icons.Filled.DeleteOutline, "Remover da coleção") }
                        }
                    }
                }
            }
        }
        Text("O motor de jogo é carregado pela internet na primeira abertura. Seus arquivos importados ficam salvos no aparelho.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}