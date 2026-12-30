package com.patternrecognition.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patternrecognition.chess.data.ChessPattern
import com.patternrecognition.chess.engine.ArrowColor
import com.patternrecognition.chess.engine.BoardArrow
import com.patternrecognition.chess.engine.ChessBoard
import com.patternrecognition.chess.engine.ChessMove
import com.patternrecognition.chess.engine.Square
import com.patternrecognition.chess.ui.components.ChessBoardView
import com.patternrecognition.chess.ui.theme.BgObsidian
import com.patternrecognition.chess.ui.theme.BorderSubtle
import com.patternrecognition.chess.ui.theme.CrimsonAccent
import com.patternrecognition.chess.ui.theme.EmeraldAccent
import com.patternrecognition.chess.ui.theme.GoldPrimary
import com.patternrecognition.chess.ui.theme.SkyAccent
import com.patternrecognition.chess.ui.theme.SurfaceCard
import com.patternrecognition.chess.ui.theme.TextMuted
import com.patternrecognition.chess.ui.theme.TextPrimary
import com.patternrecognition.chess.ui.theme.TextSecondary

@Composable
fun PatternStudyScreen(
    pattern: ChessPattern,
    isMastered: Boolean,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleMastered: () -> Unit,
    onMarkMastered: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAnalyzeWithStockfish: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    var board by remember(pattern.id) { mutableStateOf(ChessBoard.fromFen(pattern.fen)) }
    var flipped by remember(pattern.id) { mutableStateOf(pattern.flipBoard) }
    var selectedSquare by remember(pattern.id) { mutableStateOf<Square?>(null) }
    var lastMove by remember(pattern.id) { mutableStateOf<ChessMove?>(null) }
    var showHints by remember(pattern.id) { mutableStateOf(true) }
    var feedback by remember(pattern.id) { mutableStateOf<String?>(null) }
    var feedbackCorrect by remember(pattern.id) { mutableStateOf<Boolean?>(null) }

    val legalTargets = remember(board, selectedSquare) {
        selectedSquare?.let { sq -> board.legalMovesFrom(sq).map { it.to } } ?: emptyList()
    }

    val solutionMove = remember(pattern.id) { pattern.solutionUci?.let { ChessMove.fromUci(it) } }
    val activeArrows = remember(pattern.id, showHints, feedbackCorrect) {
        when {
            feedbackCorrect == true && solutionMove != null ->
                listOf(BoardArrow(solutionMove.from.toAlgebraic(), solutionMove.to.toAlgebraic(), ArrowColor.EMERALD))
            showHints -> pattern.arrows
            else -> emptyList()
        }
    }

    fun handleSquareClick(sq: Square) {
        val currentSel = selectedSquare
        if (currentSel != null) {
            val chosen = board.legalMovesFrom(currentSel).firstOrNull { it.to == sq }
            if (chosen != null) {
                val expected = pattern.solutionUci?.lowercase()
                val playedUci = chosen.toUci().lowercase()
                val nextBoard = board.makeMove(chosen)
                if (nextBoard != null) {
                    board = nextBoard
                    lastMove = chosen
                    selectedSquare = null

                    if (expected != null) {
                        val match = playedUci == expected ||
                            (expected.length == 4 && playedUci.startsWith(expected))
                        if (match) {
                            feedbackCorrect = true
                            feedback = "Spot on! ${pattern.solutionSan ?: playedUci} matches the pattern."
                            onMarkMastered()
                        } else {
                            feedbackCorrect = false
                            feedback = "Good try ($playedUci), but look for the key pattern move (${pattern.solutionSan ?: expected})."
                        }
                    }
                    return
                }
            }
        }
        val piece = board.pieceAt(sq)
        selectedSquare = if (piece != null && piece.color == board.sideToMove) sq else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pattern.category.title.uppercase(),
                    color = Color(pattern.category.accentHex),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = pattern.name,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (isBookmarked) GoldPrimary else TextSecondary
                )
            }
            IconButton(onClick = onToggleMastered) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Mastered",
                    tint = if (isMastered) EmeraldAccent else TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Interactive Board
        ChessBoardView(
            board = board,
            flipped = flipped,
            selectedSquare = selectedSquare,
            legalTargets = legalTargets,
            lastMove = lastMove,
            highlights = if (showHints) pattern.highlights else emptyList(),
            arrows = activeArrows,
            onSquareClick = ::handleSquareClick,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Turn / Feedback Banner
        val turnText = if (board.sideToMove.name == "WHITE") "White to move" else "Black to move"
        Surface(
            color = when (feedbackCorrect) {
                true -> EmeraldAccent.copy(alpha = 0.16f)
                false -> CrimsonAccent.copy(alpha = 0.16f)
                null -> SurfaceCard
            },
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                when (feedbackCorrect) {
                    true -> EmeraldAccent
                    false -> CrimsonAccent
                    null -> BorderSubtle
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = feedback ?: "$turnText • ${pattern.difficulty.label} • Tap pieces to practice",
                color = when (feedbackCorrect) {
                    true -> EmeraldAccent
                    false -> CrimsonAccent
                    null -> TextSecondary
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Controls row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showHints = !showHints },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showHints) "Hide Cues" else "Show Cues", fontSize = 11.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    board = ChessBoard.fromFen(pattern.fen)
                    lastMove = null
                    selectedSquare = null
                    feedback = null
                    feedbackCorrect = null
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", fontSize = 11.sp, color = TextPrimary)
            }
            IconButton(
                onClick = { flipped = !flipped },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Flip board", tint = TextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Solution & Stockfish buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    solutionMove?.let { mv ->
                        val san = board.toSan(mv)
                        val next = board.makeMove(mv)
                        if (next != null) {
                            board = next
                            lastMove = mv
                        }
                        feedbackCorrect = true
                        feedback = "Key Move: ${pattern.solutionSan ?: san}" +
                            (pattern.continuation?.let { " — $it" } ?: "")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF1A1405)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play Solution", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { onAnalyzeWithStockfish(board.toFen()) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF071A12)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Stockfish 19", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Structured Teaching Cards
        LessonSectionCard("WHAT IT IS", pattern.summary, GoldPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        LessonSectionCard("VISUAL CUE — HOW TO SPOT IT", pattern.visualCue, SkyAccent)
        Spacer(modifier = Modifier.height(10.dp))
        LessonSectionCard("HOW TO EXECUTE", pattern.execution, EmeraldAccent)

        Spacer(modifier = Modifier.height(14.dp))

        // Previous / Next
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPrevious,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null, tint = TextPrimary)
                Text("Previous", color = TextPrimary, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = onNext,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Next", color = GoldPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null, tint = GoldPrimary)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun LessonSectionCard(title: String, body: String, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = body,
            color = TextPrimary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}
