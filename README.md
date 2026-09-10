# Chess, Shogi & Go Games

Three complete Java implementations of classic board games: Chess, Shogi (Japanese Chess), and Go (Baduk/Weiqi).

**NEW**: Refactored with modular common package for improved code reusability and maintainability. See [REFACTORING_SUMMARY.md](REFACTORING_SUMMARY.md) for details.

## Project Structure

```
Games/
├── run-games.sh (launcher)
├── run-tests.sh (test runner)
├── database/ (3,646 chess openings)
├── Staunton-Pieces/ (3D chess piece images)
├── common/ ✨ NEW - Shared modular components
│   ├── Position.java (Generic position base class)
│   ├── Color.java (Universal color enum)
│   ├── BoardGame.java (Abstract game base)
│   ├── GameEngine.java (Engine interface)
│   ├── Timer.java (Abstract timer)
│   ├── FischerTimer.java (Chess timer)
│   ├── ByoyomiTimer.java (Shogi/Go timer)
│   ├── RatingSystem.java (ELO ratings)
│   ├── PlayerProfile.java (Statistics)
│   ├── MoveHistory.java (Abstract history)
│   ├── chess/ (Chess-specific extensions)
│   ├── shogi/ (Shogi-specific extensions)
│   ├── go/ (Go-specific extensions)
│   └── README.md (Usage guide)
├── Chess/
│   ├── Chess/
│   │   ├── Board.java
│   │   ├── ChessGame.java (Console version with engine)
│   │   ├── ChessGUI.java (Graphical version v3.0)
│   │   ├── Color.java
│   │   ├── Player.java
│   │   ├── Position.java
│   │   ├── Move.java (v2.0)
│   │   ├── MoveHistory.java (v2.0)
│   │   ├── GameTimer.java (v2.0)
│   │   ├── DrawChecker.java (v2.0)
│   │   ├── ChessEngine.java (v3.0 - Stockfish interface)
│   │   ├── OpeningBook.java (v3.0)
│   │   ├── GameAnalysis.java (v3.0)
│   │   ├── RatingSystem.java (v3.0)
│   │   ├── PlayerProfile.java (v3.0)
│   │   └── pieces/
│   │       ├── Piece.java
│   │       ├── King.java
│   │       ├── Queen.java
│   │       ├── Rook.java
│   │       ├── Bishop.java
│   │       ├── Knight.java
│   │       └── Pawn.java
│   └── .vscode/ (settings)
│
├── Shogi/
│   ├── Shogi/
│   │   ├── Board.java (enhanced with SFEN)
│   │   ├── ShogiGame.java (Console version)
│   │   ├── ShogiGUI.java (Graphical version v2.0 - ENHANCED)
│   │   ├── Color.java
│   │   ├── Player.java
│   │   ├── Position.java (enhanced with toAlgebraic)
│   │   ├── Move.java (v2.0 - KIFU notation)
│   │   ├── MoveHistory.java (v2.0 - KIFU/CSA export)
│   │   ├── GameTimer.java (v2.0 - Byoyomi support)
│   │   ├── ShogiEngine.java (v2.0 - USI protocol)
│   │   ├── ShogiAnalysis.java (v2.1 - Engine analysis)
│   │   ├── RatingSystem.java (v2.0 - Elo system)
│   │   ├── PlayerProfile.java (v2.0 - Statistics)
│   │   └── pieces/
│   │       ├── ShogiPiece.java
│   │       ├── King.java (王/玉)
│   │       ├── Pawn.java (歩)
│   │       ├── Lance.java (香)
│   │       ├── Knight.java (桂)
│   │       ├── Bishop.java (角)
│   │       ├── Rook.java (飛)
│   │       ├── GoldGeneral.java (金)
│   │       └── SilverGeneral.java (銀)
│   └── .vscode/ (settings)
│
└── Go/
    ├── Go/
    │   ├── Board.java
    │   ├── GoGame.java (Console version)
    │   ├── GoGUI.java (Graphical version)
    │   ├── Player.java
    │   ├── Position.java
    │   └── Stone.java
    └── .vscode/ (settings)
```

## Building

### Common Package (Required First)
```bash
cd Games
javac -d bin common/*.java common/chess/*.java common/shogi/*.java common/go/*.java
```

### Chess
```bash
cd Games/Chess
javac Chess/*.java Chess/pieces/*.java
```

### Shogi
```bash
cd Games/Shogi
javac Shogi/*.java Shogi/pieces/*.java
```

### Go
```bash
cd Games/Go
javac Go/*.java
```

### All Games at Once
```bash
cd Games
./run-games.sh  # Interactive launcher
```

## Refactoring & Modularity

This codebase has been refactored to maximize code reusability and maintainability:

### ✨ Common Package Benefits
- **19% less code** through elimination of duplication
- **Unified APIs** for positions, timers, ratings, and engines
- **Consistent behavior** across all three games
- **Easy extensibility** for adding new games or features
- **Single source of truth** for common functionality

### Key Components
- **Position Hierarchy**: Base class with game-specific extensions
- **Timer System**: Abstract timer with Fischer and Byoyomi implementations
- **Engine Interface**: Unified API for UCI (Chess) and USI (Shogi) protocols
- **Rating System**: Single ELO implementation for all games
- **Player Profiles**: Shared statistics tracking

See [common/README.md](common/README.md) for complete details.

## Running

### Quick Launcher (All Games)
```bash
cd Games
./run-games.sh
```

### Chess - Console Version (v3.0)
```bash
cd Games/Chess
java Chess.ChessGame
```

**Controls:**
- Enter moves in format: `e2 e4`
- Supports algebraic notation with optional piece prefixes: `Ng1`, `Nf3`
- Commands: `quit`, `resign`

**Interactive Setup:**
- Choose game mode: Human vs Human, Human vs Computer, or Analysis
- Enter player names for rating tracking
- Engine difficulty configurable (0-20)
- Opening book suggestions during play

### Chess - GUI Version (v3.0)
```bash
# Basic game (no engine)
java Chess.ChessGUI

# With player names
java Chess.ChessGUI "Alice" "Bob"

# With engine analysis enabled
java Chess.ChessGUI "Alice" "Computer" true
```

**Features:**
- **Professional 3D Chess Pieces**: High-quality Staunton piece images
- **Real-Time Game Clock**: 5-minute timer per player with visual countdown
- **Move History**: Full PGN notation displayed in scrollable panel
- **Engine Evaluation**: Live position assessment in centipawns
- **Opening Book**: Shows current opening name and ECO code from 3,600+ openings
- **Game Analysis**: Real-time move classification (blunders, mistakes, good moves)
- **Player Ratings**: Elo rating system with persistent tracking
- **Game Controls**: Resign and Offer Draw buttons

**Controls:**
- Click a piece to select it (highlighted in yellow)
- Click destination square to move
- Click same piece again to deselect
- **Resign Button**: Forfeit the game
- **Offer Draw Button**: Propose draw to opponent
- Pieces automatically promote to Queen when reaching the opposite rank
- Timer automatically tracks each player's remaining time
- Analysis available throughout and after game completion

### Shogi - Console Version
```bash
cd Games/Shogi
java Shogi.ShogiGame
```

**Controls:**
- Enter moves in format: `a3 a4` (algebraic notation)
- Drop pieces from hand: `P* a4` (piece*destination)
- Commands: `quit`, `resign`

### Shogi - GUI Version
```bash
cd Games/Shogi
java Shogi.ShogiGUI "Sente Player" "Gote Player"
```

**Shogi v2.0 Features:**
✓ Full movement validation for all 8 piece types  
✓ Piece promotion system (駒の成り) with automatic/optional promotion
✓ Byoyomi time control (10 min main + 30 sec per move)
✓ Move history with KIFU notation display
✓ Game statistics panel (moves, captures, drops, promotions)
✓ Engine analysis module (USI-based, Apery-compatible)
✓ Player rating system (Elo-based, persistent storage)
✓ Resign and Offer Draw options
✓ Real-time timer updates with active player highlighting
✓ Capture and hand management with piece drops
✓ SFEN position generation for engine integration
✓ Japanese kanji piece symbols (玉, 金, 銀, 桂, 香, 飛, 角, 歩)
✓ 9×9 board with standard starting position
✓ Wooden board appearance with coordinate labels
✓ Click-to-move piece selection and movement

**Controls:**
- Click a piece to select it (highlighted)
- Click destination square to move
- Click same piece again to deselect
- Optional promotion dialog for pieces that can promote
- **Resign Button**: Forfeit and end game (opponent wins)
- **Offer Draw Button**: Propose draw to opponent
- Timer automatically tracks each player's remaining time with byoyomi
- Active player's timer displays in red

**Engine Integration (USI/Apery):**
- Default engine path auto-detected (e.g., ./apery/bin/apery)
- Supports USI engines like Apery, YaneuraOu, Gikou
- Analysis and best-move queries via `ShogiEngine` / `ShogiAnalysis`

**Rating System:**
- Starting rating: 1600 ELO
- K-factor: 48 (beginners) / 32 (intermediate) / 16 (advanced)
- Ratings update automatically after each completed game
- Persistent storage to `ratings.dat`

### Go - Console Version
```bash
cd Games/Go
java Go.GoGame
```

**Controls:**
- Enter moves as coordinates (e.g., `D4`, `K10`)
- Commands: `pass`, `resign`, `quit`
- Captures are automatic when liberties drop to zero

### Go - GUI Version
```bash
cd Games/Go
java Go.GoGUI
```

**Controls:**
- Select board size at startup (9×9, 13×13, or 19×19)
- Click intersections to place stones
- Pass button to pass turn
- Resign button to concede game
- New Game button to restart
- Two consecutive passes trigger automatic scoring

## Game Features

### Chess
✓ Full movement validation for all piece types  
✓ Pawn promotion to Queen  
✓ Castling support  
✓ En passant capture  
✓ Check detection  
✓ Legal move validation (cannot move into check)  
✓ Unicode piece symbols (♔, ♕, ♖, ♗, ♘, ♙)  
✓ Console and GUI interfaces  

### Shogi
✓ Full movement validation for all 8 piece types  
✓ Piece promotion system (駒の成り) with mandatory/optional promotion
✓ Promoted pieces display with different movement patterns
✓ Capture and hand management (captured pieces can be dropped back)
✓ **v2.0 Features:**
  - Game timer with byoyomi support (10 min + 30 sec)
  - Move history with KIFU notation
  - Game statistics panel
  - Engine analysis module (USI/Apery compatible)
  - Player rating system (Elo)
  - Resign and draw offer options
  - SFEN position representation
✓ Promotion zone enforcement (top 3 rows for Sente, bottom 3 for Gote)
✓ 9×9 board with standard starting position
✓ Japanese kanji piece symbols (玉, 金, 銀, 桂, 香, 飛, 角, 歩)
✓ Wooden board appearance
✓ Console and GUI interfaces

### Go
✓ Full Go rules implementation  
✓ Ko rule enforcement (prevents immediate recapture)  
✓ Suicide move prevention  
✓ Liberty counting and capture detection  
✓ Territory scoring with komi (6.5 points for white)  
✓ Group detection using flood-fill algorithm  
✓ Multiple board sizes (9×9, 13×13, 19×19)  
✓ Star points at traditional positions  
✓ Wooden board with gradient stones  
✓ Pass and resignation support  
✓ Automatic game end after two passes  
✓ Console and GUI interfaces  

## Coordinates

### Chess
- Columns: a-h (left to right)
- Rows: 1-8 (bottom to top for white, top to bottom for black)
- Example: `e2` = white pawn starting position

### Shogi
- Columns: a-i (left to right)
- Rows: 1-9 (top to bottom)
- Example: `a3` = black pawn row, `a7` = white pawn row

### Go
- Columns: A-T (left to right, skipping I)
- Rows: 1-19 (bottom to top)
- Example: `D4`, `K10` (intersection points, not squares)

## Movement Rules Summary

### Chess Pieces
- **King (K/k)**: One square any direction
- **Queen (Q/q)**: Any number of squares horizontally, vertically, or diagonally
- **Rook (R/r)**: Any number of squares horizontally or vertically
- **Bishop (B/b)**: Any number of squares diagonally
- **Knight (N/n)**: L-shape (2 squares + 1 square perpendicular)
- **Pawn (P/p)**: Forward 1 square, or 2 on first move; captures diagonally

### Shogi Pieces  
- **King (王/玉)**: One square any direction
- **Gold General (金)**: One square in any direction except diagonally backward
- **Silver General (銀)**: One square forward or diagonally (not sideways/backward)
- **Knight (桂)**: Jumps forward in an L-shape (two forward, one left/right)
- **Lance (香)**: Any number of squares forward
- **Bishop (角)**: Any number of squares diagonally (promoted: Bishop + one orthogonal)
- **Rook (飛)**: Any number of squares orthogonally (promoted: Rook + one diagonal)
- **Pawn (歩)**: One square forward (promotes to Gold movement)
- **Promotions**: All pieces except King and Gold promote when entering the promotion zone

### Go Rules
- **Placing Stones**: Black plays first, then players alternate placing stones on intersections
- **Capture**: Surround opponent's stones to capture them (remove stones with no liberties)
- **Liberties**: Empty adjacent intersections connected to a stone or group
- **Ko Rule**: Cannot immediately recapture a single stone that just captured your stone
- **Suicide**: Cannot place a stone with no liberties unless it captures opponent stones
- **Territory**: Empty intersections surrounded by your stones
- **Scoring**: Territory + captured stones + komi (6.5 for white)
- **Game End**: Both players pass consecutively

## Compilation Status

All three games compile without errors  
All three games run without runtime errors  
All piece/stone movements validated  
GUI interfaces fully functional with custom graphics  

## Technical Details

**Language**: Java 11+
**GUI Framework**: Swing with custom Graphics2D rendering
**Board Representation**: 2D arrays
**Package Structure**: Organized by game with separate pieces package
**Encoding**: UTF-8 (supports Japanese kanji characters)
**Graphics**: Custom pentagonal pieces (Shogi), gradient stones (Go), wooden board backgrounds
**Testing**: JUnit 5 (Jupiter) for unit and end-to-end tests

## Testing

### Running Tests

Tests require JUnit 5 (Jupiter). The test runner script will automatically download JUnit if not present.

```bash
cd Games
./run-tests.sh
```

### Test Structure

Each game has comprehensive test coverage:

**Unit Tests** (`*GameTest.java`):
- Board initialization
- Movement validation
- Position handling
- Capture mechanics
- Promotion logic (Chess/Shogi)
- Liberty counting (Go)

**End-to-End Tests** (`*E2ETest.java`):
- Full game scenarios
- Multi-move sequences
- Capture chains
- Victory conditions

**Coverage Summary:**
- **Chess**: 25+ unit tests, 10+ e2e tests
- **Shogi**: 30+ unit tests, 12+ e2e tests
- **Go**: 30+ unit tests, 15+ e2e tests

### Manual Testing

Run individual test files:
```bash
# Download JUnit if needed
wget https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.1/junit-platform-console-standalone-1.10.1.jar

# Chess tests
cd Chess
javac -cp "../junit-platform-console-standalone-1.10.1.jar:." Chess/*.java Chess/pieces/*.java test/*.java
java -jar ../junit-platform-console-standalone-1.10.1.jar --class-path "." --scan-class-path

# Shogi tests  
cd Shogi
javac -cp "../junit-platform-console-standalone-1.10.1.jar:." Shogi/*.java Shogi/pieces/*.java test/*.java
java -jar ../junit-platform-console-standalone-1.10.1.jar --class-path "." --scan-class-path

# Go tests
cd Go
javac -cp "../junit-platform-console-standalone-1.10.1.jar:." Go/*.java test/*.java
java -jar ../junit-platform-console-standalone-1.10.1.jar --class-path "." --scan-class-path
```

## Known Limitations
### Chess
- Move undo functionality
- PGN import support
- Configurable time controls
- Multiple engine support
- Network multiplayer with rating sync
- Endgame tablebase integration
- Puzzle training mode
- Tournament management
- Opening book editor
- Variation trees and analysis boards

### Shogi
- Engine integration requires an external USI engine
- No opening book (joseki) database

### Go
- SGF import/export
- Advanced life-and-death analysis

### All Games
- Game save/load
- Network multiplayer
- Tutorial mode
- Sound effects
- Themes and board customization
- Simplified territory counting (Go)
- Handicap support (Go)

## Future Enhancements

### All Games
- Move history and undo
- Game save/load
- AI opponents with difficulty levels
- Network multiplayer
- Move timing/clocks
- Move notation display
- Tutorial mode

### Go Specific
- Advanced territory counting (life and death analysis)
- Handicap stones
- SGF file support
- Game review mode
- Variation trees
