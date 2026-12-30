package com.patternrecognition.chess.engine

import kotlin.math.abs

class ChessBoard private constructor(
    private val squares: Array<Piece?>,
    val sideToMove: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantSquare: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int
) {
    fun pieceAt(square: Square): Piece? = if (square.isValid) squares[square.index] else null
    fun pieceAt(file: Int, rank: Int): Piece? = if (file in 0..7 && rank in 0..7) squares[rank * 8 + file] else null
    fun pieceAt(algebraic: String): Piece? = Square.fromAlgebraic(algebraic)?.let { pieceAt(it) }

    fun findKing(color: PieceColor): Square? {
        for (i in 0 until 64) {
            val p = squares[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun isSquareAttacked(target: Square, byColor: PieceColor): Boolean {
        // Pawn attacks
        val pawnRank = target.rank + if (byColor == PieceColor.WHITE) -1 else 1
        if (pawnRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val f = target.file + df
                if (f in 0..7) {
                    val p = pieceAt(f, pawnRank)
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for ((df, dr) in KNIGHT_OFFSETS) {
            val p = pieceAt(target.file + df, target.rank + dr)
            if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
        }

        // King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val p = pieceAt(target.file + df, target.rank + dr)
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for ((df, dr) in ROOK_DIRS) {
            var f = target.file + df
            var r = target.rank + dr
            while (f in 0..7 && r in 0..7) {
                val p = pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                f += df
                r += dr
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for ((df, dr) in BISHOP_DIRS) {
            var f = target.file + df
            var r = target.rank + dr
            while (f in 0..7 && r in 0..7) {
                val p = pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                f += df
                r += dr
            }
        }

        return false
    }

    fun isInCheck(color: PieceColor = sideToMove): Boolean {
        val kingSq = findKing(color) ?: return false
        return isSquareAttacked(kingSq, color.opposite())
    }

    fun generateLegalMoves(): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves()
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(move)
            !next.isInCheck(sideToMove)
        }
    }

    fun legalMovesFrom(square: Square): List<ChessMove> =
        generateLegalMoves().filter { it.from == square }

    fun isLegalMove(move: ChessMove): Boolean {
        return generateLegalMoves().any {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        }
    }

    fun makeMove(move: ChessMove): ChessBoard? {
        val legal = generateLegalMoves().firstOrNull {
            it.from == move.from && it.to == move.to &&
                (it.promotion == move.promotion || (move.promotion == null && it.promotion == PieceType.QUEEN))
        } ?: return null
        return applyMoveUnchecked(legal)
    }

    private fun generatePseudoLegalMoves(): List<ChessMove> {
        val moves = ArrayList<ChessMove>(48)
        for (i in 0 until 64) {
            val piece = squares[i] ?: continue
            if (piece.color != sideToMove) continue
            val from = Square.fromIndex(i)
            when (piece.type) {
                PieceType.PAWN -> addPawnMoves(from, piece.color, moves)
                PieceType.KNIGHT -> addKnightMoves(from, piece.color, moves)
                PieceType.BISHOP -> addSliderMoves(from, piece.color, BISHOP_DIRS, moves)
                PieceType.ROOK -> addSliderMoves(from, piece.color, ROOK_DIRS, moves)
                PieceType.QUEEN -> {
                    addSliderMoves(from, piece.color, ROOK_DIRS, moves)
                    addSliderMoves(from, piece.color, BISHOP_DIRS, moves)
                }
                PieceType.KING -> addKingMoves(from, piece.color, moves)
            }
        }
        return moves
    }

    private fun addPawnMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promoRank = if (color == PieceColor.WHITE) 7 else 0

        val oneRank = from.rank + dir
        if (oneRank in 0..7 && pieceAt(from.file, oneRank) == null) {
            val to = Square(from.file, oneRank)
            if (oneRank == promoRank) {
                addPromotions(from, to, out)
            } else {
                out.add(ChessMove(from, to))
                val twoRank = from.rank + 2 * dir
                if (from.rank == startRank && pieceAt(from.file, twoRank) == null) {
                    out.add(ChessMove(from, Square(from.file, twoRank)))
                }
            }
        }

        // Captures & en passant
        for (df in intArrayOf(-1, 1)) {
            val f = from.file + df
            if (f !in 0..7 || oneRank !in 0..7) continue
            val to = Square(f, oneRank)
            val target = pieceAt(to)
            if (target != null && target.color != color) {
                if (oneRank == promoRank) addPromotions(from, to, out)
                else out.add(ChessMove(from, to))
            } else if (enPassantSquare == to) {
                out.add(ChessMove(from, to))
            }
        }
    }

    private fun addPromotions(from: Square, to: Square, out: MutableList<ChessMove>) {
        out.add(ChessMove(from, to, PieceType.QUEEN))
        out.add(ChessMove(from, to, PieceType.ROOK))
        out.add(ChessMove(from, to, PieceType.BISHOP))
        out.add(ChessMove(from, to, PieceType.KNIGHT))
    }

    private fun addKnightMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        for ((df, dr) in KNIGHT_OFFSETS) {
            val to = Square(from.file + df, from.rank + dr)
            if (!to.isValid) continue
            val target = pieceAt(to)
            if (target == null || target.color != color) {
                out.add(ChessMove(from, to))
            }
        }
    }

    private fun addSliderMoves(
        from: Square,
        color: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        for ((df, dr) in dirs) {
            var f = from.file + df
            var r = from.rank + dr
            while (f in 0..7 && r in 0..7) {
                val to = Square(f, r)
                val target = pieceAt(to)
                if (target == null) {
                    out.add(ChessMove(from, to))
                } else {
                    if (target.color != color) out.add(ChessMove(from, to))
                    break
                }
                f += df
                r += dr
            }
        }
    }

    private fun addKingMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val to = Square(from.file + df, from.rank + dr)
                if (!to.isValid) continue
                val target = pieceAt(to)
                if (target == null || target.color != color) {
                    out.add(ChessMove(from, to))
                }
            }
        }

        // Castling
        val enemy = color.opposite()
        val homeRank = if (color == PieceColor.WHITE) 0 else 7
        if (from.file == 4 && from.rank == homeRank && !isSquareAttacked(from, enemy)) {
            val canKingSide = if (color == PieceColor.WHITE) castlingRights.whiteKingSide else castlingRights.blackKingSide
            if (canKingSide &&
                pieceAt(5, homeRank) == null &&
                pieceAt(6, homeRank) == null &&
                pieceAt(7, homeRank) == Piece(color, PieceType.ROOK) &&
                !isSquareAttacked(Square(5, homeRank), enemy) &&
                !isSquareAttacked(Square(6, homeRank), enemy)
            ) {
                out.add(ChessMove(from, Square(6, homeRank)))
            }

            val canQueenSide = if (color == PieceColor.WHITE) castlingRights.whiteQueenSide else castlingRights.blackQueenSide
            if (canQueenSide &&
                pieceAt(3, homeRank) == null &&
                pieceAt(2, homeRank) == null &&
                pieceAt(1, homeRank) == null &&
                pieceAt(0, homeRank) == Piece(color, PieceType.ROOK) &&
                !isSquareAttacked(Square(3, homeRank), enemy) &&
                !isSquareAttacked(Square(2, homeRank), enemy)
            ) {
                out.add(ChessMove(from, Square(2, homeRank)))
            }
        }
    }

    private fun applyMoveUnchecked(move: ChessMove): ChessBoard {
        val next = squares.copyOf()
        val moving = next[move.from.index] ?: return this
        val captured = next[move.to.index]

        next[move.from.index] = null

        var newEnPassant: Square? = null
        var isEnPassantCapture = false

        if (moving.type == PieceType.PAWN) {
            // Double push sets en passant square
            if (abs(move.to.rank - move.from.rank) == 2) {
                val epRank = (move.from.rank + move.to.rank) / 2
                newEnPassant = Square(move.from.file, epRank)
            }
            // En passant capture
            if (move.to == enPassantSquare && captured == null) {
                isEnPassantCapture = true
                val capturedRank = if (moving.color == PieceColor.WHITE) move.to.rank - 1 else move.to.rank + 1
                next[Square(move.to.file, capturedRank).index] = null
            }
        }

        // Move or promote piece
        next[move.to.index] = if (move.promotion != null) {
            Piece(moving.color, move.promotion)
        } else {
            moving
        }

        // Castling rook move
        if (moving.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
            val rank = move.from.rank
            if (move.to.file == 6) {
                next[Square(5, rank).index] = next[Square(7, rank).index]
                next[Square(7, rank).index] = null
            } else if (move.to.file == 2) {
                next[Square(3, rank).index] = next[Square(0, rank).index]
                next[Square(0, rank).index] = null
            }
        }

        // Update castling rights
        var wk = castlingRights.whiteKingSide
        var wq = castlingRights.whiteQueenSide
        var bk = castlingRights.blackKingSide
        var bq = castlingRights.blackQueenSide

        if (moving.type == PieceType.KING) {
            if (moving.color == PieceColor.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) wq = false
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) wk = false
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) bq = false
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) bk = false

        val resetHalfMove = moving.type == PieceType.PAWN || captured != null || isEnPassantCapture
        val nextHalf = if (resetHalfMove) 0 else halfMoveClock + 1
        val nextFull = if (sideToMove == PieceColor.BLACK) fullMoveNumber + 1 else fullMoveNumber

        return ChessBoard(
            squares = next,
            sideToMove = sideToMove.opposite(),
            castlingRights = CastlingRights(wk, wq, bk, bq),
            enPassantSquare = newEnPassant,
            halfMoveClock = nextHalf,
            fullMoveNumber = nextFull
        )
    }

    fun getStatus(): GameStatus {
        val legal = generateLegalMoves()
        val inCheck = isInCheck(sideToMove)
        if (legal.isEmpty()) {
            return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (isInsufficientMaterial()) return GameStatus.INSUFFICIENT_MATERIAL
        return if (inCheck) GameStatus.CHECK else GameStatus.IN_PROGRESS
    }

    private fun isInsufficientMaterial(): Boolean {
        val pieces = squares.filterNotNull().filter { it.type != PieceType.KING }
        if (pieces.isEmpty()) return true
        if (pieces.size == 1 && (pieces[0].type == PieceType.BISHOP || pieces[0].type == PieceType.KNIGHT)) {
            return true
        }
        return false
    }

    fun toSan(move: ChessMove): String {
        val piece = pieceAt(move.from) ?: return move.toUci()
        val nextBoard = makeMove(move) ?: return move.toUci()

        val sb = StringBuilder()
        if (piece.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
            sb.append(if (move.to.file == 6) "O-O" else "O-O-O")
        } else {
            val isCapture = pieceAt(move.to) != null ||
                (piece.type == PieceType.PAWN && move.to == enPassantSquare)

            if (piece.type == PieceType.PAWN) {
                if (isCapture) sb.append(('a' + move.from.file))
            } else {
                sb.append(piece.type.sanLetter)
                val ambiguous = generateLegalMoves().filter {
                    it.to == move.to && it.from != move.from && pieceAt(it.from) == piece
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { it.from.file == move.from.file }
                    val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                    if (!sameFile) sb.append(('a' + move.from.file))
                    else if (!sameRank) sb.append(move.from.rank + 1)
                    else sb.append(move.from.toAlgebraic())
                }
            }
            if (isCapture) sb.append('x')
            sb.append(move.to.toAlgebraic())
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.sanLetter)
            }
        }

        when (nextBoard.getStatus()) {
            GameStatus.CHECKMATE -> sb.append('#')
            GameStatus.CHECK -> sb.append('+')
            else -> {}
        }
        return sb.toString()
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = pieceAt(file, rank)
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(if (sideToMove == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ').append(castlingRights.toFen())
        sb.append(' ').append(enPassantSquare?.toAlgebraic() ?: "-")
        sb.append(' ').append(halfMoveClock)
        sb.append(' ').append(fullMoveNumber)
        return sb.toString()
    }

    companion object {
        const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        private val KNIGHT_OFFSETS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
        )
        private val ROOK_DIRS = arrayOf(
            intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1)
        )
        private val BISHOP_DIRS = arrayOf(
            intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1)
        )

        fun fromFen(fen: String): ChessBoard {
            val parts = fen.trim().split(Regex("\\s+"))
            val placement = parts.getOrElse(0) { "8/8/8/8/8/8/8/8" }
            val squares = arrayOfNulls<Piece>(64)

            val ranks = placement.split('/')
            for (rIdx in ranks.indices) {
                val rank = 7 - rIdx
                if (rank !in 0..7) continue
                var file = 0
                for (ch in ranks[rIdx]) {
                    if (ch.isDigit()) {
                        file += (ch - '0')
                    } else {
                        val piece = Piece.fromFenChar(ch)
                        if (piece != null && file in 0..7) {
                            squares[rank * 8 + file] = piece
                            file++
                        }
                    }
                }
            }

            val side = if (parts.getOrElse(1) { "w" } == "b") PieceColor.BLACK else PieceColor.WHITE
            val castling = CastlingRights.fromFen(parts.getOrElse(2) { "-" })
            val epStr = parts.getOrElse(3) { "-" }
            val ep = if (epStr == "-") null else Square.fromAlgebraic(epStr)
            val half = parts.getOrElse(4) { "0" }.toIntOrNull() ?: 0
            val full = parts.getOrElse(5) { "1" }.toIntOrNull() ?: 1

            return ChessBoard(squares, side, castling, ep, half, full)
        }
    }
}
