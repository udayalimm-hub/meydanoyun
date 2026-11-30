package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.FriendItemDto
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.viewmodel.MeydanUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileFriendsScreen(
    uiState: MeydanUiState,
    onOpenServerAuth: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onRedeemCode: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriend: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onGoogleSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var friendUsernameInput by remember { mutableStateOf("") }
    var redeemCodeInput by remember { mutableStateOf("") }
    val isFounder = uiState.playerRole == "kurucu"

    // Combine server stats when available, otherwise compute from local Room matches
    val localMatches = uiState.recentLocalMatches
    val totalMatches = uiState.myStats?.totalMatches ?: localMatches.size
    val wins = uiState.myStats?.wins ?: localMatches.count { it.won }
    val losses = uiState.myStats?.losses ?: localMatches.count { !it.won && !it.draw }
    val draws = uiState.myStats?.draws ?: localMatches.count { it.draw }
    val elo = uiState.myStats?.eloRating ?: 1000
    val bestStreak = uiState.myStats?.bestWinStreak ?: 0
    val avgAccuracy = uiState.myStats?.avgAccuracy ?: (
        if (localMatches.isEmpty()) 0.0 else localMatches.map { it.accuracy }.average()
    )
    val fastestWin = uiState.myStats?.fastestWinSec ?: localMatches.filter { it.won }.minOfOrNull { it.durationSec }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Player Profile Header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_avatar_emblem),
                            contentDescription = stringResource(R.string.cd_player_avatar),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.myStats?.displayName
                                    ?: uiState.googleDisplayName.ifBlank { "Oyuncu" },
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "@${uiState.myStats?.username ?: uiState.googleUsername} • Seviye ${uiState.myStats?.level ?: 1}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "$elo ELO • ${tierName(elo)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyanLight,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                if (isFounder) {
                                    Surface(
                                        color = ArenaAmberLight.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = "KURUCU",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ArenaAmberLight,
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("profile_founder_badge"),
                                        )
                                    }
                                }
                            }
                            val unlockedBadges = uiState.playerBadges.filter { it.unlocked }
                            if (unlockedBadges.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    unlockedBadges.take(3).forEach { badge ->
                                        DynamicBadgePill(badge = badge)
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = onOpenServerAuth,
                            modifier = Modifier.testTag("profile_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenMatchHistory,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_match_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Son 10 Maç Geçmişi")
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = onGoogleSignOut,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("google_sign_out_button"),
                    ) {
                        Text("Çıkış Yap")
                    }
                }
            }

            // Redeem Code Section (Founder Elevation)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = ArenaAmberLight,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Redeem Code",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            if (isFounder) {
                                Surface(
                                    color = EmeraldWin.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = EmeraldWin,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Kurucu Aktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldWin,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (isFounder) {
                                "Hesabınız Kurucu yetkisine sahiptir."
                            } else {
                                "Özel yetki kodunuzu girerek hesabınızı yükseltebilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (!isFounder) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = redeemCodeInput,
                                    onValueChange = { redeemCodeInput = it },
                                    label = { Text("Redeem Code") },
                                    placeholder = { Text("Kodu girin") },
                                    singleLine = true,
                                    enabled = !uiState.redeemLoading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("redeem_code_input"),
                                )
                                Button(
                                    onClick = {
                                        val clean = redeemCodeInput.trim()
                                        if (clean.isNotEmpty()) {
                                            onRedeemCode(clean)
                                            redeemCodeInput = ""
                                        }
                                    },
                                    enabled = !uiState.redeemLoading && redeemCodeInput.isNotBlank(),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("redeem_code_submit_button"),
                                ) {
                                    if (uiState.redeemLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Text("Kodu Kullan")
                                    }
                                }
                            }
                        }

                        if (!uiState.redeemFeedback.isNullOrBlank()) {
                            Text(
                                text = uiState.redeemFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldWin,
                                modifier = Modifier.testTag("redeem_code_feedback"),
                            )
                        }
                        if (!uiState.redeemError.isNullOrBlank()) {
                            Text(
                                text = uiState.redeemError,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralLoss,
                                modifier = Modifier.testTag("redeem_code_error"),
                            )
                        }
                    }
                }
            }

            // Detailed Statistics Section with Custom Canvas Donut Chart
            item {
                Text("Detaylı İstatistikler", style = MaterialTheme.typography.titleLarge)
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            WinLossDonutChart(
                                wins = wins,
                                losses = losses,
                                draws = draws,
                                modifier = Modifier.size(104.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatLegendRow("Galibiyet", "$wins", EmeraldWin)
                                StatLegendRow("Mağlubiyet", "$losses", CoralLoss)
                                StatLegendRow("Beraberlik", "$draws", ArenaAmberLight)
                                StatLegendRow("Toplam Maç", "$totalMatches", ElectricCyanLight)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MiniMetricTile(
                                label = "En İyi Seri",
                                value = "$bestStreak",
                                modifier = Modifier.weight(1f),
                            )
                            MiniMetricTile(
                                label = "Ort. İsabet",
                                value = "%${avgAccuracy.toInt()}",
                                modifier = Modifier.weight(1f),
                            )
                            MiniMetricTile(
                                label = "En Hızlı Zafer",
                                value = fastestWin?.let { "${it}sn" } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (!uiState.statsSource.isNullOrBlank()) {
                            Text(
                                text = "Veri kaynağı: ${uiState.statsSource}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Dynamic BadgesSystem
            item {
                BadgesSystemSection(badges = uiState.playerBadges)
            }

            // Friends Section
            item {
                Text("Arkadaşlık Sistemi", style = MaterialTheme.typography.titleLarge)
            }

            if (uiState.currentUserId.isBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = ElectricCyanLight,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Arkadaş eklemek için Google hesabınızla giriş yapın.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = friendUsernameInput,
                            onValueChange = { friendUsernameInput = it },
                            label = { Text("Oyuncu kullanıcı adı") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_friend_input"),
                        )
                        FilledIconButton(
                            onClick = {
                                if (friendUsernameInput.isNotBlank()) {
                                    onSendFriendRequest(friendUsernameInput.trim())
                                    friendUsernameInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("add_friend_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = stringResource(R.string.cd_add_friend),
                            )
                        }
                    }
                }

                if (!uiState.friendActionFeedback.isNullOrBlank()) {
                    item {
                        Text(
                            text = uiState.friendActionFeedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyanLight,
                        )
                    }
                }

                if (uiState.friends.isEmpty()) {
                    item {
                        Text(
                            text = "Henüz arkadaş listeniz boş. Kullanıcı adıyla arkadaş ekleyebilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(uiState.friends, key = { it.friendshipId }) { friend ->
                        FriendRow(
                            friend = friend,
                            onAccept = { onAcceptFriend(friend.friendshipId) },
                            onRemove = { onRemoveFriend(friend.friendshipId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WinLossDonutChart(
    wins: Int,
    losses: Int,
    draws: Int,
    modifier: Modifier = Modifier,
) {
    val total = (wins + losses + draws).coerceAtLeast(1)
    val winRate = if (wins + losses + draws == 0) 0 else (wins * 100) / total
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            if (wins + losses + draws == 0) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
            } else {
                var start = -90f
                val winSweep = (wins.toFloat() / total) * 360f
                val lossSweep = (losses.toFloat() / total) * 360f
                val drawSweep = (draws.toFloat() / total) * 360f

                if (winSweep > 0f) {
                    drawArc(EmeraldWin, start, winSweep, false, style = stroke)
                    start += winSweep
                }
                if (lossSweep > 0f) {
                    drawArc(CoralLoss, start, lossSweep, false, style = stroke)
                    start += lossSweep
                }
                if (drawSweep > 0f) {
                    drawArc(ArenaAmberLight, start, drawSweep, false, style = stroke)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%$winRate",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Kazanma",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatLegendRow(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = ElectricCyanLight)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FriendRow(
    friend: FriendItemDto,
    onAccept: () -> Unit,
    onRemove: () -> Unit,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (friend.online) EmeraldWin else MaterialTheme.colorScheme.outline),
                )
                Column {
                    Text(friend.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "@${friend.username} • ${friend.eloRating} ELO" +
                            if (friend.status == "pending") " • İstek" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row {
                if (friend.incoming) {
                    IconButton(onClick = onAccept) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.cd_accept_friend),
                            tint = EmeraldWin,
                        )
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = if (friend.incoming) Icons.Rounded.Close else Icons.Rounded.DeleteOutline,
                        contentDescription = if (friend.incoming) {
                            stringResource(R.string.cd_reject_friend)
                        } else {
                            stringResource(R.string.cd_remove_friend)
                        },
                        tint = CoralLoss,
                    )
                }
            }
        }
    }
}

private fun tierName(elo: Int): String = when {
    elo >= 1600 -> "Efsane Lig"
    elo >= 1400 -> "Elmas Lig"
    elo >= 1200 -> "Altın Lig"
    elo >= 1050 -> "Gümüş Lig"
    else -> "Bronz Lig"
}
