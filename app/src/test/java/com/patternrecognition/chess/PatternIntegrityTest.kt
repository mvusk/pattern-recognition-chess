package com.patternrecognition.chess

import com.patternrecognition.chess.data.PatternCategory
import com.patternrecognition.chess.data.PatternRepository
import com.patternrecognition.chess.engine.ChessBoard
import com.patternrecognition.chess.engine.ChessMove
import com.patternrecognition.chess.engine.GameStatus
import com.patternrecognition.chess.engine.PieceColor
import com.patternrecognition.chess.engine.PieceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternIntegrityTest {

    @Test
    fun allCategoriesArePopulated() {
        for (cat in PatternCategory.entries) {
            val count = PatternRepository.countForCategory(cat)
            assertTrue("Category ${cat.title} should not be empty", count > 0)
        }
        assertTrue("Expected at least 150 patterns, found ${PatternRepository.totalCount}", PatternRepository.totalCount >= 150)
    }

    @Test
    fun allPatternIdsAreUnique() {
        val ids = PatternRepository.allPatterns.map { it.id }
        val duplicates = ids.groupingBy { it }.eachCount().filter { it.value > 1 }
        assertTrue("Duplicate pattern IDs found: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun allPatternFensAndSolutionsAreValid() {
        val failures = mutableListOf<String>()
        for (p in PatternRepository.allPatterns) {
            val board = ChessBoard.fromFen(p.fen)
            if (board.findKing(PieceColor.WHITE) == null) {
                failures.add("${p.id}: Missing White king in FEN '${p.fen}'")
                continue
            }
            if (board.findKing(PieceColor.BLACK) == null) {
                failures.add("${p.id}: Missing Black king in FEN '${p.fen}'")
                continue
            }
            val uci = p.solutionUci
            if (uci != null) {
                val move = ChessMove.fromUci(uci)
                if (move == null) {
                    failures.add("${p.id}: Invalid UCI move '$uci'")
                    continue
                }
                val legal = board.generateLegalMoves()
                val match = legal.any {
                    it.from == move.from && it.to == move.to &&
                        (move.promotion == null || it.promotion == move.promotion)
                }
                if (!match) {
                    failures.add("${p.id} (${p.name}): Illegal solution move '$uci' on FEN '${p.fen}' (side=${board.sideToMove})")
                }
            }
        }
        assertTrue("Pattern validation failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun startingPositionHas20LegalMoves() {
        val board = ChessBoard.fromFen(ChessBoard.STARTING_FEN)
        assertEquals(20, board.generateLegalMoves().size)
        assertEquals(GameStatus.IN_PROGRESS, board.getStatus())
    }

    @Test
    fun foolsMateIsCheckmate() {
        val board = ChessBoard.fromFen("rnbqkbnr/pppp1ppp/8/4p3/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq - 0 2")
        val move = ChessMove.fromUci("d8h4")
        assertNotNull(move)
        val after = board.makeMove(move!!)
        assertNotNull(after)
        assertEquals(GameStatus.CHECKMATE, after!!.getStatus())
    }

    @Test
    fun underpromotionWorks() {
        val board = ChessBoard.fromFen("4k3/5P2/8/8/8/8/8/4K3 w - - 0 1")
        val move = ChessMove.fromUci("f7f8n")!!
        val after = board.makeMove(move)
        assertNotNull(after)
        assertEquals(PieceType.KNIGHT, after!!.pieceAt("f8")?.type)
    }
}
