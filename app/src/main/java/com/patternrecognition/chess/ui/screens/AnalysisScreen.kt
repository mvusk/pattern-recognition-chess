package com.patternrecognition.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patternrecognition.chess.engine.ArrowColor
import com.patternrecognition.chess.engine.BoardArrow
import com.patternrecognition.chess.engine.ChessBoard
import com.patternrecognition.chess.engine.ChessMove
import com.patternrecognition.chess.engine.Square
import com.patternrecognition.chess.engine.StockfishEngine
import com.patternrecognition.chess.ui.components.ChessBoardView
import com.patternrecognition.chess.ui.components.EvalBar
import com.patternrecognition.chess.ui.theme.BgObsidian
import com.patternrecognition.chess.ui.theme.BorderSubtle
import com.patternrecognition.chess.ui.theme.CrimsonAccent
import com.patternrecognition.chess.ui.theme.EmeraldAccent
import com.patternrecognition.chess.ui.theme.GoldPrimary
import com.patternrecognition.chess.ui.theme.SurfaceCard
import com.patternrecognition.chess.ui.theme.SurfaceElevated
import com.patternrecognition.chess.ui.theme.TextMuted
import com.patternrecognition.chess.ui.theme.TextPrimary
import com.patternrecognition.chess.ui.theme.TextSecondary

@Composable
fun AnalysisScreen(
    initialFen: String,
    engine: StockfishEngine
) {
    val engineState by engine.state.collectAsState()

    var board by remember(initialFen) { mutableStateOf(ChessBoard.fromFen(initialFen)) }
    val history = remember(initialFen) { mutableStateListOf<ChessBoard>() }
    var flipped by remember { mutableStateOf(false) }
    var selectedSquare by remember { mutableStateOf<Square?>(null) }
    var lastMove by remember { mutableStateOf<ChessMove?>(null) }
    var targetDepth by remember { mutableIntStateOf(engine.searchDepth) }
    var multiPv by remember { mutableIntStateOf(engine.multiPv) }

    val legalTargets = remember(board, selectedSquare) {
        selectedSquare?.let { board.legalMovesFrom(it).map { m -> m.to } } ?: emptyList()
    }

    val engineArrows = remember(engineState.bestMoveUci, engineState.lines) {
        val list = mutableListOf<BoardArrow>()
        engineState.bestMoveUci?.let { uci ->
            ChessMove.fromUci(uci)?.let { mv ->
                list.add(BoardArrow(mv.from.toAlgebraic(), mv.to.toAlgebraic(), ArrowColor.EMERALD))
            }
        }
        engineState.lines.getOrNull(1)?.uciMoves?.firstOrNull()?.let { uci ->
            ChessMove.fromUci(uci)?.let { mv ->
                list.add(BoardArrow(mv.from.toAlgebraic(), mv.to.toAlgebraic(), ArrowColor.SKY))
            }
        }
        list
    }

    DisposableEffect(Unit) {
        engine.startIfNeeded()
        onDispose {
            engine.stop()
        }
    }

    fun handleSquareClick(sq: Square) {
        val sel = selectedSquare
        if (sel != null) {
            val chosen = board.legalMovesFrom(sel).firstOrNull { it.to == sq }
            if (chosen != null) {
                val next = board.makeMove(chosen)
                if (next != null) {
                    history.add(board)
                    board = next
                    lastMove = chosen
                    selectedSquare = null
                    if (engineState.isAnalyzing) {
                        engine.analyze(next.toFen(), targetDepth)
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
            .padding(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "LIVE ENGINE",
                    color = EmeraldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = engineState.engineName,
                    color = TextPrimary,
                    fontSize = 18.sp,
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
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    engineState.error != null -> CrimsonAccent
                                    engineState.isAnalyzing -> GoldPrimary
                                    engineState.isReady -> EmeraldAccent
                                    else -> TextMuted
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = engineState.scoreText,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Eval Bar + Board
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.09f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EvalBar(
                evalFromWhitePawns = engineState.evalFromWhitePawns,
                scoreText = engineState.scoreText,
                isMate = engineState.isMate,
                modifier = Modifier.fillMaxHeight()
            )
            ChessBoardView(
                board = board,
                flipped = flipped,
                selectedSquare = selectedSquare,
                legalTargets = legalTargets,
                lastMove = lastMove,
                arrows = engineArrows,
                onSquareClick = ::handleSquareClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Primary Engine Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (engineState.isAnalyzing) {
                        engine.stop()
                    } else {
                        engine.analyze(board.toFen(), targetDepth)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (engineState.isAnalyzing) CrimsonAccent else EmeraldAccent,
                    contentColor = Color(0xFF0A1410)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    if (engineState.isAnalyzing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (engineState.isAnalyzing) "Stop" else "Analyze",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            IconButton(
                onClick = {
                    if (history.isNotEmpty()) {
                        board = history.removeAt(history.lastIndex)
                        lastMove = null
                        selectedSquare = null
                        if (engineState.isAnalyzing) engine.analyze(board.toFen(), targetDepth)
                    }
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = TextPrimary)
            }

            IconButton(
                onClick = { flipped = !flipped },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Flip", tint = TextPrimary)
            }

            IconButton(
                onClick = {
                    history.clear()
                    board = ChessBoard.fromFen(ChessBoard.STARTING_FEN)
                    lastMove = null
                    selectedSquare = null
                    engine.stop()
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = TextPrimary)
            }
        }

        // Error message if any
        engineState.error?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = CrimsonAccent.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    color = CrimsonAccent,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Telemetry row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TelemetryStat("DEPTH", "${engineState.depth}/$targetDepth")
            TelemetryStat("NODES", formatCompact(engineState.nodes))
            TelemetryStat("SPEED", "${formatCompact(engineState.nps)} nps")
            TelemetryStat("PV", "$multiPv lines")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // MultiPV Lines
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PRINCIPAL VARIATIONS (STOCKFISH 19 NNUE)",
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            if (engineState.lines.isEmpty()) {
                Text(
                    text = "Tap Analyze to compute the strongest lines with Stockfish 19.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            } else {
                engineState.lines.forEach { pv ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pv.scoreText,
                            color = if (pv.evalFromWhitePawns >= 0f) EmeraldAccent else CrimsonAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(56.dp)
                        )
                        Text(
                            text = pv.sanMoves.joinToString(" "),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Depth & MultiPV sliders
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Search Depth", color = TextSecondary, fontSize = 12.sp)
                Text("$targetDepth", color = GoldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = targetDepth.toFloat(),
                onValueChange = { targetDepth = it.toInt() },
                onValueChangeFinished = { engine.configure(depth = targetDepth) },
                valueRange = 10f..26f,
                colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MultiPV Lines", color = TextSecondary, fontSize = 12.sp)
                Text("$multiPv", color = EmeraldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = multiPv.toFloat(),
                onValueChange = { multiPv = it.toInt() },
                onValueChangeFinished = { engine.configure(multiPv = multiPv) },
                valueRange = 1f..5f,
                steps = 3,
                colors = SliderDefaults.colors(thumbColor = EmeraldAccent, activeTrackColor = EmeraldAccent)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TelemetryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Text(text = value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

private fun formatCompact(n: Long): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000f)
    n >= 1_000 -> "%.1fK".format(n / 1_000f)
    else -> "$n"
}
