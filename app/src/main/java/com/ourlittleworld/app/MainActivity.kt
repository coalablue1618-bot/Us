@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.ourlittleworld.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ourlittleworld.app.ui.atelier.AtelierViewModel
import com.ourlittleworld.app.ui.atelier.AtelierScreen
import com.ourlittleworld.app.ui.theme.OurLittleWorldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OurLittleWorldTheme {
                OurLittleWorldApp()
            }
        }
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
                            Icon(
                                imageVector = when (tab) {
                                    AppTab.HOME -> Icons.Filled.Home
                                    AppTab.ATELIER -> Icons.Filled.Palette
                                    AppTab.GAMES -> Icons.Filled.SportsEsports
                                    AppTab.OUR_WORLD -> Icons.Filled.Favorite
                                    AppTab.GALLERY -> Icons.Filled.Collections
                                },
                                contentDescription = tab.label,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (selectedTab) {
            AppTab.ATELIER -> AtelierScreen(
                viewModel = atelierViewModel,
                modifier = Modifier.padding(padding),
            )
            AppTab.HOME -> FeatureScreen(
                title = "Nosso pequeno universo",
                subtitle = "Um lugar para jogar, criar e guardar nossas lembranças.",
                modifier = Modifier.padding(padding),
            )
            AppTab.GAMES -> FeatureScreen(
                title = "Biblioteca de jogos",
                subtitle = "Aqui ficará nossa coleção de jogos retrô. O módulo de emulação será integrado em uma próxima etapa.",
                modifier = Modifier.padding(padding),
            )
            AppTab.OUR_WORLD -> FeatureScreen(
                title = "Nosso Mundo",
                subtitle = "Cartinhas, fotos, datas especiais e pequenas surpresas para nós dois.",
                modifier = Modifier.padding(padding),
            )
            AppTab.GALLERY -> FeatureScreen(
                title = "Galeria",
                subtitle = "As criações feitas no Ateliê vão ganhar um cantinho especial aqui.",
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun FeatureScreen(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
