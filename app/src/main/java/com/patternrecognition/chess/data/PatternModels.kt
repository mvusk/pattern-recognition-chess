package com.patternrecognition.chess.data

import android.content.Context
import com.patternrecognition.chess.engine.BoardArrow
import com.patternrecognition.chess.engine.SquareHighlight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PatternCategory(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val accentHex: Long
) {
    CHECKMATES(
        title = "Checkmate Patterns",
        shortTitle = "Mates",
        subtitle = "Every classic named mating net and box",
        accentHex = 0xFFE56B6F
    ),
    TACTICS(
        title = "Tactical Motifs",
        shortTitle = "Tactics",
        subtitle = "Forks, pins, skewers, overloading & combinational weapons",
        accentHex = 0xFFE9C46A
    ),
    ATTACKING(
        title = "Attacking & Sacrifices",
        shortTitle = "Attack",
        subtitle = "King hunts, Greek Gift, demolition & opposite castling",
        accentHex = 0xFFF4A261
    ),
    PAWN_STRUCTURES(
        title = "Pawn Structures",
        shortTitle = "Pawns",
        subtitle = "IQP, hanging pawns, chains, breaks & classic skeletons",
        accentHex = 0xFF8AB17D
    ),
    POSITIONAL(
        title = "Positional Motifs",
        shortTitle = "Positional",
        subtitle = "Outposts, color complexes, bad bishops & domination",
        accentHex = 0xFF2A9D8F
    ),
    MANOEUVRES(
        title = "Strategic Manoeuvres",
        shortTitle = "Strategy",
        subtitle = "Rerouting, rook lifts, blockade, prophylaxis & liquidation",
        accentHex = 0xFF4EA8DE
    ),
    OPENING_TRAPS(
        title = "Opening Traps",
        shortTitle = "Openings",
        subtitle = "Classic miniature traps and tactical opening motifs",
        accentHex = 0xFFC77DFF
    ),
    ENDGAME_PAWN(
        title = "King & Pawn Endgames",
        shortTitle = "K+P End",
        subtitle = "Opposition, triangulation, key squares & breakthroughs",
        accentHex = 0xFF90BE6D
    ),
    ENDGAME_ROOK(
        title = "Rook Endgames",
        shortTitle = "R End",
        subtitle = "Lucena, Philidor, Vancura, cutoffs & Tarrasch rule",
        accentHex = 0xFF577590
    ),
    ENDGAME_MINOR_QUEEN(
        title = "Minor Piece & Queen",
        shortTitle = "Q/B/N End",
        subtitle = "Fortresses, wrong rook pawn, opposite bishops & Q vs P",
        accentHex = 0xFF43AA8B
    ),
    DEFENSE(
        title = "Defense & Swindles",
        shortTitle = "Defense",
        subtitle = "Stalemate tricks, perpetuals, fortresses & luft",
        accentHex = 0xFF72EFDD
    ),
    CALCULATION(
        title = "Calculation & Practical",
        shortTitle = "Calc",
        subtitle = "CCT, quiet moves, zugzwang, counting & tempos",
        accentHex = 0xFFF9C74F
    )
}

enum class Difficulty(val label: String, val level: Int) {
    FOUNDATIONAL("Foundational", 1),
    INTERMEDIATE("Intermediate", 2),
    ADVANCED("Advanced", 3),
    MASTER("Master", 4)
}

data class ChessPattern(
    val id: String,
    val name: String,
    val category: PatternCategory,
    val difficulty: Difficulty,
    val fen: String,
    val solutionUci: String? = null,
    val solutionSan: String? = null,
    val continuation: String? = null,
    val summary: String,
    val visualCue: String,
    val execution: String,
    val highlights: List<SquareHighlight> = emptyList(),
    val arrows: List<BoardArrow> = emptyList(),
    val tags: List<String> = emptyList(),
    val flipBoard: Boolean = false
)

class PatternProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("pattern_recognition_progress", Context.MODE_PRIVATE)

    private val _masteredIds = MutableStateFlow(loadSet(KEY_MASTERED))
    val masteredIds: StateFlow<Set<String>> = _masteredIds.asStateFlow()

    private val _bookmarkedIds = MutableStateFlow(loadSet(KEY_BOOKMARKED))
    val bookmarkedIds: StateFlow<Set<String>> = _bookmarkedIds.asStateFlow()

    private val _streak = MutableStateFlow(prefs.getInt(KEY_STREAK, 0))
    val streak: StateFlow<Int> = _streak.asStateFlow()

    fun markMastered(id: String) {
        val next = _masteredIds.value + id
        _masteredIds.value = next
        prefs.edit().putStringSet(KEY_MASTERED, next).apply()
    }

    fun toggleMastered(id: String) {
        val current = _masteredIds.value
        val next = if (id in current) current - id else current + id
        _masteredIds.value = next
        prefs.edit().putStringSet(KEY_MASTERED, next).apply()
    }

    fun toggleBookmark(id: String) {
        val current = _bookmarkedIds.value
        val next = if (id in current) current - id else current + id
        _bookmarkedIds.value = next
        prefs.edit().putStringSet(KEY_BOOKMARKED, next).apply()
    }

    fun recordDrillResult(correct: Boolean) {
        val next = if (correct) _streak.value + 1 else 0
        _streak.value = next
        prefs.edit().putInt(KEY_STREAK, next).apply()
    }

    private fun loadSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    companion object {
        private const val KEY_MASTERED = "mastered_ids"
        private const val KEY_BOOKMARKED = "bookmarked_ids"
        private const val KEY_STREAK = "drill_streak"
    }
}
