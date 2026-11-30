package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.FirestoreGameRoom
import com.example.data.remote.WsConnectionState
import com.example.domain.ArenaGameType
import com.example.domain.GameCategory
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.MeydanUiState

@Composable
fun LobbyScreen(
    uiState: MeydanUiState,
    onOpenServerAuth: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onSelectCategory: (GameCategory) -> Unit,
    onStartSoloGame: (ArenaGameType) -> Unit,
    onStartOnlineMatch: (ArenaGameType) -> Unit,
    onCreateGameRoom: (ArenaGameType, String, Int) -> Unit,
    onJoinGameRoom: (FirestoreGameRoom) -> Unit,
    onLeaveGameRoom: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var showBadgesSheet by remember { mutableStateOf(false) }
    val filteredGames = remember(uiState.selectedGameCategory) {
        if (uiState.selectedGameCategory == GameCategory.ALL) {
            ArenaGameType.entries
        } else {
            ArenaGameType.entries.filter { it.category == uiState.selectedGameCategory }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Status Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MeydanOyun Lobisi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Hoş geldin, ${uiState.myStats?.displayName ?: uiState.googleDisplayName.ifBlank { "Oyuncu" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusBadge(
                            serverOnline = true,
                            wsConnected = uiState.wsState == WsConnectionState.CONNECTED,
                            onClick = onOpenServerAuth,
                        )
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("open_notifications_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.unreadNotificationCount > 0) {
                                        Badge {
                                            Text(
                                                text = if (uiState.unreadNotificationCount > 99) {
                                                    "99+"
                                                } else {
                                                    uiState.unreadNotificationCount.toString()
                                                }
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenServerAuth,
                            modifier = Modifier.testTag("open_server_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                            )
                        }
                    }
                }
            }

            // Firebase Auth Session Status Card
            item {
                FirebaseSessionCard(
                    displayName = uiState.myStats?.displayName ?: uiState.googleDisplayName,
                    email = uiState.firebaseEmail,
                    uid = uiState.currentUserId,
                    eloRating = uiState.myStats?.eloRating ?: 1000,
                    isFounder = uiState.playerRole == "kurucu",
                    onSignOut = onSignOut,
                )
            }

            // Dynamic Badges Showcase (Firestore performance badges)
            item {
                BadgesShowcaseCard(
                    badges = uiState.playerBadges,
                    onViewAllClick = { showBadgesSheet = true },
                )
            }

            // Hero Banner Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_arena_hero),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x33090D16),
                                            Color(0xE6090D16),
                                        )
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = if (uiState.systemMetrics != null) {
                                        "${uiState.systemMetrics.onlinePlayers} Çevrimiçi • Firestore + Redis"
                                    } else {
                                        "Firebase Auth & Cloud Firestore Canlı Lobi"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyanLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = "Hızlı Kelime & Sayı Düellosu",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "Açık oyunlara katıl veya yeni bir oda açarak diğer oyuncularla yarış.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1),
                            )
                        }
                    }
                }
            }

            if (!uiState.matchmakingStatus.isNullOrBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hub,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = uiState.matchmakingStatus,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }

            // Recent Matches (Last 3 completed game results from Firestore)
            item {
                RecentMatchesSection(
                    matches = uiState.recentThreeMatches,
                    loading = uiState.recentThreeMatchesLoading,
                    error = uiState.recentThreeMatchesError,
                    onOpenFullHistory = onOpenMatchHistory,
                )
            }

            // Live Active Game Rooms Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Aktif Oyunlar",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "${uiState.activeGameRooms.size} aktif oda • Anlık güncellenir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCreateRoomDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_room_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Oda Aç")
                    }
                }
            }

            if (uiState.roomsLoading) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Aktif oyun odaları yükleniyor...",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            } else if (!uiState.roomsError.isNullOrBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.roomsError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else if (uiState.activeGameRooms.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Şu anda bekleyen aktif oda bulunmuyor.",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Yeni bir oyun odası açarak diğer oyuncuların katılmasını bekleyebilir veya aşağıdan hemen pratik başlatabilirsiniz.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { showCreateRoomDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_create_room_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("İlk Odayı Oluştur")
                            }
                        }
                    }
                }
            } else {
                items(uiState.activeGameRooms, key = { it.id }) { room ->
                    ActiveGameRoomCard(
                        room = room,
                        currentUserId = uiState.currentUserId,
                        onJoin = { onJoinGameRoom(room) },
                        onLeave = { onLeaveGameRoom(room.id) },
                    )
                }
            }

            // Game Catalog Section (All 8 Games + Category Filter)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Oyun Kataloğu (${ArenaGameType.entries.size} Oyun)",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(GameCategory.entries, key = { it.name }) { category ->
                            FilterChip(
                                selected = uiState.selectedGameCategory == category,
                                onClick = { onSelectCategory(category) },
                                label = { Text(category.label) },
                                modifier = Modifier.testTag("category_chip_${category.name}"),
                            )
                        }
                    }
                }
            }

            items(filteredGames, key = { it.id }) { gameType ->
                val (icon, accent) = lobbyGameVisuals(gameType)
                GameModeCard(
                    gameType = gameType,
                    icon = icon,
                    accent = accent,
                    badgeText = gameType.badgeText,
                    onPlaySolo = { onStartSoloGame(gameType) },
                    onPlayOnline = { onStartOnlineMatch(gameType) },
                    soloTestTag = "play_${gameType.id}_solo_button",
                    onlineTestTag = "play_${gameType.id}_online_button",
                )
            }
        }
    }

    if (showCreateRoomDialog) {
        CreateRoomDialog(
            onDismiss = { showCreateRoomDialog = false },
            onCreate = { gameType, title, maxPlayers ->
                showCreateRoomDialog = false
                onCreateGameRoom(gameType, title, maxPlayers)
            },
        )
    }

    if (showBadgesSheet) {
        BadgesModalSheet(
            badges = uiState.playerBadges,
            onDismiss = { showBadgesSheet = false },
        )
    }
}

@Composable
private fun FirebaseSessionCard(
    displayName: String,
    email: String,
    uid: String,
    eloRating: Int,
    isFounder: Boolean,
    onSignOut: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmeraldWin.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldWin,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Firebase Oturumu: ${displayName.ifBlank { "Oyuncu" }}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isFounder) {
                            Surface(
                                color = ArenaAmberLight.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = "KURUCU",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaAmberLight,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            if (email.isNotBlank()) append(email) else append("UID: ${uid.take(8)}")
                            append(" • $eloRating ELO")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("lobby_sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Oturumu Kapat",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActiveGameRoomCard(
    room: FirestoreGameRoom,
    currentUserId: String,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
) {
    val arenaType = ArenaGameType.fromId(room.gameType)
    val (_, accent) = lobbyGameVisuals(arenaType)
    val gameLabel = arenaType.title
    val isParticipant = currentUserId in room.playerIds
    val isHost = currentUserId == room.hostId
    val isFull = room.playerIds.size >= room.maxPlayers
    val statusText = if (room.status == "active") "Oyunda" else "Oyuncu Bekliyor"
    val statusColor = if (room.status == "active") EmeraldWin else ArenaAmberLight

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_room_card_${room.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.roomTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$gameLabel • Kurucu: ${room.hostName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "${room.playerIds.size}/${room.maxPlayers} Oyuncu" +
                        if (room.playerNames.isNotEmpty()) " (${room.playerNames.joinToString(", ")})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onJoin,
                    enabled = isParticipant || (!isFull && room.status == "waiting"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF090D16),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("join_room_button_${room.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = when {
                            isParticipant -> "Oyuna Gir"
                            isFull -> "Oda Dolu"
                            else -> "Katıl ve Oyna"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (isParticipant) {
                    OutlinedButton(
                        onClick = onLeave,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("leave_room_button_${room.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(if (isHost) "Kapat" else "Ayrıl")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (ArenaGameType, String, Int) -> Unit,
) {
    var selectedType by remember { mutableStateOf(ArenaGameType.KELIME_MEYDANI) }
    var roomTitle by remember { mutableStateOf("Akşam Düellosu") }
    var maxPlayers by remember { mutableIntStateOf(2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Oyun Odası Aç") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = roomTitle,
                    onValueChange = { roomTitle = it.take(64) },
                    label = { Text("Oda Başlığı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_title_input"),
                )

                Text(
                    text = "Oyun Türü",
                    style = MaterialTheme.typography.labelMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ArenaGameType.entries.forEach { gameType ->
                        FilterChip(
                            selected = selectedType == gameType,
                            onClick = { selectedType = gameType },
                            label = { Text(gameType.title) },
                        )
                    }
                }

                Text(
                    text = "Kapasite",
                    style = MaterialTheme.typography.labelMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = maxPlayers == 2,
                        onClick = { maxPlayers = 2 },
                        label = { Text("2 Oyuncu") },
                    )
                    FilterChip(
                        selected = maxPlayers == 4,
                        onClick = { maxPlayers = 4 },
                        label = { Text("4 Oyuncu") },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalTitle = roomTitle.trim().ifBlank { selectedType.title }
                    onCreate(selectedType, finalTitle, maxPlayers)
                },
                modifier = Modifier.testTag("confirm_create_room_button"),
            ) {
                Text("Odayı Aç")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}

@Composable
private fun StatusBadge(
    serverOnline: Boolean,
    wsConnected: Boolean,
    onClick: () -> Unit,
) {
    val label = when {
        wsConnected -> "Canlı"
        serverOnline -> "Sunucu Açık"
        else -> "Çevrimdışı"
    }
    val tint = when {
        wsConnected -> EmeraldWin
        serverOnline -> ArenaAmberLight
        else -> CoralLoss
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.16f),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("server_status_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (serverOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                contentDescription = stringResource(R.string.cd_server_status),
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
    }
}

@Composable
private fun GameModeCard(
    gameType: ArenaGameType,
    icon: ImageVector,
    accent: Color,
    badgeText: String,
    onPlaySolo: () -> Unit,
    onPlayOnline: () -> Unit,
    soloTestTag: String,
    onlineTestTag: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gameType.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
            }

            Text(
                text = gameType.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPlaySolo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF090D16),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(soloTestTag),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Pratik Oyna", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onPlayOnline,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(onlineTestTag),
                ) {
                    Text("Rakip Bul")
                }
            }
        }
    }
}


private fun lobbyGameVisuals(gameType: ArenaGameType): Pair<ImageVector, Color> = when (gameType) {
    ArenaGameType.KELIME_MEYDANI -> Icons.Rounded.Spellcheck to ElectricCyanLight
    ArenaGameType.SAYI_AVCISI -> Icons.Rounded.Calculate to ArenaAmberLight
    ArenaGameType.HIZLI_MATEMATIK -> Icons.Rounded.Bolt to EmeraldWin
    ArenaGameType.HAFIZA_KARTLARI -> Icons.Rounded.Style to VioletAccent
    ArenaGameType.RENK_REFLEKSI -> Icons.Rounded.Psychology to CoralLoss
    ArenaGameType.BILGI_YARISI -> Icons.Rounded.AutoAwesome to ElectricCyanLight
    ArenaGameType.ADAM_ASMACA -> Icons.Rounded.QuestionAnswer to ArenaAmberLight
    ArenaGameType.XOX_ARENA -> Icons.Rounded.GridView to EmeraldWin
}
