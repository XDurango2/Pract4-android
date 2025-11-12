package com.uabc.pract4

import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.grid.GridCells

/**
 * Pantalla principal de dados con estado refactorizado
 */
@Composable
fun DiceScreen(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel,
    onNavigateToBotView: () -> Unit = {}
) {
    // Recolectar el estado consolidado
    val uiState by gameViewModel.uiState.collectAsState()
    val diceState = uiState.diceState
    val gameState = uiState.gameState

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Header con información del juego
        GameInfoHeader(
            rollsRemaining = diceState.rollsRemaining,
            currentRound = gameState.currentRound,
            maxRounds = gameState.maxRounds
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Lista de dados
        DiceRow(
            diceResults = diceState.results,
            diceHeld = diceState.held,
            canInteract = diceState.canHoldDice && gameState.isHumanTurn,
            onDiceClick = { index -> gameViewModel.toggleDiceHold(index) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Total actual
        TotalDisplay(total = diceState.results.sum())

        Spacer(modifier = Modifier.height(16.dp))

        // Indicador de turno
        if (gameState.isHumanTurn) {
            Text(
                text = "Tu turno",
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        if (gameState.isGameOver) {
            GameOverDialog(
                winner = gameState.winner?: return,
                playerScore = gameState.humanTotal,
                botScore = gameState.computerTotal,
                onSaveResult = { gameViewModel.saveCurrentGame() },
                onDismiss = { gameViewModel.resetGame() },
                onPlayAgain = {gameViewModel.resetGame()}
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botones de acción
        ActionButtons(
            rollCount = diceState.rollCount,
            maxRolls = diceState.maxRolls,
            isHumanTurn = gameState.isHumanTurn,
            onRoll = { gameViewModel.rollDice() },
            onFinishTurn = onNavigateToBotView,
            onResetTurn = { gameViewModel.resetTurn() }
        )
    }
}

@Composable
private fun GameInfoHeader(
    rollsRemaining: Int,
    currentRound: Int,
    maxRounds: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Tiros restantes",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = rollsRemaining.toString(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Ronda",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "$currentRound/$maxRounds",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )


            }
        }
    }
}

@Composable
private fun DiceRow(
    diceResults: List<Int>,
    diceHeld: List<Boolean>,
    canInteract: Boolean,
    onDiceClick: (Int) -> Unit
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        diceResults.forEachIndexed { index, result ->
            DiceItem(
                result = result,
                isHeld = diceHeld[index],
                canInteract = canInteract,
                onClick = { onDiceClick(index) }
            )
        }
    }
}

@Composable
private fun DiceItem(
    result: Int,
    isHeld: Boolean,
    canInteract: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isHeld) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "dice_scale"
    )

    val imageResource = when (result) {
        1 -> R.drawable.dice_1
        2 -> R.drawable.dice_2
        3 -> R.drawable.dice_3
        4 -> R.drawable.dice_4
        5 -> R.drawable.dice_5
        else -> R.drawable.dice_6
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(4.dp)
    ) {
        Image(
            painter = painterResource(imageResource),
            contentDescription = "Dado con valor $result",
            modifier = Modifier
                .size(80.dp)
                .scale(scale)
                .clickable(enabled = canInteract) { onClick() }
                .border(
                    width = if (isHeld) 3.dp else 0.dp,
                    color = if (isHeld)
                        MaterialTheme.colorScheme.primary
                    else
                        Color.Transparent
                )
                .padding(4.dp)
        )

        if (isHeld) {
            Text(
                text = "Held",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TotalDisplay(total: Int) {
    Card(
        modifier = Modifier.padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total:",
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = total.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun ActionButtons(
    rollCount: Int,
    maxRolls: Int,
    isHumanTurn: Boolean,
    onRoll: () -> Unit,
    onFinishTurn: () -> Unit,
    onResetTurn: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Botón principal
        Button(
            onClick = {
                if (rollCount < maxRolls) {
                    onRoll()
                } else {
                    onFinishTurn()
                }
            },
            enabled = isHumanTurn,
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Text(
                text = when {
                    rollCount == 0 -> "Lanzar Dados"
                    rollCount < maxRolls -> "Lanzar de nuevo (${maxRolls - rollCount} restantes)"
                    else -> "Finalizar Turno"
                }
            )
        }

        // Botón de reset (solo si está en medio del turno)
        if (rollCount > 0 && rollCount < maxRolls && isHumanTurn) {
            OutlinedButton(
                onClick = onResetTurn,
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Reiniciar Turno")
            }
        }
    }
}



/**
 * Pantalla de visualización del bot con estado refactorizado
 */
@Composable
fun BotScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel,
    onNavigateBackToPlay: () -> Unit = {}
) {
    // Recolectar estado consolidado
    val uiState by viewModel.uiState.collectAsState()
    val diceState = uiState.diceState
    val gameState = uiState.gameState
    val botState = uiState.botState

    // Ejecutar turno del bot automáticamente
    LaunchedEffect(gameState.isHumanTurn) {
        if (!gameState.isHumanTurn && !gameState.isGameOver) {
            delay(1000)
            viewModel.playMasterBotTurn()
        }
    }

    // Regresar cuando sea turno del jugador
    LaunchedEffect(gameState.isHumanTurn) {
        if (gameState.isHumanTurn && !gameState.isGameOver) {
            delay(1000)
            onNavigateBackToPlay()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header del Bot
        BotHeader(
            isThinking = botState.isThinking,
            actionText = if (botState.isThinking) "¡Pensando!" else "Listo"
        )

        // Estado actual del juego
        GameStatusCard(
            rollCount = diceState.rollCount,
            maxRolls = diceState.maxRolls,
            total = diceState.results.sum(),
            currentRound = gameState.currentRound
        )

        // Acción actual del bot
        AnimatedVisibility(
            visible = botState.currentAction.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            BotActionCard(
                action = botState.currentAction,
                isThinking = botState.isThinking
            )
        }

        // Grid de dados
        DiceGrid(
            diceResults = diceState.results,
            diceHeld = diceState.held,
            isThinking = botState.isThinking
        )

        // Puntajes del bot
        BotScoresCard(
            completedCategories = gameState.computerScores.count { it.isAssigned },
            totalScore = gameState.computerTotal
        )
    }
}

@Composable
private fun BotHeader(
    isThinking: Boolean,
    actionText: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar animado
            BotAvatar(isThinking = isThinking)

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "MasterBot",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Text(
                text = actionText,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BotAvatar(isThinking: Boolean) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "rotation")
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        )

        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Bot Avatar",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .size(48.dp)
                .then(
                    if (isThinking) {
                        Modifier.rotate(rotation)
                    } else {
                        Modifier
                    }
                )
        )
    }
}

@Composable
private fun GameStatusCard(
    rollCount: Int,
    maxRolls: Int,
    total: Int,
    currentRound: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Estado Actual",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Tiro: $rollCount/$maxRolls",
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Total: $total",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Turno del Bot",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ronda $currentRound",
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BotActionCard(
    action: String,
    isThinking: Boolean
) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = action,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )

            if (isThinking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
private fun DiceGrid(
    diceResults: List<Int>,
    diceHeld: List<Boolean>,
    isThinking: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Dados",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = diceResults,
                    key = { index, _ -> index }
                ) { index, result ->
                    BotDiceItem(
                        result = result,
                        isHeld = diceHeld[index],
                        isThinking = isThinking
                    )
                }
            }
        }
    }
}

@Composable
private fun BotDiceItem(
    result: Int,
    isHeld: Boolean,
    isThinking: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isHeld) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bot_dice_scale"
    )

    val imageResource = when (result) {
        1 -> R.drawable.dice_1
        2 -> R.drawable.dice_2
        3 -> R.drawable.dice_3
        4 -> R.drawable.dice_4
        5 -> R.drawable.dice_5
        else -> R.drawable.dice_6
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .scale(scale)
                .border(
                    width = if (isHeld) 3.dp else 1.dp,
                    color = if (isHeld)
                        MaterialTheme.colorScheme.tertiary
                    else
                        MaterialTheme.colorScheme.outline
                )
                .background(
                    color = if (isHeld)
                        MaterialTheme.colorScheme.tertiaryContainer
                    else
                        MaterialTheme.colorScheme.surface
                )
                .padding(8.dp)
                .alpha(if (isThinking) 0.7f else 1f)
        ) {
            Image(
                painter = painterResource(imageResource),
                contentDescription = "Dado con valor $result",
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isHeld) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Retenido",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BotScoresCard(
    completedCategories: Int,
    totalScore: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Puntaje del Bot",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Categorías completadas:",
                    fontSize = 14.sp
                )
                Text(
                    text = "$completedCategories/13",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total:",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = totalScore.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}