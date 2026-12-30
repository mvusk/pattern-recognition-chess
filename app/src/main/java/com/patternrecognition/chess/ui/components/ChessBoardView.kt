package com.patternrecognition.chess.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patternrecognition.chess.engine.ArrowColor
import com.patternrecognition.chess.engine.BoardArrow
import com.patternrecognition.chess.engine.ChessBoard
import com.patternrecognition.chess.engine.ChessMove
import com.patternrecognition.chess.engine.HighlightKind
import com.patternrecognition.chess.engine.Piece
import com.patternrecognition.chess.engine.PieceColor
import com.patternrecognition.chess.engine.PieceType
import com.patternrecognition.chess.engine.Square
import com.patternrecognition.chess.engine.SquareHighlight
import com.patternrecognition.chess.ui.theme.BoardDark
import com.patternrecognition.chess.ui.theme.BoardLastMoveDark
import com.patternrecognition.chess.ui.theme.BoardLastMoveLight
import com.patternrecognition.chess.ui.theme.BoardLight
import com.patternrecognition.chess.ui.theme.BoardSelected
import com.patternrecognition.chess.ui.theme.BorderSubtle
import com.patternrecognition.chess.ui.theme.CrimsonAccent
import com.patternrecognition.chess.ui.theme.EmeraldAccent
import com.patternrecognition.chess.ui.theme.GoldPrimary
import com.patternrecognition.chess.ui.theme.SkyAccent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

@Composable
fun ChessBoardView(
    board: ChessBoard,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    selectedSquare: Square? = null,
    legalTargets: List<Square> = emptyList(),
    lastMove: ChessMove? = null,
    highlights: List<SquareHighlight> = emptyList(),
    arrows: List<BoardArrow> = emptyList(),
    interactive: Boolean = true,
    onSquareClick: (Square) -> Unit = {}
) {
    val checkedKing = if (board.isInCheck()) board.findKing(board.sideToMove) else null

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .pointerInput(flipped, interactive) {
                if (!interactive) return@pointerInput
                detectTapGestures { offset ->
                    val sqSize = size.width / 8f
                    val col = (offset.x / sqSize).toInt().coerceIn(0, 7)
                    val row = (offset.y / sqSize).toInt().coerceIn(0, 7)
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) row else 7 - row
                    onSquareClick(Square(file, rank))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sqSize = size.width / 8f
            val highlightMap = highlights.associateBy { Square.fromAlgebraic(it.square) }

            // 1. Draw squares
            for (row in 0..7) {
                for (col in 0..7) {
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) row else 7 - row
                    val sq = Square(file, rank)
                    val isLight = (file + rank) % 2 == 1

                    var baseColor = if (isLight) BoardLight else BoardDark
                    if (lastMove != null && (sq == lastMove.from || sq == lastMove.to)) {
                        baseColor = if (isLight) BoardLastMoveLight else BoardLastMoveDark
                    }

                    val topLeft = Offset(col * sqSize, row * sqSize)
                    drawRect(color = baseColor, topLeft = topLeft, size = Size(sqSize, sqSize))

                    // Selected square tint
                    if (sq == selectedSquare) {
                        drawRect(
                            color = BoardSelected.copy(alpha = 0.55f),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    }

                    // Pattern highlight tint
                    highlightMap[sq]?.let { hl ->
                        val tint = when (hl.kind) {
                            HighlightKind.KEY -> GoldPrimary.copy(alpha = 0.36f)
                            HighlightKind.TARGET -> CrimsonAccent.copy(alpha = 0.40f)
                            HighlightKind.OUTPOST -> EmeraldAccent.copy(alpha = 0.38f)
                            HighlightKind.WEAK -> SkyAccent.copy(alpha = 0.34f)
                        }
                        drawRect(color = tint, topLeft = topLeft, size = Size(sqSize, sqSize))
                    }

                    // Check radial glow
                    if (sq == checkedKing) {
                        val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFE53935).copy(alpha = 0.85f), Color.Transparent),
                                center = center,
                                radius = sqSize * 0.65f
                            ),
                            center = center,
                            radius = sqSize * 0.65f
                        )
                    }

                    // Coordinates on outer edges
                    val coordPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = sqSize * 0.21f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        color = if (isLight) 0xFF4A644E.toInt() else 0xFFEDE2CC.toInt()
                    }
                    if (col == 0) {
                        drawContext.canvas.nativeCanvas.drawText(
                            "${rank + 1}",
                            topLeft.x + sqSize * 0.07f,
                            topLeft.y + sqSize * 0.25f,
                            coordPaint
                        )
                    }
                    if (row == 7) {
                        drawContext.canvas.nativeCanvas.drawText(
                            "${'a' + file}",
                            topLeft.x + sqSize * 0.78f,
                            topLeft.y + sqSize * 0.92f,
                            coordPaint
                        )
                    }
                }
            }

            // 2. Draw pieces
            for (rank in 0..7) {
                for (file in 0..7) {
                    val piece = board.pieceAt(file, rank) ?: continue
                    val col = if (flipped) 7 - file else file
                    val row = if (flipped) rank else 7 - rank
                    val topLeft = Offset(col * sqSize, row * sqSize)
                    drawPiece(piece, topLeft, sqSize)
                }
            }

            // 3. Draw legal move dots / capture rings
            for (target in legalTargets) {
                val col = if (flipped) 7 - target.file else target.file
                val row = if (flipped) target.rank else 7 - target.rank
                val center = Offset((col + 0.5f) * sqSize, (row + 0.5f) * sqSize)
                val occupied = board.pieceAt(target) != null
                if (occupied) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.28f),
                        radius = sqSize * 0.42f,
                        center = center,
                        style = Stroke(width = sqSize * 0.09f)
                    )
                } else {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.26f),
                        radius = sqSize * 0.16f,
                        center = center
                    )
                }
            }

            // 4. Draw pattern & engine arrows on top
            for (arrow in arrows) {
                val fromSq = Square.fromAlgebraic(arrow.from) ?: continue
                val toSq = Square.fromAlgebraic(arrow.to) ?: continue
                if (fromSq == toSq) continue
                drawBoardArrow(fromSq, toSq, arrow.color, flipped, sqSize)
            }
        }
    }
}

private fun DrawScope.drawBoardArrow(
    from: Square,
    to: Square,
    arrowColor: ArrowColor,
    flipped: Boolean,
    sqSize: Float
) {
    val startCol = if (flipped) 7 - from.file else from.file
    val startRow = if (flipped) from.rank else 7 - from.rank
    val endCol = if (flipped) 7 - to.file else to.file
    val endRow = if (flipped) to.rank else 7 - to.rank

    val start = Offset((startCol + 0.5f) * sqSize, (startRow + 0.5f) * sqSize)
    val end = Offset((endCol + 0.5f) * sqSize, (endRow + 0.5f) * sqSize)

    val color = when (arrowColor) {
        ArrowColor.GOLD -> Color(0xFFF0B429).copy(alpha = 0.85f)
        ArrowColor.EMERALD -> Color(0xFF2DC653).copy(alpha = 0.85f)
        ArrowColor.CRIMSON -> Color(0xFFE63946).copy(alpha = 0.85f)
        ArrowColor.SKY -> Color(0xFF3A86FF).copy(alpha = 0.82f)
    }

    val angle = atan2(end.y - start.y, end.x - start.x)
    val headLen = sqSize * 0.36f
    val shaftEnd = Offset(
        end.x - headLen * 0.65f * cos(angle),
        end.y - headLen * 0.65f * sin(angle)
    )
    val shaftStart = Offset(
        start.x + sqSize * 0.14f * cos(angle),
        start.y + sqSize * 0.14f * sin(angle)
    )

    drawLine(
        color = color,
        start = shaftStart,
        end = shaftEnd,
        strokeWidth = sqSize * 0.16f,
        cap = StrokeCap.Round
    )

    val left = Offset(
        end.x - headLen * cos(angle - Math.PI / 5.5).toFloat(),
        end.y - headLen * sin(angle - Math.PI / 5.5).toFloat()
    )
    val right = Offset(
        end.x - headLen * cos(angle + Math.PI / 5.5).toFloat(),
        end.y - headLen * sin(angle + Math.PI / 5.5).toFloat()
    )
    val headPath = Path().apply {
        moveTo(end.x, end.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(headPath, color = color)
}

/**
 * Draws crisp vector chess silhouettes scaled cleanly to any square size.
 * Avoids missing/ugly Android system Unicode chess glyphs.
 */
private fun DrawScope.drawPiece(piece: Piece, topLeft: Offset, size: Float) {
    val fill = if (piece.color == PieceColor.WHITE) Color(0xFFFBF8F1) else Color(0xFF1F2421)
    val stroke = if (piece.color == PieceColor.WHITE) Color(0xFF232724) else Color(0xFFE6E0D4)
    val accent = if (piece.color == PieceColor.WHITE) Color(0xFFDCD3C2) else Color(0xFF39423D)
    val strokeWidth = size * 0.042f

    fun sx(x: Float) = topLeft.x + x * size
    fun sy(y: Float) = topLeft.y + y * size

    val path = Path()
    when (piece.type) {
        PieceType.PAWN -> {
            path.moveTo(sx(0.27f), sy(0.84f))
            path.lineTo(sx(0.73f), sy(0.84f))
            path.lineTo(sx(0.68f), sy(0.74f))
            path.quadraticTo(sx(0.58f), sy(0.58f), sx(0.57f), sy(0.47f))
            path.lineTo(sx(0.63f), sy(0.44f))
            path.lineTo(sx(0.58f), sy(0.39f))
            path.lineTo(sx(0.42f), sy(0.39f))
            path.lineTo(sx(0.37f), sy(0.44f))
            path.lineTo(sx(0.43f), sy(0.47f))
            path.quadraticTo(sx(0.42f), sy(0.58f), sx(0.32f), sy(0.74f))
            path.close()
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            // Pawn head
            drawCircle(fill, radius = size * 0.145f, center = Offset(sx(0.50f), sy(0.29f)))
            drawCircle(stroke, radius = size * 0.145f, center = Offset(sx(0.50f), sy(0.29f)), style = Stroke(strokeWidth))
        }
        PieceType.ROOK -> {
            path.moveTo(sx(0.22f), sy(0.84f))
            path.lineTo(sx(0.78f), sy(0.84f))
            path.lineTo(sx(0.73f), sy(0.72f))
            path.lineTo(sx(0.65f), sy(0.66f))
            path.lineTo(sx(0.65f), sy(0.36f))
            path.lineTo(sx(0.74f), sy(0.28f))
            path.lineTo(sx(0.74f), sy(0.16f))
            path.lineTo(sx(0.62f), sy(0.16f))
            path.lineTo(sx(0.62f), sy(0.24f))
            path.lineTo(sx(0.55f), sy(0.24f))
            path.lineTo(sx(0.55f), sy(0.16f))
            path.lineTo(sx(0.45f), sy(0.16f))
            path.lineTo(sx(0.45f), sy(0.24f))
            path.lineTo(sx(0.38f), sy(0.24f))
            path.lineTo(sx(0.38f), sy(0.16f))
            path.lineTo(sx(0.26f), sy(0.16f))
            path.lineTo(sx(0.26f), sy(0.28f))
            path.lineTo(sx(0.35f), sy(0.36f))
            path.lineTo(sx(0.35f), sy(0.66f))
            path.lineTo(sx(0.27f), sy(0.72f))
            path.close()
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            drawLine(accent, Offset(sx(0.34f), sy(0.37f)), Offset(sx(0.66f), sy(0.37f)), strokeWidth * 1.1f)
            drawLine(accent, Offset(sx(0.32f), sy(0.70f)), Offset(sx(0.68f), sy(0.70f)), strokeWidth * 1.1f)
        }
        PieceType.KNIGHT -> {
            path.moveTo(sx(0.24f), sy(0.84f))
            path.lineTo(sx(0.78f), sy(0.84f))
            path.lineTo(sx(0.75f), sy(0.71f))
            path.cubicTo(sx(0.74f), sy(0.46f), sx(0.69f), sy(0.28f), sx(0.52f), sy(0.21f))
            path.lineTo(sx(0.49f), sy(0.13f))
            path.lineTo(sx(0.40f), sy(0.22f))
            path.cubicTo(sx(0.31f), sy(0.26f), sx(0.24f), sy(0.35f), sx(0.19f), sy(0.48f))
            path.lineTo(sx(0.27f), sy(0.54f))
            path.lineTo(sx(0.42f), sy(0.45f))
            path.cubicTo(sx(0.44f), sy(0.54f), sx(0.36f), sy(0.64f), sx(0.24f), sy(0.74f))
            path.close()
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            // Eye
            drawCircle(stroke, radius = size * 0.03f, center = Offset(sx(0.39f), sy(0.33f)))
        }
        PieceType.BISHOP -> {
            path.moveTo(sx(0.24f), sy(0.84f))
            path.lineTo(sx(0.76f), sy(0.84f))
            path.lineTo(sx(0.68f), sy(0.73f))
            path.quadraticTo(sx(0.58f), sy(0.66f), sx(0.58f), sy(0.59f))
            path.cubicTo(sx(0.69f), sy(0.46f), sx(0.66f), sy(0.30f), sx(0.50f), sy(0.19f))
            path.cubicTo(sx(0.34f), sy(0.30f), sx(0.31f), sy(0.46f), sx(0.42f), sy(0.59f))
            path.quadraticTo(sx(0.42f), sy(0.66f), sx(0.32f), sy(0.73f))
            path.close()
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            drawCircle(fill, radius = size * 0.055f, center = Offset(sx(0.50f), sy(0.14f)))
            drawCircle(stroke, radius = size * 0.055f, center = Offset(sx(0.50f), sy(0.14f)), style = Stroke(strokeWidth))
            // Diagonal mitre slit
            drawLine(stroke, Offset(sx(0.43f), sy(0.40f)), Offset(sx(0.57f), sy(0.31f)), strokeWidth * 1.1f, StrokeCap.Round)
        }
        PieceType.QUEEN -> {
            path.moveTo(sx(0.22f), sy(0.84f))
            path.lineTo(sx(0.78f), sy(0.84f))
            path.lineTo(sx(0.72f), sy(0.69f))
            path.lineTo(sx(0.82f), sy(0.30f))
            path.lineTo(sx(0.63f), sy(0.50f))
            path.lineTo(sx(0.63f), sy(0.23f))
            path.lineTo(sx(0.50f), sy(0.45f))
            path.lineTo(sx(0.50f), sy(0.17f))
            path.lineTo(sx(0.37f), sy(0.45f))
            path.lineTo(sx(0.37f), sy(0.23f))
            path.lineTo(sx(0.37f), sy(0.50f))
            path.lineTo(sx(0.18f), sy(0.30f))
            path.lineTo(sx(0.28f), sy(0.69f))
            path.close()
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            val tips = listOf(0.18f to 0.27f, 0.36f to 0.20f, 0.50f to 0.14f, 0.64f to 0.20f, 0.82f to 0.27f)
            for ((tx, ty) in tips) {
                drawCircle(fill, radius = size * 0.045f, center = Offset(sx(tx), sy(ty)))
                drawCircle(stroke, radius = size * 0.045f, center = Offset(sx(tx), sy(ty)), style = Stroke(strokeWidth * 0.8f))
            }
            drawLine(accent, Offset(sx(0.29f), sy(0.71f)), Offset(sx(0.71f), sy(0.71f)), strokeWidth * 1.1f)
        }
        PieceType.KING -> {
            // Cross on top
            drawLine(stroke, Offset(sx(0.50f), sy(0.09f)), Offset(sx(0.50f), sy(0.25f)), strokeWidth * 1.7f, StrokeCap.Round)
            drawLine(stroke, Offset(sx(0.42f), sy(0.15f)), Offset(sx(0.58f), sy(0.15f)), strokeWidth * 1.7f, StrokeCap.Round)
            path.moveTo(sx(0.24f), sy(0.84f))
            path.lineTo(sx(0.76f), sy(0.84f))
            path.lineTo(sx(0.72f), sy(0.70f))
            path.cubicTo(sx(0.83f), sy(0.46f), sx(0.74f), sy(0.27f), sx(0.58f), sy(0.32f))
            path.quadraticTo(sx(0.50f), sy(0.23f), sx(0.42f), sy(0.32f))
            path.cubicTo(sx(0.26f), sy(0.27f), sx(0.17f), sy(0.46f), sx(0.28f), sy(0.70f))
            path.close()
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            drawLine(accent, Offset(sx(0.29f), sy(0.72f)), Offset(sx(0.71f), sy(0.72f)), strokeWidth * 1.1f)
            drawLine(stroke, Offset(sx(0.50f), sy(0.33f)), Offset(sx(0.50f), sy(0.66f)), strokeWidth * 0.9f)
        }
    }
}

@Composable
fun EvalBar(
    evalFromWhitePawns: Float,
    scoreText: String,
    isMate: Boolean,
    modifier: Modifier = Modifier
) {
    val clamped = if (isMate) {
        if (evalFromWhitePawns >= 0f) 0.96f else 0.04f
    } else {
        (0.5f + 0.45f * tanh(evalFromWhitePawns / 4.5)).toFloat().coerceIn(0.05f, 0.95f)
    }

    Box(
        modifier = modifier
            .width(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1F2421))
            .border(1.dp, BorderSubtle, RoundedCornerShape(6.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f - clamped)
                    .background(Color(0xFF1E2421))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(clamped)
                    .background(Color(0xFFF1ECE1))
            )
        }
        Text(
            text = scoreText.replace("+", ""),
            color = if (evalFromWhitePawns >= 0f) Color(0xFF1A1F1C) else Color(0xFFF1ECE1),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(if (evalFromWhitePawns >= 0f) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(vertical = 4.dp)
        )
    }
}
