package com.ourlittleworld.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ourlittleworld.app.ui.atelier.AtelierViewModel
import com.ourlittleworld.app.ui.atelier.AtelierScreen
import com.ourlittleworld.app.ui.games.GamesScreen
import com.ourlittleworld.app.ui.personal.GalleryScreen
import com.ourlittleworld.app.ui.personal.HomeScreen
import com.ourlittleworld.app.ui.personal.OurWorldScreen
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
                            Icon(
                                when (tab) {
                                    AppTab.HOME -> Icons.Filled.Home
                                    AppTab.ATELIER -> Icons.Filled.Palette
                                    AppTab.GAMES -> Icons.Filled.SportsEsports
                                    AppTab.OUR_WORLD -> Icons.Filled.Favorite
                                    AppTab.GALLERY -> Icons.Filled.Collections
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        val pageModifier = Modifier.padding(padding)
        when (selectedTab) {
            AppTab.ATELIER -> AtelierScreen(atelierViewModel, pageModifier)
            AppTab.GAMES -> GamesScreen(pageModifier)
            AppTab.HOME -> HomeScreen(pageModifier)
            AppTab.OUR_WORLD -> OurWorldScreen(pageModifier)
            AppTab.GALLERY -> GalleryScreen(pageModifier)
        }
    }
}
