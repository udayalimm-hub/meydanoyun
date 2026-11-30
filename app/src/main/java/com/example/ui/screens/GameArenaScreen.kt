package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ArenaColorOption
import com.example.domain.ArenaGameType
import com.example.domain.MathOp
import com.example.domain.NumberDuelEngine
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.viewmodel.ActiveColorReflexState
import com.example.ui.viewmodel.ActiveMemoryState
import com.example.ui.viewmodel.ActiveNumberGameState
import com.example.ui.viewmodel.ActiveSpeedMathState
import com.example.ui.viewmodel.ActiveTriviaState
import com.example.ui.viewmodel.ActiveWordGameState
import com.example.ui.viewmodel.ActiveWordGuessState
import com.example.ui.viewmodel.ActiveXoxState

@Composable
fun GameArenaScreen(
    gameType: ArenaGameType,
    wordState: ActiveWordGameState,
    numberState: ActiveNumberGameState,
    speedMathState: ActiveSpeedMathState,
    memoryState: ActiveMemoryState,
    colorReflexState: ActiveColorReflexState,
    triviaState: ActiveTriviaState,
    wordGuessState: ActiveWordGuessState,
    xoxState: ActiveXoxState,
    onExit: () -> Unit,
    onRestart: (ArenaGameType) -> Unit,
    onToggleLetter: (Int) -> Unit,
    onClearWord: () -> Unit,
    onShuffleRack: () -> Unit,
    onSubmitWord: () -> Unit,
    onFinishWord: () -> Unit,
    onPickNumber: (Int) -> Unit,
    onSelectOp: (MathOp) -> Unit,
    onResetNumbers: () -> Unit,
    onFinishNumber: () -> Unit,
    onAnswerSpeedMath: (Int) -> Unit,
    onFinishSpeedMath: () -> Unit,
    onFlipMemoryCard: (Int) -> Unit,
    onFinishMemory: () -> Unit,
    onPickReflexColor: (ArenaColorOption) -> Unit,
    onFinishReflex: () -> Unit,
    onAnswerTrivia: (Int) -> Unit,
    onFinishTrivia: () -> Unit,
    onGuessWordLetter: (Char) -> Unit,
    onFinishWordGuess: () -> Unit,
    onPlayXoxCell: (Int) -> Unit,
    onNextXoxRound: () -> Unit,
    onFinishXox: () -> Unit,
) {
    BackHandler(onBack = onExit)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier.testTag("game_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                        Text(
                            text = gameType.title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }

                    val timerDisplay = when (gameType) {
                        ArenaGameType.KELIME_MEYDANI -> "${wordState.timeLeftSec} sn"
                        ArenaGameType.SAYI_AVCISI -> "${numberState.timeLeftSec} sn"
                        ArenaGameType.HIZLI_MATEMATIK -> "${speedMathState.timeLeftSec} sn"
                        ArenaGameType.HAFIZA_KARTLARI -> "${memoryState.timeLeftSec} sn"
                        ArenaGameType.RENK_REFLEKSI -> "${colorReflexState.timeLeftSec} sn"
                        ArenaGameType.BILGI_YARISI -> "${triviaState.elapsedSec} sn"
                        ArenaGameType.ADAM_ASMACA -> "${wordGuessState.elapsedSec} sn"
                        ArenaGameType.XOX_ARENA -> "${xoxState.elapsedSec} sn"
                    }
                    val lowTime = when (gameType) {
                        ArenaGameType.KELIME_MEYDANI -> wordState.timeLeftSec <= 10
                        ArenaGameType.SAYI_AVCISI -> numberState.timeLeftSec <= 10
                        ArenaGameType.HIZLI_MATEMATIK -> speedMathState.timeLeftSec <= 10
                        ArenaGameType.HAFIZA_KARTLARI -> memoryState.timeLeftSec <= 10
                        ArenaGameType.RENK_REFLEKSI -> colorReflexState.timeLeftSec <= 10
                        else -> false
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (lowTime) MaterialTheme.colorScheme.error else ElectricCyanLight,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = timerDisplay,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                when (gameType) {
                    ArenaGameType.KELIME_MEYDANI -> WordArenaContent(
                        state = wordState,
                        onToggleLetter = onToggleLetter,
                        onClearWord = onClearWord,
                        onShuffleRack = onShuffleRack,
                        onSubmitWord = onSubmitWord,
                        onFinish = onFinishWord,
                        onRestart = { onRestart(ArenaGameType.KELIME_MEYDANI) },
                        onExit = onExit,
                    )
                    ArenaGameType.SAYI_AVCISI -> NumberArenaContent(
                        state = numberState,
                        onPickNumber = onPickNumber,
                        onSelectOp = onSelectOp,
                        onResetNumbers = onResetNumbers,
                        onFinish = onFinishNumber,
                        onRestart = { onRestart(ArenaGameType.SAYI_AVCISI) },
                        onExit = onExit,
                    )
                    ArenaGameType.HIZLI_MATEMATIK -> SpeedMathArenaContent(
                        state = speedMathState,
                        onAnswer = onAnswerSpeedMath,
                        onFinish = onFinishSpeedMath,
                        onRestart = { onRestart(ArenaGameType.HIZLI_MATEMATIK) },
                        onExit = onExit,
                    )
                    ArenaGameType.HAFIZA_KARTLARI -> MemoryArenaContent(
                        state = memoryState,
                        onFlipCard = onFlipMemoryCard,
                        onFinish = onFinishMemory,
                        onRestart = { onRestart(ArenaGameType.HAFIZA_KARTLARI) },
                        onExit = onExit,
                    )
                    ArenaGameType.RENK_REFLEKSI -> ColorReflexArenaContent(
                        state = colorReflexState,
                        onPickColor = onPickReflexColor,
                        onFinish = onFinishReflex,
                        onRestart = { onRestart(ArenaGameType.RENK_REFLEKSI) },
                        onExit = onExit,
                    )
                    ArenaGameType.BILGI_YARISI -> TriviaArenaContent(
                        state = triviaState,
                        onAnswer = onAnswerTrivia,
                        onFinish = onFinishTrivia,
                        onRestart = { onRestart(ArenaGameType.BILGI_YARISI) },
                        onExit = onExit,
                    )
                    ArenaGameType.ADAM_ASMACA -> WordGuessArenaContent(
                        state = wordGuessState,
                        onGuessLetter = onGuessWordLetter,
                        onFinish = onFinishWordGuess,
                        onRestart = { onRestart(ArenaGameType.ADAM_ASMACA) },
                        onExit = onExit,
                    )
                    ArenaGameType.XOX_ARENA -> XoxArenaContent(
                        state = xoxState,
                        onCellClick = onPlayXoxCell,
                        onNextRound = onNextXoxRound,
                        onFinish = onFinishXox,
                        onRestart = { onRestart(ArenaGameType.XOX_ARENA) },
                        onExit = onExit,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.WordArenaContent(
    state: ActiveWordGameState,
    onToggleLetter: (Int) -> Unit,
    onClearWord: () -> Unit,
    onShuffleRack: () -> Unit,
    onSubmitWord: () -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = "${state.foundWords.size} geçerli Türkçe kelime bulundu",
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
                Text("Toplam Puan", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${state.score}",
                    style = MaterialTheme.typography.displaySmall,
                    color = ElectricCyanLight,
                )
            }
            OutlinedButton(onClick = onFinish, modifier = Modifier.testTag("finish_word_game_button")) {
                Text("Maçı Bitir")
            }
        }
    }

    // Current formed word display
    val currentWord = state.selectedIndices.map { state.rack[it] }.joinToString("")
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = currentWord.ifBlank { "HARFLERE DOKUNUN" },
                style = MaterialTheme.typography.headlineMedium,
                color = if (currentWord.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else ArenaAmberLight,
            )
            if (state.feedbackMessage.isNotBlank()) {
                Text(
                    text = state.feedbackMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyanLight,
                )
            }
        }
    }

    // Letter Tiles
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.rack.forEachIndexed { index, ch ->
            val selected = index in state.selectedIndices
            Surface(
                onClick = { onToggleLetter(index) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (selected) ElectricCyanLight else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("letter_tile_$index"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = ch.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    // Action Buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onClearWord,
            modifier = Modifier.height(48.dp),
        ) {
            Icon(Icons.Rounded.Backspace, contentDescription = "Temizle")
        }
        OutlinedButton(
            onClick = onShuffleRack,
            modifier = Modifier.height(48.dp),
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = "Karıştır")
        }
        Button(
            onClick = onSubmitWord,
            enabled = currentWord.length >= 3,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("submit_word_button"),
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(modifier = Modifier.size(6.dp))
            Text("Kelimeyi Onayla")
        }
    }

    if (state.hints.isNotEmpty()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = ArenaAmberLight,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Örnek ipucu harf uzunluğu: ${state.hints.first().length} harfli kelime mevcut",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // Found words list
    LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.foundWords) { (word, pts) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(word, style = MaterialTheme.typography.titleMedium)
                    Text("+$pts P", style = MaterialTheme.typography.titleMedium, color = EmeraldWin)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.NumberArenaContent(
    state: ActiveNumberGameState,
    onPickNumber: (Int) -> Unit,
    onSelectOp: (MathOp) -> Unit,
    onResetNumbers: () -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.finished) {
        MatchResultCard(
            score = state.score,
            summary = NumberDuelEngine.closenessText(state.bestValue, state.target),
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
                Text("Hedef Sayı", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${state.target}",
                    style = MaterialTheme.typography.displaySmall,
                    color = ArenaAmberLight,
                )
                Text(
                    text = NumberDuelEngine.closenessText(state.bestValue, state.target),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyanLight,
                )
            }
            OutlinedButton(onClick = onFinish, modifier = Modifier.testTag("finish_number_game_button")) {
                Text("Tamamla")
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

    // Number Tiles
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.numbers.forEachIndexed { idx, number ->
            val used = idx in state.usedIndices
            val selected = state.firstPickIndex == idx
            if (!used) {
                Surface(
                    onClick = { onPickNumber(idx) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (selected) ArenaAmberLight else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .size(width = 72.dp, height = 54.dp)
                        .testTag("number_tile_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    // Math Operators
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MathOp.entries.forEach { op ->
            val active = state.selectedOp == op
            Surface(
                onClick = { onSelectOp(op) },
                shape = RoundedCornerShape(12.dp),
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("op_${op.name}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = op.symbol,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        IconButton(
            onClick = onResetNumbers,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla")
        }
    }

    LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(state.historyLog) { step ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
internal fun MatchResultCard(
    score: Int,
    summary: String,
    syncedToServer: Boolean,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = ArenaAmberLight,
                modifier = Modifier.size(56.dp),
            )
            Text("Karşılaşma Tamamlandı!", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "$score Puan",
                style = MaterialTheme.typography.displaySmall,
                color = ElectricCyanLight,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (syncedToServer) {
                    "Skor Cloud Firestore liderlik tablosuna işlendi."
                } else {
                    "Skor yerel Room veritabanına kaydedildi."
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (syncedToServer) EmeraldWin else ArenaAmberLight,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Lobiye Dön")
                }
                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_again_button"),
                ) {
                    Text("Tekrar Oyna")
                }
            }
        }
    }
}
