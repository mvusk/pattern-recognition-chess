# Pattern Recognition (Android)

An offline-first Android chess app built with **Kotlin**, **Jetpack Compose**, and **Material 3** that teaches **165 named chess patterns across 12 categories**, bundled with **Stockfish 19 (NNUE Universal)** for live analysis.

## Download APK
Grab the latest **`PatternRecognition-arm64-v8a.apk`** from the [Releases](https://github.com/mvusk/pattern-recognition-chess/releases) page.

*(For modern 64-bit Android phones, Android 7.0+. Tap the downloaded `.apk` and allow "Install unknown apps" if prompted.)*

## Features
- **165 Named Patterns across 12 Categories:**
  - Checkmate Patterns (35)
  - Tactical Motifs (20)
  - Attacking & Sacrifices (12)
  - Pawn Structures (15)
  - Positional Motifs (15)
  - Strategic Manoeuvres (8)
  - Opening Traps (10)
  - King & Pawn Endgames (12)
  - Rook Endgames (12)
  - Minor Piece & Queen Endgames (10)
  - Defense & Swindles (8)
  - Calculation & Practical Patterns (8)
- **Interactive Vector Chessboard:** Tap-to-move, legal move dots, check glow, colored pattern square highlights, directional arrows, board flip, and live vertical Eval Bar.
- **Blind Drill Mode:** Hides pattern names until solved to train genuine pattern recognition, with streak counter and hints.
- **Live Stockfish 19 Analysis Lab:** Offline NNUE Universal binary over UCI with MultiPV lines (1–5), adjustable search depth (10–26), nodes/NPS telemetry, and best-move arrows.

## Building from Source
1. Download the official Stockfish 19 Android ARM64 universal binary (`stockfish-android-arm64-universal`) from the [Stockfish Releases](https://github.com/official-stockfish/Stockfish/releases/tag/sf_19) page.
2. Copy the binary to:
   ```
   app/src/main/jniLibs/arm64-v8a/libstockfish.so
   ```
3. Run:
   ```bash
   gradle testDebugUnitTest assembleDebug
   ```

## License & Attribution
- Bundled engine: **Stockfish 19** (`libstockfish.so`), run as a separate process via the UCI protocol under the **GPLv3** license. See [STOCKFISH_LICENSE.txt](STOCKFISH_LICENSE.txt).
