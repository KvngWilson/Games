# Common Package - Refactored Game Components

## Overview
This package contains refactored, modular components shared across Chess, Shogi, and Go implementations. The refactoring improves code reusability and maintainability.

## Package Structure

```
common/
├── Position.java               # Base position class for all games
├── Color.java                  # Generic color enum
├── BoardGame.java              # Abstract base class for board games
├── GameEngine.java             # Interface for game engines
├── Timer.java                  # Abstract timer base class
├── FischerTimer.java           # Fischer time control (Chess)
├── ByoyomiTimer.java           # Byoyomi time control (Shogi/Go)
├── RatingSystem.java           # Generic ELO rating system
├── PlayerProfile.java          # Player statistics tracker
├── MoveHistory.java            # Abstract move history
├── chess/
│   ├── ChessPosition.java      # Chess-specific position
│   └── UCIEngine.java          # UCI protocol adapter
├── shogi/
│   ├── ShogiPosition.java      # Shogi-specific position
│   └── USIEngine.java          # USI protocol adapter
└── go/
    └── GoPosition.java          # Go-specific position
```

## Key Improvements

### 1. Code Reusability
- **Position**: Base class with game-specific extensions
- **Timer**: Abstract class with Fischer and Byoyomi implementations
- **RatingSystem**: Single implementation for all games

### 2. Consistency
- Unified interfaces for engines (GameEngine)
- Standard timer API across games
- Common color representation

### 3. Extensibility
- Easy to add new games
- Protocol adapters for different engine types
- Pluggable time control systems

### 4. Maintainability
- Single source of truth for common logic
- Reduced code duplication
- Clear separation of concerns

## Usage Examples

### Position
```java
// Chess
ChessPosition pos = new ChessPosition("e4");
String algebraic = pos.toAlgebraic(); // "e4"

// Shogi
ShogiPosition pos = new ShogiPosition(4, 4);
String notation = pos.toAlgebraic(); // "5e"

// Go
GoPosition pos = new GoPosition(3, 3, 19);
String go = pos.toGoNotation(); // "D4"
```

### Timer
```java
// Fischer timer (Chess)
FischerTimer timer = new FischerTimer(2, 180000, 2000); // 3min + 2sec
timer.start(0); // Start for player 0
// ... player moves
timer.stop();

// Byoyomi timer (Shogi)
ByoyomiTimer timer = new ByoyomiTimer(2, 600000, 30000); // 10min + 30sec
timer.start(0);
boolean inByoyomi = timer.isInByoyomi(0);
```

### Engine
```java
// Any game engine implementing GameEngine interface
GameEngine engine = new StockfishEngine("/path/to/stockfish");
engine.initialize();
engine.setSearchDepth(20);
String move = engine.getBestMove("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");
int eval = engine.evaluatePosition("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");
engine.shutdown();
```

### Rating System
```java
RatingSystem ratings = new RatingSystem("chess_ratings.dat");
ratings.registerPlayer("Alice", 1600);
ratings.registerPlayer("Bob", 1550);
ratings.recordGameResult("Alice", "Bob", RatingSystem.GameResult.PLAYER1_WIN);
System.out.println(ratings.getLeaderboard());
```

## Migration Guide

### For Existing Code

1. **Import common package**:
   ```java
   import common.*;
   import common.chess.*; // or common.shogi.*, common.go.*
   ```

2. **Replace Position classes**:
   - Chess: `Chess.Position` → `common.chess.ChessPosition`
   - Shogi: `Shogi.Position` → `common.shogi.ShogiPosition`
   - Go: `Go.Position` → `common.go.GoPosition`

3. **Replace Timer classes**:
   - `Chess.GameTimer` → `common.FischerTimer`
   - `Shogi.GameTimer` → `common.ByoyomiTimer`

4. **Replace RatingSystem**:
   - All games use `common.RatingSystem`

5. **Update Engine classes**:
   - Make them implement `common.GameEngine`
   - Extend `common.chess.UCIEngine` or `common.shogi.USIEngine`

## Benefits

### Before Refactoring
- 3 separate Position classes (~50 lines each) = 150 lines
- 2 separate GameTimer classes (~180 lines each) = 360 lines
- 2 separate RatingSystem classes (~200 lines each) = 400 lines
- **Total: ~910 lines of duplicated code**

### After Refactoring
- 1 base Position class (~60 lines) + 3 specialized (~50 lines each) = 210 lines
- 1 base Timer (~120 lines) + 2 implementations (~50 lines each) = 220 lines
- 1 RatingSystem (~200 lines) = 200 lines
- **Total: ~630 lines (30% reduction)**

### Additional Benefits
- ✅ Easier to fix bugs (single source)
- ✅ Consistent behavior across games
- ✅ Faster development of new features
- ✅ Better testability
- ✅ Clearer code organization

## Testing

All common classes include unit tests in `common/test/`:
- `PositionTest.java`
- `TimerTest.java`
- `RatingSystemTest.java`
- `EngineTest.java`

Run tests:
```bash
cd Games
./run-tests.sh common
```

## Future Enhancements

1. **Move Validation**: Common interface for move validation
2. **Board Representation**: Abstract board class
3. **Game State**: Common game state management
4. **Notation Converters**: Standard notation conversion utilities
5. **Network Play**: Common multiplayer infrastructure
