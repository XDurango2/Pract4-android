package com.uabc.pract4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.uabc.pract4.ui.theme.Pract4Theme
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = GameDatabase.getDatabase(applicationContext)
        val repository = GameRepository(db.saveScoreDao())
        setContent {
            Pract4Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    YahtzeeApp(
                        repository = repository,
                        modifier = Modifier

                    )
                }
            }
        }
    }
}



@Composable
fun YahtzeeApp(
    repository: GameRepository,
    modifier: Modifier = Modifier
) {
    // Crear ViewModel con factory
    val viewModel: GameViewModel = viewModel(
        factory = GameViewModelFactory(repository)
    )

    val navController = rememberNavController()
    val startDestination = Destination.PLAY
    var selectedDestination by rememberSaveable { mutableIntStateOf(startDestination.ordinal) }

    // Snackbar para mostrar mensajes
    val snackbarHostState = remember { SnackbarHostState() }

    // Manejar eventos del ViewModel
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is GameEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is GameEvent.GameOver -> {
                    val message = when (event.winner) {
                        GameWinner.HUMAN -> "¡Felicidades! Has ganado 🎉"
                        GameWinner.COMPUTER -> "El bot ha ganado esta vez 🤖"
                        GameWinner.TIE -> "¡Empate! 🤝"
                    }
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Long
                    )
                }
                else -> { /* Otros eventos */ }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selectedDestination == index,
                        onClick = {
                            navController.navigate(route = destination.route) {
                                // Evitar múltiples copias del mismo destino
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                            selectedDestination = index
                        },
                        icon = {
                            Icon(
                                destination.icon,
                                contentDescription = destination.contentDescription
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { contentPadding ->
        AppNavHost(
            navController = navController,
            startDestination = startDestination,
            gameViewModel = viewModel,
            modifier = Modifier.padding(contentPadding)
        )
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: Destination,
    gameViewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination.route,
        modifier = modifier
    ) {
        composable(Destination.PLAY.route) {
            PlayScreen(
                viewModel = gameViewModel,
                modifier = Modifier
            )
        }

        composable(Destination.SCORE.route) {
            ScoreScreen(
                viewModel = gameViewModel,
                modifier = Modifier
            )
        }

        composable(Destination.LEADERBOARD.route) {
            LeaderboardScreen(
                modifier = Modifier,
                viewModel = gameViewModel
            )
        }
    }
}

/**
 * Pantalla de juego principal que alterna entre humano y bot
 */
@Composable
fun PlayScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel
) {
    // Observar el turno actual
    val uiState by viewModel.uiState.collectAsState()
    val isHumanTurn = uiState.gameState.isHumanTurn

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Transición suave entre pantallas
        Crossfade(
            targetState = isHumanTurn,
            label = "turn_transition"
        ) { showHumanScreen ->
            if (showHumanScreen) {
                DiceScreen(
                    modifier = Modifier,
                    gameViewModel = viewModel,
                    onNavigateToBotView = {
                        viewModel.endPlayerTurn()
                    }
                )
            } else {
                BotScreen(
                    modifier = Modifier,
                    viewModel = viewModel,
                    onNavigateBackToPlay = {
                        viewModel.endBotTurn()
                    }
                )
            }
        }
    }
}

@Composable
fun ScoreScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        ScoreScreenRail(modifier, viewModel)
    }
}

enum class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String
) {
    PLAY("play", "Jugar", Icons.Default.PlayArrow, "Jugar"),
    SCORE("score", "Puntajes", Icons.Default.List, "Tarjeta de puntajes"),
    LEADERBOARD("leaderboard", "Ranking", Icons.Default.Menu, "Tabla de clasificación")
}