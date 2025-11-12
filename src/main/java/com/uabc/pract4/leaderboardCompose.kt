package com.uabc.pract4

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.filled.Delete
/**
 * Diálogo que se muestra al finalizar el juego
 */
@Composable
fun GameOverDialog(
    winner: GameWinner,
    playerScore: Int,
    botScore: Int,
    onSaveResult: (String) -> Unit,
    onPlayAgain: () -> Unit,
    onDismiss: () -> Unit
) {
    var playerName by remember { mutableStateOf("Jugador") }
    var showNameInput by remember { mutableStateOf(winner == GameWinner.HUMAN) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Título según resultado
                Text(
                    text = when (winner) {
                        GameWinner.HUMAN -> "¡Victoria! 🏆"
                        GameWinner.COMPUTER -> "Derrota 🤖"
                        GameWinner.TIE -> "¡Empate! 🤝"
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (winner) {
                        GameWinner.HUMAN -> MaterialTheme.colorScheme.primary
                        GameWinner.COMPUTER -> MaterialTheme.colorScheme.error
                        GameWinner.TIE -> MaterialTheme.colorScheme.tertiary
                    },
                    textAlign = TextAlign.Center
                )

                Divider()

                // Puntajes finales
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ScoreColumn(
                        label = "Tu puntaje",
                        score = playerScore,
                        isWinner = winner == GameWinner.HUMAN
                    )

                    ScoreColumn(
                        label = "Bot",
                        score = botScore,
                        isWinner = winner == GameWinner.COMPUTER
                    )
                }

                // Diferencia de puntos
                val difference = kotlin.math.abs(playerScore - botScore)
                if (winner != GameWinner.TIE) {
                    Text(
                        text = "Diferencia: $difference puntos",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Divider()



                // Botones de acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cerrar")
                    }

                    Button(
                        onClick = {
                            onSaveResult(playerName)
                            onPlayAgain()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Jugar de nuevo")
                    }
                }


                    TextButton(
                        onClick = {
                            onSaveResult(playerName)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar en marcador")
                    }

            }
        }
    }
}

@Composable
private fun ScoreColumn(
    label: String,
    score: Int,
    isWinner: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = score.toString(),
            fontSize = 36.sp,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
            color = if (isWinner)
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.onSurface
        )

        if (isWinner) {
            Text(
                text = "Ganador",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
/**
 * Modelo de dominio para entradas del marcador
 */


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel
) {
    val savedGames by viewModel.allSavedGamesFlow.collectAsState(initial = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Todos")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Marcador") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> AllEntriesTab(entries = savedGames, onDelete = { viewModel.deleteSavedGame(it) })


            }
        }
    }
}


@Composable
private fun AllEntriesTab(
    entries: List<SavedGame>,
    onDelete: (SavedGame) -> Unit
) {
    if (entries.isEmpty()) {
        EmptyLeaderboard()
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(entries) { index, game ->
                LeaderboardCard(
                    game = game,
                    rank = index + 1,
                    onDelete = { onDelete(game) }
                )
            }
        }
    }
}



@Composable
private fun EmptyLeaderboard() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🏆",
                fontSize = 64.sp
            )
            Text(
                text = "No hay entradas aún",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Completa un juego para aparecer aquí",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


@Composable
private fun LeaderboardCard(
    game: SavedGame,
    rank: Int,
    onDelete: () -> Unit
) {
    val winnerEmoji = when {
        game.humanTotal > game.computerTotal -> "🏆"
        game.computerTotal > game.humanTotal -> "🤖"
        else -> "🤝"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank y nombre
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when (rank) {
                        1 -> MaterialTheme.colorScheme.primary
                        2 -> MaterialTheme.colorScheme.secondary
                        3 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "#$rank",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Column {
                    Text(game.gameName, fontWeight = FontWeight.Bold)
                    Text("$winnerEmoji ${game.leader}", fontSize = 12.sp)
                    Text(game.formattedDate, fontSize = 10.sp)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("${game.humanTotal} pts", fontWeight = FontWeight.Bold)
                Text("vs ${game.computerTotal}", fontSize = 12.sp)
            }

            IconButton(onClick = { onDelete() }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
            }
        }
    }
}
