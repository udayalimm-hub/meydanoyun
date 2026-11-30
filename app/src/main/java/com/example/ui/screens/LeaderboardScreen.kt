package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.remote.LeaderboardEntryDto
import com.example.domain.ArenaGameType
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.viewmodel.LeaderboardTab
import com.example.ui.viewmodel.MeydanUiState

@Composable
fun LeaderboardScreen(
    uiState: MeydanUiState,
    onSelectTab: (LeaderboardTab) -> Unit,
    onRefresh: () -> Unit,
    onOpenServerAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Skor Tablosu", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Cloud Firestore gerçek zamanlı sıralama",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyanLight,
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_leaderboard_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.leaderboardTab == LeaderboardTab.ELO,
                        onClick = { onSelectTab(LeaderboardTab.ELO) },
                        label = { Text("Genel ELO") },
                        modifier = Modifier.testTag("tab_lb_elo"),
                    )
                    FilterChip(
                        selected = uiState.leaderboardTab == LeaderboardTab.WEEKLY,
                        onClick = { onSelectTab(LeaderboardTab.WEEKLY) },
                        label = { Text("Haftalık Puan") },
                        modifier = Modifier.testTag("tab_lb_weekly"),
                    )
                    FilterChip(
                        selected = uiState.leaderboardTab == LeaderboardTab.LOCAL,
                        onClick = { onSelectTab(LeaderboardTab.LOCAL) },
                        label = { Text("Yerel Skorlarım") },
                        modifier = Modifier.testTag("tab_lb_local"),
                    )
                }
            }

            if (uiState.leaderboardTab == LeaderboardTab.LOCAL) {
                if (uiState.localTopScores.isEmpty()) {
                    item {
                        EmptyLeaderboardCard(
                            message = "Henüz yerel oyun skorunuz yok. Lobiden bir oyun başlatıp rekorunuzu kırın!",
                            showConnectButton = false,
                            onConnectClick = onOpenServerAuth,
                        )
                    }
                } else {
                    itemsIndexed(uiState.localTopScores) { index, match ->
                        val title = if (match.gameType == ArenaGameType.SAYI_AVCISI.id) {
                            "Sayı Avcısı"
                        } else {
                            "Kelime Meydanı"
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    RankBadge(rank = index + 1)
                                    Column {
                                        Text(title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${match.durationSec} sn • %${match.accuracy} isabet",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    text = "${match.score} P",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArenaAmberLight,
                                )
                            }
                        }
                    }
                }
            } else {
                if (uiState.leaderboardLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (uiState.remoteLeaderboard.isEmpty()) {
                    item {
                        EmptyLeaderboardCard(
                            message = if (uiState.serverOnline) {
                                "Liderlik tablosunda henüz kayıtlı oyuncu yok."
                            } else {
                                "Küresel skor tablosunu görmek için sunucuya bağlanın."
                            },
                            showConnectButton = !uiState.serverOnline,
                            onConnectClick = onOpenServerAuth,
                        )
                    }
                } else {
                    if (uiState.remoteLeaderboard.size >= 3) {
                        item {
                            PodiumRow(topThree = uiState.remoteLeaderboard.take(3))
                        }
                    }
                    itemsIndexed(uiState.remoteLeaderboard) { _, entry ->
                        RemoteLeaderboardRow(
                            entry = entry,
                            unitLabel = if (uiState.leaderboardTab == LeaderboardTab.WEEKLY) "P" else "ELO",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumRow(topThree: List<LeaderboardEntryDto>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        PodiumSlot(
            entry = topThree[1],
            medalColor = Color(0xFF94A3B8),
            heightDp = 122,
            modifier = Modifier.weight(1f),
        )
        PodiumSlot(
            entry = topThree[0],
            medalColor = ArenaAmberLight,
            heightDp = 148,
            modifier = Modifier.weight(1f),
        )
        PodiumSlot(
            entry = topThree[2],
            medalColor = Color(0xFFD97706),
            heightDp = 112,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PodiumSlot(
    entry: LeaderboardEntryDto,
    medalColor: Color,
    heightDp: Int,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.height(heightDp.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = medalColor,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "#${entry.rank}",
                style = MaterialTheme.typography.labelSmall,
                color = medalColor,
            )
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${entry.score}",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyanLight,
            )
        }
    }
}

@Composable
private fun RemoteLeaderboardRow(
    entry: LeaderboardEntryDto,
    unitLabel: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RankBadge(rank = entry.rank)
                Column {
                    Text(entry.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "@${entry.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "${entry.score} $unitLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyanLight,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val bg = when (rank) {
        1 -> ArenaAmberLight
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = if (rank <= 3) Color(0xFF090D16) else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$rank",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = fg,
        )
    }
}

@Composable
private fun EmptyLeaderboardCard(
    message: String,
    showConnectButton: Boolean,
    onConnectClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Leaderboard,
                contentDescription = null,
                tint = ElectricCyanLight,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (showConnectButton) {
                Button(onClick = onConnectClick) {
                    Text("Sunucuya Bağlan")
                }
            }
        }
    }
}
