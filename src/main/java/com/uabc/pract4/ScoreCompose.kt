package com.uabc.pract4

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.compose.material3.NavigationRail
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import com.uabc.pract4.ScoreCalculator.calculatePossibleScores
enum class DestinationScore(
    val route: String,
    val icon: ImageVector,
    val label: String,
    val contentDescription: String
){
    SCORECARD(
        route = "scorecard",
        icon = Icons.Default.List,
        label = "Scores",
        contentDescription = "Score card"
    ),
    COMBINATIONS(
        route = "combinations",
        icon = Icons.Default.Menu,
        label = "Possible",
        contentDescription = "Possible combinations"
    )


}

@Composable
fun ScoreScreenRail(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel
) {
    val navController = rememberNavController()
    val startDestination = DestinationScore.COMBINATIONS
    var selectedDestination by rememberSaveable { mutableIntStateOf(startDestination.ordinal) }

    Scaffold(modifier = modifier) { contentPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            // NavigationRail a la izquierda
            NavigationRail {
                DestinationScore.entries.forEachIndexed { index, destination ->
                    NavigationRailItem(
                        selected = selectedDestination == index,
                        onClick = {
                            navController.navigate(destination.route) {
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

            // Contenido a la derecha
            ScoreNavHost(
                navController = navController,
                startDestination = startDestination.route,
                gameViewModel = gameViewModel,
                modifier = Modifier.weight(1f) // Ocupa el resto del espacio
            )
        }
    }
}
@Composable
fun ScoreNavHost(
    navController: NavHostController,
    startDestination: String,
    gameViewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(DestinationScore.SCORECARD.route) {
            ScorecardScreen(gameViewModel = gameViewModel)
        }
        composable(DestinationScore.COMBINATIONS.route) {
            CombinationsScreen(
                gameViewModel = gameViewModel,
                onAcceptScore = { category, score ->
                   gameViewModel.assignScore(category,score)
                }
            )
        }
    }
}

@Composable
fun ScoreItem(category: ScoreCategory) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = category.name,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = category.score?.toString() ?: "---",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (category.score == null)
                    MaterialTheme.colorScheme.outline
                else
                    MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun ScorecardScreen(gameViewModel: GameViewModel, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Columna Human
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = "Player",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(gameViewModel.humanScores) { _, category ->
                    ScoreItem(category)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TotalCard(scores = gameViewModel.humanScores)
        }

        // Columna Computer
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    text = "MasterBot",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(gameViewModel.computerScores) { _, category ->
                    ScoreItem(category)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TotalCard(scores = gameViewModel.computerScores)
        }
    }
}

@Composable
fun CombinationsScreen(
    gameViewModel: GameViewModel,
    onAcceptScore: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by gameViewModel.uiState.collectAsState()
    val SelectionEnabled = uiState.gameState.isHumanTurn && uiState.diceState.hasRolled
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Posibles Combinaciones",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        val possibleScores = remember(uiState.diceState.results, uiState.gameState.humanScores){
            calculatePossibleScores(
                uiState.diceState.results,
                uiState.gameState.humanScores
            )
        }
        if (!SelectionEnabled) {
            Card(
                modifier = Modifier.fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = if (!uiState.gameState.isHumanTurn) {
                        "⚠️ Espera tu turno"
                    } else {
                        "⚠️ Debes lanzar los dados primero"
                    },
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(possibleScores) { _, (category, score) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (SelectionEnabled && category.score == null) {
                            onAcceptScore(category.name, score)
                        }
                    },
                    enabled = SelectionEnabled && category.score == null,
                    colors = CardDefaults.cardColors(
                        containerColor = if (category.score == null)
                            MaterialTheme.colorScheme.surface
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(category.name, fontSize = 18.sp)
                            if (category.score != null) {
                                Text(
                                    "Already assigned: ${category.score}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        Text(
                            text = score.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (category.score == null)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TotalCard(scores: List<ScoreCategory>) {
    val total = scores.mapNotNull { it.score }.sum()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("TOTAL", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(total.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ScoreScreenPreview() {
    MaterialTheme {
       // ScoreScreenRail(gameViewModel = GameViewModel())
    }
}