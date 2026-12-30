package com.patternrecognition.chess.engine

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class PvLine(
    val multiPvIndex: Int = 1,
    val scoreText: String = "0.0",
    val evalFromWhitePawns: Float = 0f,
    val isMate: Boolean = false,
    val mateIn: Int? = null,
    val depth: Int = 0,
    val uciMoves: List<String> = emptyList(),
    val sanMoves: List<String> = emptyList()
)

data class EngineState(
    val isReady: Boolean = false,
    val isAnalyzing: Boolean = false,
    val engineName: String = "Stockfish 19",
    val engineVersion: String = "19 (NNUE Universal)",
    val depth: Int = 0,
    val nodes: Long = 0,
    val nps: Long = 0,
    val bestMoveUci: String? = null,
    val evalFromWhitePawns: Float = 0f,
    val scoreText: String = "0.0",
    val isMate: Boolean = false,
    val lines: List<PvLine> = emptyList(),
    val statusMessage: String = "Idle",
    val error: String? = null
)

/**
 * Manages the bundled Stockfish 19 native binary over standard UCI stdin/stdout.
 * Packaged as jniLibs/<abi>/libstockfish.so with useLegacyPackaging=true so Android
 * extracts it with executable permissions into applicationInfo.nativeLibraryDir.
 */
class StockfishEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var readerJob: Job? = null

    private var currentBoard: ChessBoard = ChessBoard.fromFen(ChessBoard.STARTING_FEN)
    private val pvMap = LinkedHashMap<Int, PvLine>()

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    var multiPv: Int = 3
        private set
    var searchDepth: Int = 18
        private set
    var threads: Int = 2
        private set
    var hashMb: Int = 64
        private set

    fun startIfNeeded() {
        scope.launch {
            mutex.withLock {
                if (process != null && process?.isAlive == true) return@withLock
                startInternal()
            }
        }
    }

    private fun startInternal() {
        val binary = File(context.applicationInfo.nativeLibraryDir, "libstockfish.so")
        if (!binary.exists()) {
            _state.value = _state.value.copy(
                isReady = false,
                error = "Stockfish 19 binary not found at ${binary.absolutePath}.",
                statusMessage = "Binary missing"
            )
            return
        }

        try {
            if (!binary.canExecute()) {
                binary.setExecutable(true)
            }
            val pb = ProcessBuilder(binary.absolutePath)
                .redirectErrorStream(true)
            val proc = pb.start()
            process = proc
            writer = BufferedWriter(OutputStreamWriter(proc.outputStream))

            _state.value = _state.value.copy(
                statusMessage = "Initializing Stockfish 19...",
                error = null
            )

            readerJob?.cancel()
            readerJob = scope.launch {
                val reader = BufferedReader(InputStreamReader(proc.inputStream))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    handleUciLine(line)
                }
            }

            sendRaw("uci")
            sendRaw("setoption name Threads value $threads")
            sendRaw("setoption name Hash value $hashMb")
            sendRaw("setoption name MultiPV value $multiPv")
            sendRaw("isready")
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isReady = false,
                isAnalyzing = false,
                error = "Failed to start Stockfish 19: ${e.message}",
                statusMessage = "Error"
            )
        }
    }

    fun configure(threads: Int = this.threads, hashMb: Int = this.hashMb, multiPv: Int = this.multiPv, depth: Int = this.searchDepth) {
        this.threads = threads.coerceIn(1, 8)
        this.hashMb = hashMb.coerceIn(16, 512)
        this.multiPv = multiPv.coerceIn(1, 5)
        this.searchDepth = depth.coerceIn(6, 30)

        scope.launch {
            mutex.withLock {
                if (process?.isAlive == true) {
                    sendRaw("stop")
                    sendRaw("setoption name Threads value ${this@StockfishEngine.threads}")
                    sendRaw("setoption name Hash value ${this@StockfishEngine.hashMb}")
                    sendRaw("setoption name MultiPV value ${this@StockfishEngine.multiPv}")
                    sendRaw("isready")
                }
            }
        }
    }

    fun analyze(fen: String, depth: Int = searchDepth) {
        currentBoard = ChessBoard.fromFen(fen)
        pvMap.clear()

        scope.launch {
            mutex.withLock {
                if (process == null || process?.isAlive != true) {
                    startInternal()
                }
                if (process?.isAlive != true) return@withLock

                sendRaw("stop")
                sendRaw("position fen $fen")
                sendRaw("go depth $depth")
                _state.value = _state.value.copy(
                    isAnalyzing = true,
                    depth = 0,
                    nodes = 0,
                    nps = 0,
                    bestMoveUci = null,
                    lines = emptyList(),
                    statusMessage = "Analyzing depth $depth..."
                )
            }
        }
    }

    fun stop() {
        scope.launch {
            mutex.withLock {
                if (process?.isAlive == true) {
                    sendRaw("stop")
                }
                _state.value = _state.value.copy(
                    isAnalyzing = false,
                    statusMessage = if (_state.value.isReady) "Ready" else _state.value.statusMessage
                )
            }
        }
    }

    fun shutdown() {
        scope.launch {
            mutex.withLock {
                try {
                    sendRaw("quit")
                } catch (_: Exception) {
                }
                readerJob?.cancel()
                process?.destroy()
                process = null
                writer = null
                _state.value = EngineState()
            }
        }
    }

    private fun sendRaw(cmd: String) {
        try {
            writer?.apply {
                write(cmd)
                newLine()
                flush()
            }
        } catch (_: Exception) {
        }
    }

    private fun handleUciLine(line: String) {
        when {
            line.startsWith("id name ") -> {
                val name = line.removePrefix("id name ").trim()
                _state.value = _state.value.copy(engineName = name)
            }
            line == "uciok" -> {
                _state.value = _state.value.copy(statusMessage = "Loading NNUE...")
            }
            line == "readyok" -> {
                _state.value = _state.value.copy(
                    isReady = true,
                    statusMessage = "Stockfish 19 Ready",
                    error = null
                )
            }
            line.startsWith("info ") && line.contains(" pv ") -> {
                parseInfoLine(line)
            }
            line.startsWith("bestmove ") -> {
                val move = line.removePrefix("bestmove ").trim().split(" ").firstOrNull()
                val validMove = if (move == "(none)" || move.isNullOrBlank()) null else move
                _state.value = _state.value.copy(
                    isAnalyzing = false,
                    bestMoveUci = validMove ?: _state.value.bestMoveUci,
                    statusMessage = if (validMove != null) "Best: $validMove" else "Complete"
                )
            }
        }
    }

    private fun parseInfoLine(line: String) {
        val tokens = line.split(Regex("\\s+"))
        var depth = _state.value.depth
        var nodes = _state.value.nodes
        var nps = _state.value.nps
        var multiPvIdx = 1
        var scoreCp: Int? = null
        var scoreMate: Int? = null
        val pvMoves = mutableListOf<String>()

        var i = 0
        while (i < tokens.size) {
            when (tokens[i]) {
                "depth" -> tokens.getOrNull(i + 1)?.toIntOrNull()?.let { depth = it }
                "nodes" -> tokens.getOrNull(i + 1)?.toLongOrNull()?.let { nodes = it }
                "nps" -> tokens.getOrNull(i + 1)?.toLongOrNull()?.let { nps = it }
                "multipv" -> tokens.getOrNull(i + 1)?.toIntOrNull()?.let { multiPvIdx = it }
                "score" -> {
                    val kind = tokens.getOrNull(i + 1)
                    val valInt = tokens.getOrNull(i + 2)?.toIntOrNull()
                    if (kind == "cp" && valInt != null) scoreCp = valInt
                    if (kind == "mate" && valInt != null) scoreMate = valInt
                }
                "pv" -> {
                    for (j in i + 1 until tokens.size) {
                        pvMoves.add(tokens[j])
                    }
                    break
                }
            }
            i++
        }

        if (pvMoves.isEmpty()) return

        val whiteSign = if (currentBoard.sideToMove == PieceColor.WHITE) 1f else -1f
        val (evalWhite, scoreText, isMate, mateIn) = if (scoreMate != null) {
            val whiteMate = if (currentBoard.sideToMove == PieceColor.WHITE) scoreMate else -scoreMate
            val text = if (whiteMate >= 0) "+M${kotlin.math.abs(whiteMate)}" else "-M${kotlin.math.abs(whiteMate)}"
            val eval = if (whiteMate >= 0) 20f else -20f
            Quad(eval, text, true, whiteMate)
        } else {
            val pawns = ((scoreCp ?: 0) / 100f) * whiteSign
            val formatted = if (pawns >= 0f) "+%.2f".format(pawns) else "%.2f".format(pawns)
            Quad(pawns, formatted, false, null)
        }

        // Convert first 6 UCI moves to SAN for clean display
        val sanMoves = mutableListOf<String>()
        var simBoard = currentBoard
        for (uci in pvMoves.take(6)) {
            val mv = ChessMove.fromUci(uci) ?: break
            sanMoves.add(simBoard.toSan(mv))
            simBoard = simBoard.makeMove(mv) ?: break
        }

        val pvLine = PvLine(
            multiPvIndex = multiPvIdx,
            scoreText = scoreText,
            evalFromWhitePawns = evalWhite,
            isMate = isMate,
            mateIn = mateIn,
            depth = depth,
            uciMoves = pvMoves.take(8),
            sanMoves = sanMoves
        )

        synchronized(pvMap) {
            pvMap[multiPvIdx] = pvLine
            val sortedLines = pvMap.values.sortedBy { it.multiPvIndex }
            val top = sortedLines.firstOrNull()
            _state.value = _state.value.copy(
                depth = depth,
                nodes = nodes,
                nps = nps,
                bestMoveUci = top?.uciMoves?.firstOrNull() ?: _state.value.bestMoveUci,
                evalFromWhitePawns = top?.evalFromWhitePawns ?: _state.value.evalFromWhitePawns,
                scoreText = top?.scoreText ?: _state.value.scoreText,
                isMate = top?.isMate ?: false,
                lines = sortedLines,
                statusMessage = "Depth $depth"
            )
        }
    }

    private data class Quad(val eval: Float, val text: String, val isMate: Boolean, val mateIn: Int?)
}
