package com.example.domain

import kotlin.random.Random

// 1. Speed Math Engine
data class SpeedMathQuestion(
    val prompt: String,
    val options: List<Int>,
    val correctAnswer: Int,
)

object SpeedMathEngine {
    fun generateQuestion(level: Int = 1, random: Random = Random.Default): SpeedMathQuestion {
        val opPick = random.nextInt(4)
        val a: Int
        val b: Int
        val answer: Int
        val symbol: String
        when (opPick) {
            0 -> { // Addition
                val maxVal = 25 + (level * 5).coerceAtMost(45)
                a = random.nextInt(6, maxVal)
                b = random.nextInt(5, maxVal)
                answer = a + b
                symbol = "+"
            }
            1 -> { // Subtraction
                val maxVal = 30 + (level * 5).coerceAtMost(60)
                val x = random.nextInt(12, maxVal)
                val y = random.nextInt(3, x)
                a = x
                b = y
                answer = a - b
                symbol = "−"
            }
            2 -> { // Multiplication
                a = random.nextInt(3, 14)
                b = random.nextInt(2, 12)
                answer = a * b
                symbol = "×"
            }
            else -> { // Clean division
                b = random.nextInt(2, 11)
                answer = random.nextInt(2, 16)
                a = b * answer
                symbol = "÷"
            }
        }
        val distractors = mutableSetOf<Int>()
        val offsets = listOf(-10, -4, -3, -2, -1, 1, 2, 3, 4, 10)
        var attempts = 0
        while (distractors.size < 3 && attempts < 40) {
            attempts++
            val candidate = answer + offsets.random(random)
            if (candidate != answer && candidate >= 0) {
                distractors += candidate
            }
        }
        while (distractors.size < 3) {
            distractors += answer + distractors.size + 1
        }
        val options = (distractors + answer).shuffled(random)
        return SpeedMathQuestion(
            prompt = "$a $symbol $b = ?",
            options = options,
            correctAnswer = answer,
        )
    }
}

// 2. Memory Match Engine (4x4 = 16 cards, 8 pairs)
data class MemoryCard(
    val index: Int,
    val pairId: Int,
    val label: String,
    val matched: Boolean = false,
)

object MemoryMatchEngine {
    private val pairLabels = listOf(
        "Güneş",
        "Yıldız",
        "Kalkan",
        "Elmas",
        "Kartal",
        "Roket",
        "Pusula",
        "Zafer",
    )

    fun generateDeck(random: Random = Random.Default): List<MemoryCard> {
        val rawPairs = pairLabels.flatMapIndexed { pairId, label ->
            listOf(pairId to label, pairId to label)
        }.shuffled(random)
        return rawPairs.mapIndexed { idx, (pairId, label) ->
            MemoryCard(index = idx, pairId = pairId, label = label)
        }
    }
}

// 3. Stroop Color Reflex Engine
enum class ArenaColorOption(val label: String, val hexColor: Long) {
    RED("KIRMIZI", 0xFFF43F5EL),
    BLUE("MAVİ", 0xFF38BDF8L),
    GREEN("YEŞİL", 0xFF10B981L),
    AMBER("SARI", 0xFFFBBF24L),
}

data class ColorPrompt(
    val wordText: String,
    val inkColor: ArenaColorOption,
)

object ColorReflexEngine {
    fun nextPrompt(random: Random = Random.Default): ColorPrompt {
        val colors = ArenaColorOption.entries
        val ink = colors.random(random)
        val word = if (random.nextFloat() < 0.8f) {
            colors.filter { it != ink }.random(random)
        } else {
            ink
        }
        return ColorPrompt(wordText = word.label, inkColor = ink)
    }
}

// 4. Turkish General Knowledge Trivia Engine
data class TriviaQuestion(
    val category: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
)

object TriviaEngine {
    private val bank: List<TriviaQuestion> = listOf(
        TriviaQuestion("Coğrafya", "Türkiye'nin yüzölçümü bakımından en büyük gölü hangisidir?", listOf("Tuz Gölü", "Van Gölü", "Beyşehir Gölü", "Eğirdir Gölü"), 1),
        TriviaQuestion("Bilim", "Güneş sistemindeki en büyük gezegen hangisidir?", listOf("Satürn", "Neptün", "Jüpiter", "Uranüs"), 2),
        TriviaQuestion("Tarih", "İstanbul hangi yılda fethedilmiştir?", listOf("1444", "1453", "1461", "1517"), 1),
        TriviaQuestion("Teknoloji", "HTTP durum kodlarından hangisi 'Bulunamadı' anlamına gelir?", listOf("200", "301", "404", "500"), 2),
        TriviaQuestion("Bilim", "Suyun kimyasal formülü aşağıdakilerden hangisidir?", listOf("CO2", "H2O", "NaCl", "O2"), 1),
        TriviaQuestion("Edebiyat", "'Çalıkuşu' romanının yazarı kimdir?", listOf("Reşat Nuri Güntekin", "Yaşar Kemal", "Halide Edib Adıvar", "Orhan Pamuk"), 0),
        TriviaQuestion("Spor", "Bir basketbol takımında sahada aynı anda kaç oyuncu bulunur?", listOf("4", "5", "6", "7"), 1),
        TriviaQuestion("Coğrafya", "Dünyanın en uzun nehri olarak bilinen nehir hangisidir?", listOf("Amazon", "Nil", "Tuna", "Fırat"), 1),
        TriviaQuestion("Bilim", "Işık hızı yaklaşık olarak saniyede kaç kilometredir?", listOf("30.000 km", "150.000 km", "300.000 km", "1.000.000 km"), 2),
        TriviaQuestion("Tarih", "Cumhuriyet hangi tarihte ilan edilmiştir?", listOf("19 Mayıs 1919", "23 Nisan 1920", "30 Ağustos 1922", "29 Ekim 1923"), 3),
        TriviaQuestion("Müzik", "Klasik gitarda kaç adet tel bulunur?", listOf("4", "5", "6", "8"), 2),
        TriviaQuestion("Teknoloji", "1 Kilobayt ikili (binary) sistemde kaç bayta eşittir?", listOf("512", "1000", "1024", "2048"), 2),
        TriviaQuestion("Coğrafya", "Türkiye'nin en yüksek dağı hangisidir?", listOf("Erciyes", "Uludağ", "Kaçkar", "Ağrı Dağı"), 3),
        TriviaQuestion("Bilim", "İnsan vücudundaki en büyük iç organ hangisidir?", listOf("Mide", "Karaciğer", "Kalp", "Böbrek"), 1),
        TriviaQuestion("Spor", "Modern Olimpiyat Oyunları ilk kez hangi şehirde düzenlenmiştir?", listOf("Atina", "Roma", "Paris", "Londra"), 0),
        TriviaQuestion("Edebiyat", "İstiklal Marşı'mızın şairi kimdir?", listOf("Namık Kemal", "Ziya Gökalp", "Mehmet Akif Ersoy", "Yahya Kemal"), 2),
        TriviaQuestion("Bilim", "Periyodik tabloda 'Fe' simgesi hangi elementi temsil eder?", listOf("Flor", "Demir", "Fosfor", "Kurşun"), 1),
        TriviaQuestion("Coğrafya", "Japonya'nın başkenti neresidir?", listOf("Osaka", "Kyoto", "Tokyo", "Seul"), 2),
        TriviaQuestion("Matematik", "İç açıları toplamı 180 derece olan çokgen hangisidir?", listOf("Üçgen", "Kare", "Beşgen", "Altıgen"), 0),
        TriviaQuestion("Sanat", "Mona Lisa tablosu hangi ressama aittir?", listOf("Michelangelo", "Leonardo da Vinci", "Raphael", "Van Gogh"), 1),
    )

    fun generateQuiz(count: Int = 8, random: Random = Random.Default): List<TriviaQuestion> =
        bank.shuffled(random).take(count)
}

// 5. Turkish Word Guess (Adam Asmaca) Engine
data class WordGuessPuzzle(
    val word: String,
    val categoryHint: String,
)

object WordGuessEngine {
    val turkishAlphabet: List<Char> = listOf(
        'A', 'B', 'C', 'Ç', 'D', 'E', 'F', 'G', 'Ğ', 'H',
        'I', 'İ', 'J', 'K', 'L', 'M', 'N', 'O', 'Ö', 'P',
        'R', 'S', 'Ş', 'T', 'U', 'Ü', 'V', 'Y', 'Z',
    )

    private val puzzles = listOf(
        WordGuessPuzzle("KAPADOKYA", "Turizm & Doğa"),
        WordGuessPuzzle("GALAKSİ", "Uzay & Bilim"),
        WordGuessPuzzle("PUSULA", "Denizcilik"),
        WordGuessPuzzle("KEMAN", "Müzik Aleti"),
        WordGuessPuzzle("ŞAMPİYON", "Spor"),
        WordGuessPuzzle("ALGORİTMA", "Yazılım & Teknoloji"),
        WordGuessPuzzle("ZEKA", "Zihin"),
        WordGuessPuzzle("FIRTINA", "Hava Durumu"),
        WordGuessPuzzle("ZÜMRÜT", "Değerli Taş"),
        WordGuessPuzzle("SATRANÇ", "Zeka Oyunu"),
        WordGuessPuzzle("BULUT", "Doğa & Teknoloji"),
        WordGuessPuzzle("MEYDAN", "Şehir & Arena"),
        WordGuessPuzzle("GÜNEŞ", "Astronomi"),
        WordGuessPuzzle("KARTAL", "Hayvanlar Alemi"),
        WordGuessPuzzle("TEKNOLOJİ", "Bilim"),
        WordGuessPuzzle("TARİH", "Bilim Dalı"),
        WordGuessPuzzle("OKYANUS", "Coğrafya"),
        WordGuessPuzzle("Kütüphane".uppercase(java.util.Locale("tr", "TR")), "Eğitim & Kültür"),
    )

    fun nextPuzzle(random: Random = Random.Default): WordGuessPuzzle = puzzles.random(random)
}

// 6. XOX (Tic-Tac-Toe) Smart Bot Engine
object XoxEngine {
    private val winLines = listOf(
        listOf(0, 1, 2),
        listOf(3, 4, 5),
        listOf(6, 7, 8),
        listOf(0, 3, 6),
        listOf(1, 4, 7),
        listOf(2, 5, 8),
        listOf(0, 4, 8),
        listOf(2, 4, 6),
    )

    fun checkOutcome(board: List<String>): String? {
        for (line in winLines) {
            val a = board[line[0]]
            val b = board[line[1]]
            val c = board[line[2]]
            if (a.isNotEmpty() && a == b && b == c) return a
        }
        return if (board.none { it.isEmpty() }) "DRAW" else null
    }

    fun pickBotMove(board: List<String>, random: Random = Random.Default): Int? {
        val empty = board.indices.filter { board[it].isEmpty() }
        if (empty.isEmpty()) return null

        // 1. Win if possible
        for (idx in empty) {
            val copy = board.toMutableList().apply { this[idx] = "O" }
            if (checkOutcome(copy) == "O") return idx
        }
        // 2. Block player win
        for (idx in empty) {
            val copy = board.toMutableList().apply { this[idx] = "X" }
            if (checkOutcome(copy) == "X") return idx
        }
        // 3. Center or strategic corner (with slight unpredictability)
        if (board[4].isEmpty() && random.nextFloat() < 0.8f) return 4
        val corners = listOf(0, 2, 6, 8).filter { board[it].isEmpty() }
        if (corners.isNotEmpty() && random.nextFloat() < 0.75f) return corners.random(random)
        return empty.random(random)
    }
}
