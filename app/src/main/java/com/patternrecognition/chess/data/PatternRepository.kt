package com.patternrecognition.chess.data

object PatternRepository {
    val allPatterns: List<ChessPattern> = buildList {
        addAll(checkmatePatterns)
        addAll(tacticalPatterns)
        addAll(positionalPatterns)
        addAll(endgamePatterns)
        addAll(openingAndPracticalPatterns)
    }

    val totalCount: Int get() = allPatterns.size

    fun byId(id: String): ChessPattern? = allPatterns.firstOrNull { it.id == id }

    fun byCategory(category: PatternCategory): List<ChessPattern> =
        allPatterns.filter { it.category == category }

    fun countForCategory(category: PatternCategory): Int =
        allPatterns.count { it.category == category }

    fun search(
        query: String,
        category: PatternCategory? = null,
        difficulty: Difficulty? = null,
        onlyBookmarked: Boolean = false,
        bookmarkedIds: Set<String> = emptySet()
    ): List<ChessPattern> {
        val q = query.trim().lowercase()
        return allPatterns.filter { p ->
            (category == null || p.category == category) &&
                (difficulty == null || p.difficulty == difficulty) &&
                (!onlyBookmarked || p.id in bookmarkedIds) &&
                (q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.summary.lowercase().contains(q) ||
                    p.category.title.lowercase().contains(q) ||
                    p.tags.any { it.lowercase().contains(q) })
        }
    }

    fun nextPattern(currentId: String): ChessPattern {
        val idx = allPatterns.indexOfFirst { it.id == currentId }
        return if (idx == -1 || idx + 1 >= allPatterns.size) allPatterns.first() else allPatterns[idx + 1]
    }

    fun previousPattern(currentId: String): ChessPattern {
        val idx = allPatterns.indexOfFirst { it.id == currentId }
        return if (idx <= 0) allPatterns.last() else allPatterns[idx - 1]
    }
}
