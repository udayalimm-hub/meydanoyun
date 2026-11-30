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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.FirestoreDirectoryEntry
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.viewmodel.FriendUiItem
import com.example.ui.viewmodel.MeydanUiState

@Composable
fun FriendsScreen(
    uiState: MeydanUiState,
    onSearchByEmail: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSendFriendRequest: (FirestoreDirectoryEntry) -> Unit,
    onAcceptFriendRequest: (String) -> Unit,
    onRemoveOrDeclineFriend: (String) -> Unit,
    onOpenNotifications: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var emailInput by remember { mutableStateOf(uiState.friendSearchQuery) }
    var onlineOnlyFilter by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val incomingRequests = remember(uiState.friendships) {
        uiState.friendships.filter { it.status == "pending" && it.incoming }
    }
    val outgoingRequests = remember(uiState.friendships) {
        uiState.friendships.filter { it.status == "pending" && !it.incoming }
    }
    val acceptedFriends = remember(uiState.friendships) {
        uiState.friendships.filter { it.status == "accepted" }
    }
    val onlineCount = remember(acceptedFriends) {
        acceptedFriends.count { it.online }
    }
    val displayedFriends = remember(acceptedFriends, onlineOnlyFilter) {
        val sorted = acceptedFriends.sortedWith(
            compareByDescending<FriendUiItem> { it.online }.thenByDescending { it.friendElo }
        )
        if (onlineOnlyFilter) sorted.filter { it.online } else sorted
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Arkadaşlar",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "E-posta ile oyuncu ara, istek gönder ve çevrimiçi durumu gör",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            color = EmeraldWin.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "$onlineCount Çevrimiçi • ${acceptedFriends.size} Arkadaş",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("friends_open_notifications_button"),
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
                    }
                }
            }

            // Email Search Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "E-posta ile Oyuncu Ara",
                            style = MaterialTheme.typography.titleMedium,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("Oyuncu e-posta adresi") },
                                placeholder = { Text("oyuncu@gmail.com") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null,
                                    )
                                },
                                trailingIcon = {
                                    if (emailInput.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                emailInput = ""
                                                onClearSearch()
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Aramayı temizle",
                                            )
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Search,
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onSearchByEmail(emailInput)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("friends_email_search_input"),
                            )

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSearchByEmail(emailInput)
                                },
                                enabled = !uiState.friendSearchLoading && emailInput.isNotBlank(),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("friends_email_search_button"),
                            ) {
                                if (uiState.friendSearchLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Ara",
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Ara")
                                }
                            }
                        }

                        if (!uiState.friendSearchError.isNullOrBlank()) {
                            Text(
                                text = uiState.friendSearchError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else if (uiState.friendSearchAttempted && !uiState.friendSearchLoading) {
                            val found = uiState.friendSearchResult
                            if (found == null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Bu e-posta adresiyle kayıtlı oyuncu bulunamadı.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            } else {
                                val existingRelation = uiState.friendships.firstOrNull {
                                    it.friendUserId == found.userId
                                }
                                SearchResultPlayerCard(
                                    player = found,
                                    isSelf = found.userId == uiState.currentUserId,
                                    existingRelation = existingRelation,
                                    onSendRequest = { onSendFriendRequest(found) },
                                    onAcceptRequest = {
                                        existingRelation?.let { onAcceptFriendRequest(it.friendshipId) }
                                    },
                                )
                            }
                        }

                        if (!uiState.friendActionFeedback.isNullOrBlank()) {
                            Text(
                                text = uiState.friendActionFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyanLight,
                            )
                        }
                    }
                }
            }

            // Incoming Friend Requests
            if (incomingRequests.isNotEmpty()) {
                item {
                    Text(
                        text = "Gelen İstekler (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                items(incomingRequests, key = { "in_${it.friendshipId}" }) { req ->
                    FriendRequestRow(
                        item = req,
                        onAccept = { onAcceptFriendRequest(req.friendshipId) },
                        onDeclineOrCancel = { onRemoveOrDeclineFriend(req.friendshipId) },
                    )
                }
            }

            // Outgoing Pending Requests
            if (outgoingRequests.isNotEmpty()) {
                item {
                    Text(
                        text = "Gönderilen İstekler (${outgoingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(outgoingRequests, key = { "out_${it.friendshipId}" }) { req ->
                    FriendRequestRow(
                        item = req,
                        onAccept = {},
                        onDeclineOrCancel = { onRemoveOrDeclineFriend(req.friendshipId) },
                    )
                }
            }

            // Current Friends List Header & Filter
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Mevcut Arkadaşlar",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !onlineOnlyFilter,
                            onClick = { onlineOnlyFilter = false },
                            label = { Text("Tümü (${acceptedFriends.size})") },
                            modifier = Modifier.testTag("friends_filter_all"),
                        )
                        FilterChip(
                            selected = onlineOnlyFilter,
                            onClick = { onlineOnlyFilter = true },
                            label = { Text("Çevrimiçi ($onlineCount)") },
                            modifier = Modifier.testTag("friends_filter_online"),
                        )
                    }
                }
            }

            if (uiState.friendsLoading) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text("Arkadaş listesi yükleniyor...")
                        }
                    }
                }
            } else if (!uiState.friendsError.isNullOrBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.friendsError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else if (displayedFriends.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = ElectricCyanLight,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = if (onlineOnlyFilter) {
                                    "Şu anda çevrimiçi olan arkadaşınız yok."
                                } else {
                                    "Henüz arkadaş listeniz boş. Yukarıdan arkadaşınızın e-posta adresini aratarak istek gönderebilirsiniz."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(displayedFriends, key = { it.friendshipId }) { friend ->
                    AcceptedFriendCard(
                        friend = friend,
                        onRemove = { onRemoveOrDeclineFriend(friend.friendshipId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultPlayerCard(
    player: FirestoreDirectoryEntry,
    isSelf: Boolean,
    existingRelation: FriendUiItem?,
    onSendRequest: () -> Unit,
    onAcceptRequest: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_result_player_card"),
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
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (player.online) EmeraldWin else MaterialTheme.colorScheme.outline),
                )
                Column {
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${player.email} • ${player.eloRating} ELO",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

            when {
                isSelf -> {
                    Text(
                        text = "Siz",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                existingRelation?.status == "accepted" -> {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Arkadaş",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldWin,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                existingRelation?.incoming == true -> {
                    Button(
                        onClick = onAcceptRequest,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Kabul Et")
                    }
                }
                existingRelation?.status == "pending" -> {
                    Surface(
                        color = ArenaAmberLight.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Beklemede",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArenaAmberLight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onSendRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyanLight,
                            contentColor = Color(0xFF090D16),
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("send_friend_request_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("İstek Gönder", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendRequestRow(
    item: FriendUiItem,
    onAccept: () -> Unit,
    onDeclineOrCancel: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_request_card_${item.friendshipId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.friendName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.friendEmail} • ${item.friendElo} ELO",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (item.incoming) {
                    IconButton(
                        onClick = onAccept,
                        modifier = Modifier.testTag("accept_friend_button_${item.friendshipId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.cd_accept_friend),
                            tint = EmeraldWin,
                        )
                    }
                    IconButton(
                        onClick = onDeclineOrCancel,
                        modifier = Modifier.testTag("reject_friend_button_${item.friendshipId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_reject_friend),
                            tint = CoralLoss,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onDeclineOrCancel,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("İptal")
                    }
                }
            }
        }
    }
}

@Composable
private fun AcceptedFriendCard(
    friend: FriendUiItem,
    onRemove: () -> Unit,
) {
    val statusLabel = if (friend.online) "Çevrimiçi" else "Çevrimdışı"
    val statusColor = if (friend.online) EmeraldWin else MaterialTheme.colorScheme.outline

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accepted_friend_card_${friend.friendshipId}"),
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
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = friend.friendName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            color = statusColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "${friend.friendEmail} • ${friend.friendElo} ELO",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_friend_button_${friend.friendshipId}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_friend),
                    tint = CoralLoss,
                )
            }
        }
    }
}
