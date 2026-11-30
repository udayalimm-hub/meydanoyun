package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BadgeTier
import com.example.domain.PlayerBadge
import com.example.ui.theme.ArenaAmberLight
import com.example.ui.theme.ElectricCyanLight
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BadgesShowcaseCard(
    badges: List<PlayerBadge>,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unlocked = badges.filter { it.unlocked }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onViewAllClick)
            .testTag("badges_showcase_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = ArenaAmberLight,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Rozetlerim (${unlocked.size}/${badges.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(
                    onClick = onViewAllClick,
                    modifier = Modifier.testTag("open_badges_sheet_button"),
                ) {
                    Text("Tümünü Gör")
                }
            }

            if (unlocked.isEmpty()) {
                Text(
                    text = "Henüz rozet açılmadı. Hızlı zaferlerle 'Speedster', kelime maçlarıyla 'Word Master' veya 1200 ELO ile 'Top Ranker' rozetini kazan!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    unlocked.forEach { badge ->
                        DynamicBadgePill(badge = badge)
                    }
                }
            }
        }
    }
}

@Composable
fun DynamicBadgePill(
    badge: PlayerBadge,
    modifier: Modifier = Modifier,
) {
    val accent = badgeAccentColor(badge.tier)
    val icon = badgeIcon(badge.id)
    Surface(
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.testTag("badge_pill_${badge.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = badge.badgeTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

@Composable
fun BadgesSystemSection(
    badges: List<PlayerBadge>,
    modifier: Modifier = Modifier,
) {
    val unlockedCount = badges.count { it.unlocked }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("badges_system_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Rozet Sistemi (BadgesSystem)",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Firestore performans verilerine göre dinamik açılır",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = ArenaAmberLight.copy(alpha = 0.18f),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "$unlockedCount / ${badges.size} Açık",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ArenaAmberLight,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        badges.forEach { badge ->
            BadgeDetailCard(badge = badge)
        }
    }
}

@Composable
fun BadgeDetailCard(
    badge: PlayerBadge,
    modifier: Modifier = Modifier,
) {
    val accent = if (badge.unlocked) badgeAccentColor(badge.tier) else MaterialTheme.colorScheme.outline
    val icon = badgeIcon(badge.id)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (badge.unlocked) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = if (badge.unlocked) BorderStroke(1.dp, accent.copy(alpha = 0.5f)) else null,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("badge_card_${badge.id}"),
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
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (badge.unlocked) 0.18f else 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (badge.unlocked) icon else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = badge.badgeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (badge.unlocked) "${badge.tier.label} • Açıldı" else badge.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (badge.unlocked) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Kazanıldı",
                            tint = EmeraldWin,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Text(
                    text = badge.requirementText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                LinearProgressIndicator(
                    progress = { badge.progress.coerceIn(0f, 1f) },
                    color = if (badge.unlocked) accent else ElectricCyanLight,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )

                Text(
                    text = badge.progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesModalSheet(
    badges: List<PlayerBadge>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                val unlockedCount = badges.count { it.unlocked }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Dinamik Rozetler ($unlockedCount/${badges.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Firestore maç ve ELO performansınıza göre rozetler anlık olarak açılır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            items(badges, key = { it.id }) { badge ->
                BadgeDetailCard(badge = badge)
            }
        }
    }
}

private fun badgeAccentColor(tier: BadgeTier): Color = when (tier) {
    BadgeTier.BRONZE -> Color(0xFFCD7F32)
    BadgeTier.SILVER -> ElectricCyanLight
    BadgeTier.GOLD -> ArenaAmberLight
    BadgeTier.MYTHIC -> VioletAccent
}

private fun badgeIcon(badgeId: String): ImageVector = when (badgeId) {
    "speedster" -> Icons.Rounded.Bolt
    "word_master" -> Icons.Rounded.Spellcheck
    "top_ranker" -> Icons.Rounded.EmojiEvents
    "streak_master" -> Icons.Rounded.LocalFireDepartment
    "sharpshooter" -> Icons.Rounded.GpsFixed
    "math_ace" -> Icons.Rounded.Calculate
    "multi_champion" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.MilitaryTech
}
