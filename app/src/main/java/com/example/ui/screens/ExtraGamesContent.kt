package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.ArenaColorOption
import com.example.domain.WordGuessEngine
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.ActiveColorReflexState
import com.example.ui.viewmodel.ActiveMemoryState
import com.example.ui.viewmodel.ActiveSpeedMathState
import com.example.ui.viewmodel.ActiveTriviaState
import com.example.ui.viewmodel.ActiveWordGuessState
import com.example.ui.viewmodel.ActiveXoxState

// 3. Speed Math UI
@Composable
internal fun ColumnScope.SpeedMathArenaContent(
    state: ActiveSpeedMathState,
    onAnswer: (Int) -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = "${state.correctCount}/${state.totalAttempts} doğru işlem",
            syncedToServer = state.syncedToServer,
            onRestart = onRestart,
            onExit = onExit,
        )
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Skor • Seri: ${state.streak}x", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${state.score}",
                    style = MaterialTheme.typography.displaySmall,
                    color = ElectricCyanLight,
                )
            }
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("finish_speed_math_button"),
            ) {
                Text("Bitir")
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = ArenaAmberLight,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = state.question.prompt,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (state.feedbackMessage.isNotBlank()) {
                Text(
                    text = state.feedbackMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.feedbackMessage.startsWith("+")) EmeraldWin else CoralLoss,
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.question.options.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEachIndexed { colIdx, option ->
                    val btnIdx = rowIdx * 2 + colIdx
                    Button(
                        onClick = { onAnswer(option) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .testTag("speed_math_opt_$btnIdx"),
                    ) {
                        Text(
                            text = option.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// 4. Memory Match 4x4 UI
@Composable
internal fun ColumnScope.MemoryArenaContent(
    state: ActiveMemoryState,
    onFlipCard: (Int) -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = "${state.matchedPairs}/8 çift • ${state.moves} hamle",
            syncedToServer = state.syncedToServer,
            onRestart = onRestart,
            onExit = onExit,
        )
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Eşleşen: ${state.matchedPairs}/8 • Hamle: ${state.moves}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${state.score} Puan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VioletAccent,
                )
            }
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("finish_memory_button"),
            ) {
                Text("Bitir")
            }
        }
    }

    if (state.feedbackMessage.isNotBlank()) {
        Text(
            text = state.feedbackMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = ElectricCyanLight,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.cards.chunked(4).forEach { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowCards.forEach { card ->
                    val isFaceUp = card.matched || card.index in state.revealedIndices
                    Surface(
                        onClick = { onFlipCard(card.index) },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            card.matched -> EmeraldWin.copy(alpha = 0.2f)
                            isFaceUp -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = when {
                                card.matched -> EmeraldWin
                                isFaceUp -> ElectricCyanLight
                                else -> MaterialTheme.colorScheme.outline
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .testTag("memory_card_${card.index}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(4.dp),
                        ) {
                            if (isFaceUp) {
                                Text(
                                    text = card.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = if (card.matched) EmeraldWin else MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.HelpOutline,
                                    contentDescription = "Kapalı Kart",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 5. Color Reflex (Stroop) UI
@Composable
internal fun ColumnScope.ColorReflexArenaContent(
    state: ActiveColorReflexState,
    onPickColor: (ArenaColorOption) -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = "${state.correctCount}/${state.totalAttempts} doğru renk tepkisi",
            syncedToServer = state.syncedToServer,
            onRestart = onRestart,
            onExit = onExit,
        )
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Seri: ${state.streak}x • Doğru: ${state.correctCount}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${state.score} Puan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyanLight,
                )
            }
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("finish_reflex_button"),
            ) {
                Text("Bitir")
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = ElectricCyanLight,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "YAZININ RENGİNİ SEÇ!",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = state.prompt.wordText,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(state.prompt.inkColor.hexColor),
            )
            if (state.feedbackMessage.isNotBlank()) {
                Text(
                    text = state.feedbackMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.feedbackMessage.startsWith("+")) EmeraldWin else CoralLoss,
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ArenaColorOption.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { option ->
                    Button(
                        onClick = { onPickColor(option) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(option.hexColor),
                            contentColor = Color(0xFF090D16),
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("reflex_color_${option.name}"),
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

// 6. Trivia Quiz UI
@Composable
internal fun ColumnScope.TriviaArenaContent(
    state: ActiveTriviaState,
    onAnswer: (Int) -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = "${state.correctCount}/${state.questions.size} soru doğru yanıtlandı",
            syncedToServer = state.syncedToServer,
            onRestart = onRestart,
            onExit = onExit,
        )
        return
    }

    val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
    val progress = (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Soru ${state.currentIndex + 1}/${state.questions.size} • ${currentQ.category}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaAmberLight,
                    )
                    Text(
                        text = "${state.score} Puan",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyanLight,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ElectricCyanLight,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = currentQ.prompt,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        currentQ.options.forEachIndexed { idx, optionText ->
            val selected = state.selectedOption == idx
            val answered = state.selectedOption != null
            val isCorrectOption = idx == currentQ.correctIndex
            val bgColor = when {
                answered && isCorrectOption -> EmeraldWin.copy(alpha = 0.22f)
                selected && !isCorrectOption -> CoralLoss.copy(alpha = 0.22f)
                else -> MaterialTheme.colorScheme.surface
            }
            val borderColor = when {
                answered && isCorrectOption -> EmeraldWin
                selected && !isCorrectOption -> CoralLoss
                else -> MaterialTheme.colorScheme.outline
            }
            Surface(
                onClick = { onAnswer(idx) },
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("trivia_option_$idx"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${'A' + idx})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyanLight,
                    )
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        if (state.feedbackMessage.isNotBlank()) {
            Text(
                text = state.feedbackMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.feedbackMessage.startsWith("Doğru")) EmeraldWin else CoralLoss,
            )
        }

        OutlinedButton(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("finish_trivia_button"),
        ) {
            Text("Yarışmayı Bitir")
        }
    }
}

// 7. Word Guess (Adam Asmaca) UI
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.WordGuessArenaContent(
    state: ActiveWordGuessState,
    onGuessLetter: (Char) -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = if (state.won) "Kelime bulundu: ${state.targetWord}" else "Doğru kelime: ${state.targetWord}",
            syncedToServer = state.syncedToServer,
            onRestart = onRestart,
            onExit = onExit,
        )
        return
    }

    val remainingLives = (state.maxWrong - state.wrongCount).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "İpucu: ${state.categoryHint}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArenaAmberLight,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(state.maxWrong) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = if (idx < remainingLives) CoralLoss else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("finish_word_guess_button"),
                ) {
                    Text("Pes Et")
                }
            }
        }

        // Hidden Word Boxes
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.targetWord.forEach { ch ->
                        val revealed = ch in state.guessedLetters
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (revealed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, if (revealed) ElectricCyanLight else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(width = 34.dp, height = 44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (revealed) ch.toString() else "_",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (revealed) ElectricCyanLight else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (state.feedbackMessage.isNotBlank()) {
                    Text(
                        text = state.feedbackMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyanLight,
                    )
                }
            }
        }

        // Turkish Keyboard
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WordGuessEngine.turkishAlphabet.forEach { letter ->
                val used = letter in state.guessedLetters
                val isHit = used && letter in state.targetWord
                val isMiss = used && letter !in state.targetWord
                Surface(
                    onClick = { onGuessLetter(letter) },
                    enabled = !used,
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isHit -> EmeraldWin.copy(alpha = 0.25f)
                        isMiss -> CoralLoss.copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isHit -> EmeraldWin
                            isMiss -> CoralLoss.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.outline
                        },
                    ),
                    modifier = Modifier
                        .size(width = 44.dp, height = 48.dp)
                        .testTag("guess_key_$letter"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isHit -> EmeraldWin
                                isMiss -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

// 8. XOX Arena UI
@Composable
internal fun ColumnScope.XoxArenaContent(
    state: ActiveXoxState,
    onCellClick: (Int) -> Unit,
    onNextRound: () -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = "Sen ${state.playerWins} • Bot ${state.botWins} • Berabere ${state.draws}",
            syncedToServer = state.syncedToServer,
            onRestart = onRestart,
            onExit = onExit,
        )
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Raunt ${state.round}/${state.maxRounds}", style = MaterialTheme.typography.labelLarge, color = ArenaAmberLight)
                Text(
                    text = "Sen ${state.playerWins} - ${state.botWins} Bot",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyanLight,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("finish_xox_button"),
            ) {
                Text("Bitir")
            }
        }
    }

    Text(
        text = state.feedbackMessage,
        style = MaterialTheme.typography.titleMedium,
        color = when (state.roundOutcome) {
            "X" -> EmeraldWin
            "O" -> CoralLoss
            "DRAW" -> ArenaAmberLight
            else -> ElectricCyanLight
        },
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (r in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (c in 0 until 3) {
                    val idx = r * 3 + c
                    val cell = state.board[idx]
                    Surface(
                        onClick = { onCellClick(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = when (cell) {
                            "X" -> ElectricCyanLight.copy(alpha = 0.16f)
                            "O" -> ArenaAmberLight.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 2.dp,
                            color = when (cell) {
                                "X" -> ElectricCyanLight
                                "O" -> ArenaAmberLight
                                else -> MaterialTheme.colorScheme.outline
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .testTag("xox_cell_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (cell) {
                                "X" -> Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "X",
                                    tint = ElectricCyanLight,
                                    modifier = Modifier.size(48.dp),
                                )
                                "O" -> Icon(
                                    imageVector = Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "O",
                                    tint = ArenaAmberLight,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.roundOutcome != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onNextRound,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("xox_next_round_button"),
        ) {
            Text(
                text = if (state.round >= state.maxRounds) "Sonucu Gör ve Kaydet" else "Sonraki Raunt (${state.round + 1}/${state.maxRounds})",
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
