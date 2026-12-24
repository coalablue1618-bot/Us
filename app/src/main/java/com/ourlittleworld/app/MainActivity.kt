package com.ourlittleworld.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ourlittleworld.app.ui.atelier.AtelierViewModel
import com.ourlittleworld.app.ui.atelier.AtelierScreen
import com.ourlittleworld.app.ui.games.GamesScreen
import com.ourlittleworld.app.ui.theme.OurLittleWorldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OurLittleWorldTheme { OurLittleWorldApp() } }
    }
}
private enum class AppTab(val label: String) {
    HOME("Início"), ATELIER("Ateliê"), GAMES("Jogos"), OUR_WORLD("Nós"), GALLERY("Galeria")
}
@Composable
private fun OurLittleWorldApp() {
    var selectedTab by remember { mutableStateOf(AppTab.ATELIER) }
    val atelierViewModel: AtelierViewModel = viewModel()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(when (tab) {
                                AppTab.HOME -> Icons.Filled.Home
                                AppTab.ATELIER -> Icons.Filled.Palette
                                AppTab.GAMES -> Icons.Filled.SportsEsports
                                AppTab.OUR_WORLD -> Icons.Filled.Favorite
                                AppTab.GALLERY -> Icons.Filled.Collections
                            }, contentDescription = tab.label)
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (selectedTab) {
            AppTab.ATELIER -> AtelierScreen(atelierViewModel, Modifier.padding(padding))
            AppTab.GAMES -> GamesScreen(Modifier.padding(padding))
            AppTab.HOME -> PersonalFeatureScreen("Nosso pequeno universo", "Um cantinho para criar, jogar e guardar as nossas histórias.", Modifier.padding(padding))
            AppTab.OUR_WORLD -> PersonalFeatureScreen("Nosso Mundo", "Pequenas lembranças, datas especiais e coisas que só a gente entende.", Modifier.padding(padding))
            AppTab.GALLERY -> PersonalFeatureScreen("Galeria", "Um lugarzinho para guardar tudo o que a gente criar.", Modifier.padding(padding))
        }
    }
}
@Composable
private fun PersonalFeatureScreen(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}