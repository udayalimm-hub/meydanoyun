package com.example.domain

import com.example.data.remote.FirestorePlayerMatch
import com.example.data.remote.FirestoreUserProfile
import kotlin.math.max

enum class BadgeTier(val label: String) {
    BRONZE("Bronz"),
    SILVER("Gümüş"),
    GOLD("Altın"),
    MYTHIC("Efsane"),
}

data class PlayerBadge(
    val id: String,
    val badgeTitle: String,
    val subtitle: String,
    val requirementText: String,
    val tier: BadgeTier,
    val unlocked: Boolean,
    val progress: Float,
    val progressLabel: String,
)

object BadgesSystem {

    private val WORD_GAMES = setOf(
        ArenaGameType.KELIME_MEYDANI.id,
        ArenaGameType.ADAM_ASMACA.id,
    )

    private val MATH_GAMES = setOf(
        ArenaGameType.SAYI_AVCISI.id,
        ArenaGameType.HIZLI_MATEMATIK.id,
    )

    fun evaluateBadges(
        profile: FirestoreUserProfile?,
        matches: List<FirestorePlayerMatch>,
        leaderboardRank: Int? = null,
    ): List<PlayerBadge> {
        val totalMatches = max(profile?.totalMatches?.toInt() ?: 0, matches.size)
        val totalScore = max(profile?.totalScore ?: 0L, matches.sumOf { it.score })
        val elo = profile?.eloRating ?: 1000L
        val bestStreak = max(profile?.bestWinStreak?.toInt() ?: 0, computeMaxWinStreak(matches))
        val avgAccuracy = profile?.avgAccuracy
            ?: if (matches.isEmpty()) 0.0 else matches.map { it.accuracy.toDouble() }.average()

        val fastestFromMatches = matches.filter { it.won }.minOfOrNull { it.durationSec }
        val fastestWinSec = listOfNotNull(profile?.fastestWinSec, fastestFromMatches).minOrNull()

        val wordWins = matches.count { it.gameType in WORD_GAMES && it.won }
        val bestWordScore = matches.filter { it.gameType in WORD_GAMES }.maxOfOrNull { it.score } ?: 0L

        val mathWins = matches.count { it.gameType in MATH_GAMES && it.won }
        val bestMathScore = matches.filter { it.gameType in MATH_GAMES }.maxOfOrNull { it.score } ?: 0L

        val distinctWonGames = matches.filter { it.won }.map { it.gameType }.toSet().size

        // 1. Speedster
        val speedsterUnlocked = fastestWinSec != null && fastestWinSec <= 30L
        val speedsterProgress = when {
            speedsterUnlocked -> 1f
            fastestWinSec != null -> (30f / fastestWinSec.coerceAtLeast(30L).toFloat()).coerceIn(0.15f, 0.95f)
            else -> 0f
        }
        val speedsterLabel = fastestWinSec?.let { "En hızlı: ${it}sn / 30sn" } ?: "Henüz galibiyet yok"

        // 2. Word Master
        val wordUnlocked = wordWins >= 2 || bestWordScore >= 180L
        val wordProgress = if (wordUnlocked) {
            1f
        } else {
            max(wordWins / 2f, bestWordScore / 180f).coerceIn(0f, 0.99f)
        }
        val wordLabel = "$wordWins/2 kelime zaferi • En iyi ${bestWordScore}P"

        // 3. Top Ranker
        val topRankerUnlocked = elo >= 1200L || (leaderboardRank != null && leaderboardRank in 1..3)
        val eloProgress = ((elo - 1000L).coerceAtLeast(0L) / 200f).coerceIn(0f, 1f)
        val topRankerProgress = if (topRankerUnlocked) 1f else eloProgress
        val topRankerLabel = buildString {
            append("$elo / 1200 ELO")
            if (leaderboardRank != null) append(" • #$leaderboardRank")
        }

        // 4. Streak Master
        val streakUnlocked = bestStreak >= 3
        val streakProgress = (bestStreak / 3f).coerceIn(0f, 1f)

        // 5. Sharpshooter
        val sharpUnlocked = totalMatches >= 3 && avgAccuracy >= 85.0
        val sharpProgress = if (sharpUnlocked) {
            1f
        } else {
            val matchFactor = (totalMatches / 3f).coerceIn(0f, 1f)
            val accFactor = (avgAccuracy.toFloat() / 85f).coerceIn(0f, 1f)
            (matchFactor * 0.4f + accFactor * 0.6f).coerceIn(0f, 0.99f)
        }

        // 6. Math Ace
        val mathUnlocked = mathWins >= 2 || bestMathScore >= 160L
        val mathProgress = if (mathUnlocked) {
            1f
        } else {
            max(mathWins / 2f, bestMathScore / 160f).coerceIn(0f, 0.99f)
        }

        // 7. All-Rounder
        val multiUnlocked = distinctWonGames >= 3
        val multiProgress = (distinctWonGames / 3f).coerceIn(0f, 1f)

        // 8. Arena Veteran
        val veteranUnlocked = totalMatches >= 10 || totalScore >= 1000L
        val veteranProgress = if (veteranUnlocked) {
            1f
        } else {
            max(totalMatches / 10f, totalScore / 1000f).coerceIn(0f, 0.99f)
        }

        return listOf(
            PlayerBadge(
                id = "speedster",
                badgeTitle = "Speedster",
                subtitle = "Hız Tutkunu",
                requirementText = "30 saniye veya altında bir maç kazan",
                tier = BadgeTier.GOLD,
                unlocked = speedsterUnlocked,
                progress = speedsterProgress,
                progressLabel = speedsterLabel,
            ),
            PlayerBadge(
                id = "word_master",
                badgeTitle = "Word Master",
                subtitle = "Kelime Ustası",
                requirementText = "Kelime oyunlarında 2 galibiyet al veya 180+ puan yap",
                tier = BadgeTier.GOLD,
                unlocked = wordUnlocked,
                progress = wordProgress,
                progressLabel = wordLabel,
            ),
            PlayerBadge(
                id = "top_ranker",
                badgeTitle = "Top Ranker",
                subtitle = "Zirve Oyuncusu",
                requirementText = "1200+ ELO puana ulaş veya sıralamada ilk 3'e gir",
                tier = BadgeTier.MYTHIC,
                unlocked = topRankerUnlocked,
                progress = topRankerProgress,
                progressLabel = topRankerLabel,
            ),
            PlayerBadge(
                id = "streak_master",
                badgeTitle = "Streak Master",
                subtitle = "Yenilmez Seri",
                requirementText = "Üst üste 3 galibiyet serisi yakala",
                tier = BadgeTier.SILVER,
                unlocked = streakUnlocked,
                progress = streakProgress,
                progressLabel = "$bestStreak / 3 seri",
            ),
            PlayerBadge(
                id = "sharpshooter",
                badgeTitle = "Sharpshooter",
                subtitle = "Keskin Nişancı",
                requirementText = "En az 3 maçta %85+ ortalama isabet yakala",
                tier = BadgeTier.SILVER,
                unlocked = sharpUnlocked,
                progress = sharpProgress,
                progressLabel = "%${avgAccuracy.toInt()} isabet • $totalMatches/3 maç",
            ),
            PlayerBadge(
                id = "math_ace",
                badgeTitle = "Math Ace",
                subtitle = "Sayı Dehası",
                requirementText = "Sayı/Matematik oyunlarında 2 zafer veya 160+ puan al",
                tier = BadgeTier.SILVER,
                unlocked = mathUnlocked,
                progress = mathProgress,
                progressLabel = "$mathWins/2 zafer • En iyi ${bestMathScore}P",
            ),
            PlayerBadge(
                id = "multi_champion",
                badgeTitle = "All-Rounder",
                subtitle = "Çok Yönlü Şampiyon",
                requirementText = "3 farklı oyun türünde galibiyet kazan",
                tier = BadgeTier.BRONZE,
                unlocked = multiUnlocked,
                progress = multiProgress,
                progressLabel = "$distinctWonGames / 3 farklı oyun",
            ),
            PlayerBadge(
                id = "arena_veteran",
                badgeTitle = "Arena Veteran",
                subtitle = "Arena Emektarı",
                requirementText = "10 maç tamamla veya toplam 1000 puana ulaş",
                tier = BadgeTier.BRONZE,
                unlocked = veteranUnlocked,
                progress = veteranProgress,
                progressLabel = "$totalMatches/10 maç • ${totalScore}P",
            ),
        )
    }

    private fun computeMaxWinStreak(matches: List<FirestorePlayerMatch>): Int {
        var best = 0
        var current = 0
        matches.forEach { m ->
            if (m.won) {
                current += 1
                if (current > best) best = current
            } else {
                current = 0
            }
        }
        return best
    }
}
