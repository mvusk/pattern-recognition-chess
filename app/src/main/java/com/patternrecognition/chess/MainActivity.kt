package com.patternrecognition.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.patternrecognition.chess.data.PatternCategory
import com.patternrecognition.chess.data.PatternProgressStore
import com.patternrecognition.chess.data.PatternRepository
import com.patternrecognition.chess.engine.ChessBoard
import com.patternrecognition.chess.engine.StockfishEngine
import com.patternrecognition.chess.ui.screens.AnalysisScreen
import com.patternrecognition.chess.ui.screens.DrillScreen
import com.patternrecognition.chess.ui.screens.HomeScreen
import com.patternrecognition.chess.ui.screens.PatternListScreen
import com.patternrecognition.chess.ui.screens.PatternStudyScreen
import com.patternrecognition.chess.ui.theme.BgObsidian
import com.patternrecognition.chess.ui.theme.GoldPrimary
import com.patternrecognition.chess.ui.theme.PatternRecognitionTheme
import com.patternrecognition.chess.ui.theme.SurfaceCard
import com.patternrecognition.chess.ui.theme.SurfaceElevated
import com.patternrecognition.chess.ui.theme.TextMuted
import com.patternrecognition.chess.ui.theme.TextPrimary

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.MenuBook),
    DRILL("Drill", Icons.Rounded.AutoAwesome),
    STOCKFISH("Stockfish", Icons.Rounded.Memory)
}

class MainActivity : ComponentActivity() {
    private lateinit var stockfishEngine: StockfishEngine
    private lateinit var progressStore: PatternProgressStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        stockfishEngine = StockfishEngine(applicationContext)
        progressStore = PatternProgressStore(applicationContext)
        stockfishEngine.startIfNeeded()

        setContent {
            PatternRecognitionTheme {
                val masteredIds by progressStore.masteredIds.collectAsState()
                val bookmarkedIds by progressStore.bookmarkedIds.collectAsState()
                val streak by progressStore.streak.collectAsState()
                val engineState by stockfishEngine.state.collectAsState()

                var currentTab by remember { mutableStateOf(AppTab.HOME) }
                var selectedCategory by remember { mutableStateOf<PatternCategory?>(null) }
                var activePatternId by remember { mutableStateOf<String?>(null) }
                var analysisFen by remember { mutableStateOf(ChessBoard.STARTING_FEN) }

                val activePattern = activePatternId?.let { PatternRepository.byId(it) }

                Scaffold(
                    containerColor = BgObsidian,
                    bottomBar = {
                        if (activePattern == null) {
                            NavigationBar(containerColor = SurfaceCard) {
                                AppTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = {
                                            currentTab = tab
                                            if (tab == AppTab.LIBRARY) {
                                                // keep current category or reset when switching from other tabs
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = GoldPrimary,
                                            selectedTextColor = GoldPrimary,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted,
                                            indicatorColor = SurfaceElevated
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        if (activePattern != null) {
                            PatternStudyScreen(
                                pattern = activePattern,
                                isMastered = activePattern.id in masteredIds,
                                isBookmarked = activePattern.id in bookmarkedIds,
                                onBack = { activePatternId = null },
                                onToggleMastered = { progressStore.toggleMastered(activePattern.id) },
                                onMarkMastered = { progressStore.markMastered(activePattern.id) },
                                onToggleBookmark = { progressStore.toggleBookmark(activePattern.id) },
                                onAnalyzeWithStockfish = { fen ->
                                    analysisFen = fen
                                    activePatternId = null
                                    currentTab = AppTab.STOCKFISH
                                },
                                onPrevious = {
                                    activePatternId = PatternRepository.previousPattern(activePattern.id).id
                                },
                                onNext = {
                                    activePatternId = PatternRepository.nextPattern(activePattern.id).id
                                }
                            )
                        } else {
                            when (currentTab) {
                                AppTab.HOME -> HomeScreen(
                                    masteredIds = masteredIds,
                                    streak = streak,
                                    engineReady = engineState.isReady,
                                    engineName = engineState.engineName,
                                    onSelectCategory = { cat ->
                                        selectedCategory = cat
                                        currentTab = AppTab.LIBRARY
                                    },
                                    onOpenLibrary = {
                                        selectedCategory = null
                                        currentTab = AppTab.LIBRARY
                                    },
                                    onStartDrill = { currentTab = AppTab.DRILL },
                                    onOpenStockfish = { currentTab = AppTab.STOCKFISH }
                                )

                                AppTab.LIBRARY -> PatternListScreen(
                                    initialCategory = selectedCategory,
                                    masteredIds = masteredIds,
                                    bookmarkedIds = bookmarkedIds,
                                    onPatternClick = { pattern -> activePatternId = pattern.id }
                                )

                                AppTab.DRILL -> DrillScreen(
                                    masteredIds = masteredIds,
                                    streak = streak,
                                    onResult = { id, correct ->
                                        progressStore.recordDrillResult(correct)
                                        if (correct) progressStore.markMastered(id)
                                    },
                                    onAnalyzeWithStockfish = { fen ->
                                        analysisFen = fen
                                        currentTab = AppTab.STOCKFISH
                                    }
                                )

                                AppTab.STOCKFISH -> AnalysisScreen(
                                    initialFen = analysisFen,
                                    engine = stockfishEngine
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::stockfishEngine.isInitialized) {
            stockfishEngine.shutdown()
        }
    }
}
