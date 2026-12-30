package com.patternrecognition.chess.engine

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val symbol: Char, val sanLetter: String, val value: Int) {
    PAWN('p', "", 1),
    KNIGHT('n', "N", 3),
    BISHOP('b', "B", 3),
    ROOK('r', "R", 5),
    QUEEN('q', "Q", 9),
    KING('k', "K", 0);

    companion object {
        fun fromChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }
    }
}

data class Piece(val color: PieceColor, val type: PieceType) {
    fun toFenChar(): Char = if (color == PieceColor.WHITE) type.symbol.uppercaseChar() else type.symbol

    companion object {
        fun fromFenChar(c: Char): Piece? {
            val type = PieceType.fromChar(c) ?: return null
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            return Piece(color, type)
        }
    }
}

/**
 * 0-indexed square where file 0..7 = a..h and rank 0..7 = 1..8.
 */
data class Square(val file: Int, val rank: Int) {
    val isValid: Boolean get() = file in 0..7 && rank in 0..7
    val index: Int get() = rank * 8 + file

    fun toAlgebraic(): String = "${('a' + file)}${rank + 1}"

    companion object {
        fun fromAlgebraic(s: String): Square? {
            if (s.length < 2) return null
            val f = s[0].lowercaseChar() - 'a'
            val r = s[1] - '1'
            val sq = Square(f, r)
            return if (sq.isValid) sq else null
        }

        fun fromIndex(index: Int): Square = Square(index % 8, index / 8)
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null
) {
    fun toUci(): String = buildString {
        append(from.toAlgebraic())
        append(to.toAlgebraic())
        if (promotion != null) append(promotion.symbol)
    }

    companion object {
        fun fromUci(uci: String): ChessMove? {
            val trimmed = uci.trim()
            if (trimmed.length < 4) return null
            val from = Square.fromAlgebraic(trimmed.substring(0, 2)) ?: return null
            val to = Square.fromAlgebraic(trimmed.substring(2, 4)) ?: return null
            val promo = if (trimmed.length >= 5) PieceType.fromChar(trimmed[4]) else null
            return ChessMove(from, to, promo)
        }
    }
}

enum class GameStatus {
    IN_PROGRESS,
    CHECK,
    CHECKMATE,
    STALEMATE,
    INSUFFICIENT_MATERIAL
}

enum class ArrowColor {
    GOLD,       // Primary tactical/pattern arrow
    EMERALD,    // Best move / Stockfish recommendation
    CRIMSON,    // Threat / attack / checkmate arrow
    SKY         // Secondary / defensive / positional arrow
}

data class BoardArrow(
    val from: String,
    val to: String,
    val color: ArrowColor = ArrowColor.GOLD
)

enum class HighlightKind {
    KEY,        // Important pattern square (amber)
    TARGET,     // Target / mating square (crimson)
    OUTPOST,    // Outpost / positional anchor (emerald)
    WEAK        // Weak square / hole (sky/violet)
}

data class SquareHighlight(
    val square: String,
    val kind: HighlightKind = HighlightKind.KEY
)

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String = buildString {
        if (whiteKingSide) append('K')
        if (whiteQueenSide) append('Q')
        if (blackKingSide) append('k')
        if (blackQueenSide) append('q')
    }.ifEmpty { "-" }

    companion object {
        fun fromFen(s: String): CastlingRights = CastlingRights(
            whiteKingSide = 'K' in s,
            whiteQueenSide = 'Q' in s,
            blackKingSide = 'k' in s,
            blackQueenSide = 'q' in s
        )
    }
}
