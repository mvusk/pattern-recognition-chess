package com.patternrecognition.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.patternrecognition.chess.data.PatternRepository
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
import com.patternrecognition.chess.ui.theme.SurfaceCard
import com.patternrecognition.chess.ui.theme.TextMuted
import com.patternrecognition.chess.ui.theme.TextPrimary
import com.patternrecognition.chess.ui.theme.TextSecondary

@Composable
fun DrillScreen(
    masteredIds: Set<String>,
    streak: Int,
    onResult: (patternId: String, correct: Boolean) -> Unit,
    onAnalyzeWithStockfish: (String) -> Unit
) {
    val drillPool = remember {
        PatternRepository.allPatterns.filter { it.solutionUci != null }.shuffled()
    }
    var drillIndex by remember { mutableIntStateOf(0) }
    val pattern = drillPool.getOrNull(drillIndex % drillPool.size.coerceAtLeast(1)) ?: PatternRepository.allPatterns.first()

    var board by remember(pattern.id, drillIndex) { mutableStateOf(ChessBoard.fromFen(pattern.fen)) }
    var selectedSquare by remember(pattern.id, drillIndex) { mutableStateOf<Square?>(null) }
    var lastMove by remember(pattern.id, drillIndex) { mutableStateOf<ChessMove?>(null) }
    var revealed by remember(pattern.id, drillIndex) { mutableStateOf(false) }
    var solved by remember(pattern.id, drillIndex) { mutableStateOf<Boolean?>(null) }

    val legalTargets = remember(board, selectedSquare) {
        selectedSquare?.let { board.legalMovesFrom(it).map { m -> m.to } } ?: emptyList()
    }

    val solutionMove = remember(pattern.id) { pattern.solutionUci?.let { ChessMove.fromUci(it) } }
    val arrows = remember(revealed, solved, pattern.id) {
        when {
            solved == true && solutionMove != null ->
                listOf(BoardArrow(solutionMove.from.toAlgebraic(), solutionMove.to.toAlgebraic(), ArrowColor.EMERALD))
            revealed -> pattern.arrows
            else -> emptyList()
        }
    }

    fun handleSquareClick(sq: Square) {
        if (solved == true) return
        val sel = selectedSquare
        if (sel != null) {
            val chosen = board.legalMovesFrom(sel).firstOrNull { it.to == sq }
            if (chosen != null) {
                val expected = pattern.solutionUci?.lowercase().orEmpty()
                val played = chosen.toUci().lowercase()
                val match = played == expected || (expected.length == 4 && played.startsWith(expected))
                board.makeMove(chosen)?.let { next ->
                    board = next
                    lastMove = chosen
                }
                selectedSquare = null
                if (match) {
                    solved = true
                    revealed = true
                    onResult(pattern.id, true)
                } else {
                    solved = false
                    onResult(pattern.id, false)
                }
                return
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
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PATTERN DRILL",
                    color = GoldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = if (revealed) pattern.name else "Spot the Pattern!",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("$streak", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${if (board.sideToMove.name == "WHITE") "White" else "Black"} to move • ${pattern.difficulty.label}" +
                if (revealed) " • ${pattern.category.shortTitle}" else " • Name hidden until solved",
            color = TextSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        ChessBoardView(
            board = board,
            flipped = pattern.flipBoard,
            selectedSquare = selectedSquare,
            legalTargets = legalTargets,
            lastMove = lastMove,
            highlights = if (revealed) pattern.highlights else emptyList(),
            arrows = arrows,
            onSquareClick = ::handleSquareClick,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Feedback Banner
        Surface(
            color = when (solved) {
                true -> EmeraldAccent.copy(alpha = 0.16f)
                false -> CrimsonAccent.copy(alpha = 0.16f)
                null -> SurfaceCard
            },
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                when (solved) {
                    true -> EmeraldAccent
                    false -> CrimsonAccent
                    null -> BorderSubtle
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = when (solved) {
                    true -> "Recognized! ${pattern.name} (${pattern.solutionSan ?: pattern.solutionUci})"
                    false -> "Not quite — tap Retry or Hint to see the visual cue."
                    null -> "Find the strongest move that expresses this pattern."
                },
                color = when (solved) {
                    true -> EmeraldAccent
                    false -> CrimsonAccent
                    null -> TextSecondary
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(12.dp)
            )
        }

        if (revealed) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text("VISUAL CUE", color = GoldPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(pattern.visualCue, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { revealed = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hint", color = TextPrimary, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = {
                    board = ChessBoard.fromFen(pattern.fen)
                    lastMove = null
                    selectedSquare = null
                    solved = null
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Retry", color = TextPrimary, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { onAnalyzeWithStockfish(board.toFen()) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldAccent)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = { drillIndex++ },
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF1A1405)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Next Pattern", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Rounded.NavigateNext, contentDescription = null)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Mastered ${masteredIds.size} of ${PatternRepository.totalCount} total patterns",
            color = TextMuted,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
