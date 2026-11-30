package com.example

import com.example.data.remote.FirestorePlayerMatch
import com.example.data.remote.FirestoreUserProfile
import com.example.domain.ArenaGameType
import com.example.domain.BadgesSystem
import com.example.domain.ColorReflexEngine
import com.example.domain.MathOp
import com.example.domain.MemoryMatchEngine
import com.example.domain.NumberDuelEngine
import com.example.domain.SpeedMathEngine
import com.example.domain.TriviaEngine
import com.example.domain.TurkishWordEngine
import com.example.domain.WordGuessEngine
import com.example.domain.XoxEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExampleUnitTest {
    @Test
    fun wordEngine_validatesKnownTurkishWordFromRack() {
        val rack = listOf('K', 'A', 'L', 'E', 'M', 'S', 'T', 'R')
        val result = TurkishWordEngine.validateAndScore("KALEM", rack)
        assertTrue(result.isSuccess)
        assertTrue((result.getOrNull() ?: 0) >= 60)
    }

    @Test
    fun wordEngine_rejectsMissingLetterInRack() {
        val rack = listOf('K', 'A', 'L', 'E', 'M', 'S', 'T', 'R')
        val result = TurkishWordEngine.validateAndScore("DENİZ", rack)
        assertTrue(result.isFailure)
    }

    @Test
    fun numberEngine_generatesValidSixNumberPuzzle() {
        val puzzle = NumberDuelEngine.generatePuzzle(Random(42))
        assertEquals(6, puzzle.numbers.size)
        assertTrue(puzzle.target in 120..889)
    }

    @Test
    fun numberEngine_divisionEnforcesExactIntegers() {
        assertEquals(5, NumberDuelEngine.applyOp(25, 5, MathOp.DIV))
        assertNull(NumberDuelEngine.applyOp(7, 3, MathOp.DIV))
    }

    @Test
    fun extraGames_enginesGenerateValidPuzzlesAndOutcomes() {
        assertEquals(8, ArenaGameType.entries.size)
        assertEquals(ArenaGameType.XOX_ARENA, ArenaGameType.fromId("xox_arena"))

        val mathQ = SpeedMathEngine.generateQuestion(level = 2, random = Random(7))
        assertEquals(4, mathQ.options.size)
        assertTrue(mathQ.correctAnswer in mathQ.options)

        val deck = MemoryMatchEngine.generateDeck(Random(7))
        assertEquals(16, deck.size)
        assertEquals(8, deck.map { it.pairId }.toSet().size)

        val colorPrompt = ColorReflexEngine.nextPrompt(Random(7))
        assertTrue(colorPrompt.wordText.isNotBlank())

        val quiz = TriviaEngine.generateQuiz(8, Random(7))
        assertEquals(8, quiz.size)
        assertTrue(quiz.all { it.options.size == 4 && it.correctIndex in 0..3 })

        val guessPuzzle = WordGuessEngine.nextPuzzle(Random(7))
        assertTrue(guessPuzzle.word.length >= 4)

        val xoxBoard = listOf("X", "X", "", "", "O", "", "", "", "")
        assertEquals(2, XoxEngine.pickBotMove(xoxBoard, Random(7)))
        assertEquals("X", XoxEngine.checkOutcome(listOf("X", "X", "X", "", "O", "", "", "", "")))
        assertNotNull(XoxEngine.pickBotMove(List(9) { "" }, Random(7)))
    }

    @Test
    fun badgesSystem_unlocksDynamicBadgesFromFirestoreStats() {
        val starterBadges = BadgesSystem.evaluateBadges(profile = null, matches = emptyList(), leaderboardRank = null)
        assertEquals(8, starterBadges.size)
        assertTrue(starterBadges.none { it.unlocked })

        val profile = FirestoreUserProfile(
            userId = "u1",
            username = "ali",
            displayName = "Ali",
            eloRating = 1250L,
            totalMatches = 4L,
            wins = 3L,
            bestWinStreak = 3L,
            totalScore = 620L,
            fastestWinSec = 24L,
            avgAccuracy = 90.0,
        )
        val matches = listOf(
            FirestorePlayerMatch(gameType = "kelime_duellosu", score = 200L, won = true, durationSec = 24L, accuracy = 92L, opponentName = "Zeynep"),
            FirestorePlayerMatch(gameType = "adam_asmaca", score = 150L, won = true, durationSec = 35L, accuracy = 88L, opponentName = "Can"),
            FirestorePlayerMatch(gameType = "xox_arena", score = 190L, won = true, durationSec = 40L, accuracy = 90L, opponentName = "Ece"),
        )
        val unlockedIds = BadgesSystem.evaluateBadges(profile, matches, leaderboardRank = 2)
            .filter { it.unlocked }
            .map { it.id }
            .toSet()

        assertTrue("speedster" in unlockedIds)
        assertTrue("word_master" in unlockedIds)
        assertTrue("top_ranker" in unlockedIds)
        assertTrue("streak_master" in unlockedIds)
        assertTrue("sharpshooter" in unlockedIds)
        assertTrue("multi_champion" in unlockedIds)
        assertFalse("arena_veteran" in unlockedIds)
    }
}


