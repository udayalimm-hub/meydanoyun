package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.FirestorePlayerMatch
import com.example.domain.ArenaGameType
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.MeydanUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MatchHistoryScreen(
    uiState: MeydanUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val playerName = uiState.myStats?.displayName
        ?: uiState.googleDisplayName.ifBlank { "Oyuncu" }
    val matches = uiState.lastTenMatches
    val winCount = matches.count { it.won }
    val bestScore = matches.maxOfOrNull { it.score } ?: 0L
    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("tr", "TR"))
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
        ) {
            // Top Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("match_history_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Son 10 Maç Geçmişi",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$playerName • Cloud Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (uiState.playerRole == "kurucu") {
                        Surface(
                            color = ArenaAmberLight.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "KURUCU",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaAmberLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("match_history_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Summary Banner
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SummaryStatColumn(
                                label = "Gösterilen Maç",
                                value = "${matches.size}/10",
                                accent = ElectricCyanLight,
                            )
                            SummaryStatColumn(
                                label = "Galibiyet",
                                value = "$winCount",
                                accent = EmeraldWin,
                            )
                            SummaryStatColumn(
                                label = "En Yüksek Skor",
                                value = "$bestScore P",
                                accent = ArenaAmberLight,
                            )
                        }
                    }
                }

                when {
                    uiState.matchHistoryLoading -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("match_history_loading"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                    Text(
                                        text = "Son 10 maç geçmişi yükleniyor...",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    !uiState.matchHistoryError.isNullOrBlank() -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("match_history_error"),
                            ) {
                                Text(
                                    text = uiState.matchHistoryError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }
                        }
                    }

                    matches.isEmpty() -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("match_history_empty"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = ElectricCyanLight,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = "Henüz tamamlanmış maçınız bulunmuyor.",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = "Lobiden bir oyuna katılıp maçı tamamladığınızda son 10 skorunuz burada listelenir.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        itemsIndexed(
                            items = matches,
                            key = { idx, match ->
                                match.id.ifBlank { "match_${idx}_${match.score}_${match.gameType}" }
                            },
                        ) { index, match ->
                            MatchHistoryCard(
                                index = index + 1,
                                match = match,
                                playerName = playerName,
                                formattedDate = match.createdAt?.toDate()?.let { dateFormatter.format(it) }
                                    ?: "Yeni kayıt",
                                modifier = Modifier.testTag("match_history_item_$index"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatColumn(
    label: String,
    value: String,
    accent: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MatchHistoryCard(
    index: Int,
    match: FirestorePlayerMatch,
    playerName: String,
    formattedDate: String,
    modifier: Modifier = Modifier,
) {
    val arenaType = ArenaGameType.fromId(match.gameType)
    val gameTitle = arenaType.title
    val (gameIcon, gameAccent) = when (arenaType) {
        ArenaGameType.KELIME_MEYDANI -> Icons.Rounded.Spellcheck to ElectricCyanLight
        ArenaGameType.SAYI_AVCISI -> Icons.Rounded.Calculate to ArenaAmberLight
        ArenaGameType.HIZLI_MATEMATIK -> Icons.Rounded.Bolt to EmeraldWin
        ArenaGameType.HAFIZA_KARTLARI -> Icons.Rounded.Style to VioletAccent
        ArenaGameType.RENK_REFLEKSI -> Icons.Rounded.Psychology to CoralLoss
        ArenaGameType.BILGI_YARISI -> Icons.Rounded.AutoAwesome to ElectricCyanLight
        ArenaGameType.ADAM_ASMACA -> Icons.Rounded.QuestionAnswer to ArenaAmberLight
        ArenaGameType.XOX_ARENA -> Icons.Rounded.GridView to EmeraldWin
    }

    val (resultText, resultColor) = when {
        match.won -> "Galibiyet" to EmeraldWin
        match.draw -> "Beraberlik" to ArenaAmberLight
        else -> "Mağlubiyet" to CoralLoss
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(gameAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = gameIcon,
                    contentDescription = null,
                    tint = gameAccent,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "#$index • $gameTitle",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "Rakip: ${match.opponentName.ifBlank { "Arena Botu" }} • ${match.durationSec} sn • %${match.accuracy} isabet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (match.won) Icons.Rounded.EmojiEvents else Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = gameAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${match.score} P",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    color = resultColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = resultColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
