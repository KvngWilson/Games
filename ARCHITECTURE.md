# Games Workspace Architecture

## Overview
This document describes the refactored architecture of the Games workspace, emphasizing modularity, code reuse, and extensibility for Chess, Shogi, and Go implementations.

## Architectural Principles

### 1. Separation of Concerns
- **Common Package**: Generic, game-agnostic abstractions and utilities
- **Game Packages**: Game-specific logic and implementations
- **Clear Boundaries**: Well-defined interfaces and abstract classes

### 2. DRY (Don't Repeat Yourself)
- One implementation of rating systems (used by all 3 games)
- Shared timer abstractions (base class with specific implementations)
- Common position base class (extended by game-specific variants)
- Unified engine interface (works with UCI and USI protocols)

### 3. Open/Closed Principle
- Base classes open for extension
- Interfaces closed for modification
- Plugin architecture for engines and timers

### 4. Dependency Inversion
- Games depend on abstractions (interfaces, abstract classes)
- Not on concrete implementations
- Easy to swap implementations for testing

## Package Hierarchy

```
┌──────────────────────────────────────────────────────┐
│                  Games Workspace                     │
├──────────────────────────────────────────────────────┤
│                                                       │
│  ┌────────────┐  ┌────────────┐  ┌────────────┐    │
│  │   Chess    │  │   Shogi    │  │     Go     │    │
│  │  Package   │  │  Package   │  │  Package   │    │
│  └─────┬──────┘  └─────┬──────┘  └─────┬──────┘    │
│        │                │               │           │
│        └────────────────┴───────────────┘           │
│                    │                                 │
│                    ▼                                 │
│  ┌──────────────────────────────────────────────┐  │
│  │         Common Package (Shared)               │  │
│  │  - Position, Color, Timer, Engine            │  │
│  │  - RatingSystem, PlayerProfile, MoveHistory  │  │
│  └──────────────────────────────────────────────┘  │
│                                                      │
└──────────────────────────────────────────────────────┘
```

## Component Architecture

### Core Components Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                     Common Package                              │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐     │
│  │   Position   │  │  BoardGame   │  │   GameEngine     │     │
│  │  (abstract)  │  │  (abstract)  │  │   (interface)    │     │
│  ├──────────────┤  ├──────────────┤  ├──────────────────┤     │
│  │ - row: int   │  │ - gameOver   │  │ - initialize()   │     │
│  │ - col: int   │  │ - moveCount  │  │ - shutdown()     │     │
│  │ - boardSize  │  │              │  │ - getBestMove()  │     │
│  └──────┬───────┘  └──────────────┘  └──────┬───────────┘     │
│         │                                     │                 │
│  ┌──────┴──────┬─────────────┬───────────────┴──────┐          │
│  │             │             │                      │          │
│  ▼             ▼             ▼                      ▼          │
│ Chess     Shogi         Go                  UCI/USI            │
│Position   Position    Position              Engines            │
│                                                                  │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐     │
│  │    Timer     │  │ RatingSystem │  │  PlayerProfile   │     │
│  │  (abstract)  │  │              │  │                  │     │
│  ├──────────────┤  ├──────────────┤  ├──────────────────┤     │
│  │ - start()    │  │ - register() │  │ - name: String   │     │
│  │ - stop()     │  │ - record()   │  │ - wins, losses   │     │
│  │ - getTime()  │  │ - getLeader()│  │ - rating: int    │     │
│  └──────┬───────┘  └──────────────┘  └──────────────────┘     │
│         │                                                       │
│  ┌──────┴──────────────────────┐                              │
│  │                             │                              │
│  ▼                             ▼                              │
│ Fischer                    Byoyomi                            │
│ Timer                      Timer                              │
│ (increment)                (countdown)                        │
│                                                                │
│  ┌──────────────────────────────────────────────┐            │
│  │         MoveHistory (abstract)                │            │
│  ├──────────────────────────────────────────────┤            │
│  │ - addMove(String)                            │            │
│  │ - export()                                   │            │
│  │ - navigate through history                   │            │
│  └──────────────────────────────────────────────┘            │
│                                                                │
└─────────────────────────────────────────────────────────────────┘
```

## Class Hierarchies

### Position Hierarchy
```
Position (abstract base)
│
├─ ChessPosition
│  └─ Supports: "e2e4" → e2, e4 (algebraic notation)
│
├─ ShogiPosition  
│  └─ Supports: "5e" → 5, e (Japanese notation)
│
└─ GoPosition
   └─ Supports: "D4" → D, 4 (Go intersections, skip I)
```

### Timer Hierarchy
```
Timer (abstract base)
│ ├─ playerTimes: long[]
│ ├─ activePlayer: int
│ ├─ start(int): void
│ ├─ stop(): void
│ └─ updateTime(int, long): abstract
│
├─ FischerTimer
│  └─ updateTime() adds increment per move
│      Equation: newTime = oldTime - elapsed + increment
│
└─ ByoyomiTimer
   └─ updateTime() handles byoyomi (countdown) period
       Equation: if time <= 0, enter byoyomi mode
```

### Engine Hierarchy
```
GameEngine (interface)
│ ├─ initialize(): boolean
│ ├─ shutdown(): void
│ ├─ getBestMove(String): String
│ ├─ evaluatePosition(String): int
│ └─ setSearchDepth(int): void
│
├─ UCIEngine (abstract adapter for Chess)
│  ├─ sendCommand(String): void
│  ├─ readUntil(String): String
│  └─ UCI protocol handling
│
└─ USIEngine (abstract adapter for Shogi)
   ├─ sendCommand(String): void
   ├─ readUntil(String): String
   └─ USI protocol handling
```

## Data Flow Diagrams

### Game Initialization Flow
```
1. Create Game Instance
   ├─ Initialize Board (game-specific)
   ├─ Create Timer (FischerTimer or ByoyomiTimer)
   ├─ Load RatingSystem (from ratings.dat)
   ├─ Create PlayerProfiles (with ELO ratings)
   └─ Load GameEngine (optional, implements GameEngine)

2. Validate Setup
   ├─ Check engine ready (if enabled)
   ├─ Verify timer initialized
   └─ Confirm player profiles loaded

3. Start Game Loop
   ├─ Display board
   ├─ Start timer for active player
   └─ Listen for player input
```

### Move Processing Flow
```
Input: Player enters move (e.g., "e2 e4")
   │
   ├─ 1. Parse Move
   │  └─ Convert to internal representation
   │
   ├─ 2. Validate Move
   │  ├─ Check position in bounds
   │  ├─ Verify piece can move that way
   │  └─ Ensure move is legal
   │
   ├─ 3. Execute Move
   │  ├─ Update board state
   │  ├─ Handle captures/promotions
   │  └─ Update MoveHistory
   │
   ├─ 4. Manage Time
   │  ├─ Stop active player timer
   │  ├─ Update time (via Timer.stop())
   │  └─ Start opponent timer
   │
   ├─ 5. Analyze (Optional)
   │  ├─ Convert to notation (FEN/SFEN)
   │  ├─ Query engine for evaluation
   │  └─ Display analysis to player
   │
   ├─ 6. Check Game Status
   │  ├─ Check for checkmate/stalemate
   │  ├─ Verify time hasn't expired
   │  └─ Look for draw conditions
   │
   ├─ 7. Update Ratings (if game ends)
   │  ├─ Determine winner
   │  ├─ Calculate rating change
   │  └─ Save to RatingSystem
   │
   └─ Output: Update display, continue game or end
```

### Rating Calculation Flow
```
Game Ends with Result (WIN/LOSS/DRAW)
   │
   ├─ 1. Lookup current ratings
   │  ├─ Player A: 1600 ELO
   │  └─ Player B: 1550 ELO
   │
   ├─ 2. Calculate expected score
   │  └─ Expected = 1 / (1 + 10^((opponentRating - myRating)/400))
   │      A expects: 0.529 (52.9% chance of winning)
   │      B expects: 0.471 (47.1% chance of winning)
   │
   ├─ 3. Compare actual vs expected
   │  ├─ If A wins: actual=1.0, diff=0.471 (beat expectation by 47.1%)
   │  ├─ If B wins: actual=0.0, diff=-0.529 (lost to underdog)
   │  └─ If draw: actual=0.5, diff varies by K-factor
   │
   ├─ 4. Calculate rating change
   │  └─ Change = K * (actual - expected)
   │      With K=32: A gains 15 points, B gains 16 points
   │
   └─ 5. Update and persist
       ├─ Update in-memory ratings
       └─ Write to ratings.dat
```

## Extension Points

### Adding a New Game

**Step 1**: Create Position class
```java
package Games.NewGame;
import common.Position;

public class NewGamePosition extends Position {
    public NewGamePosition(int row, int col) {
        super(row, col, 8); // or whatever board size
    }
    
    public String toNotation() {
        // Game-specific notation
    }
}
```

**Step 2**: Extend BoardGame
```java
public class NewGame extends BoardGame {
    private NewGamePosition[] positions;
    
    public void start() { /* implementation */ }
    public String getGameState() { /* return SFEN/FEN notation */ }
    public void reset() { /* reset to initial state */ }
}
```

**Step 3**: Choose timer
```java
// For games with increments
Timer timer = new FischerTimer(2, 300000, 5000);

// For games with byoyomi
Timer timer = new ByoyomiTimer(2, 600000, 30000);
```

**Step 4**: Use RatingSystem
```java
RatingSystem ratings = new RatingSystem("newgame_ratings.dat");
ratings.registerPlayer("Player 1");
ratings.recordGameResult("Player 1", "Player 2", 
                        RatingSystem.GameResult.PLAYER1_WIN);
```

### Adding a New Engine Protocol

```java
public class CustomProtocolEngine implements GameEngine {
    @Override
    public boolean initialize() {
        // Start engine process
        // Handshake with protocol
        // Configure options
        return true;
    }
    
    @Override
    public String getBestMove(String position) {
        // Send: "command position" + position
        // Read: engine response
        // Parse: extract move
        return move;
    }
    
    // ... implement other methods
}
```

### Adding a New Time Control

```java
public class BronsteinTimer extends Timer {
    private long delayMs;
    
    public BronsteinTimer(int players, long initial, long delay) {
        super(players, initial);
        this.delayMs = delay;
    }
    
    @Override
    protected void updateTime(int playerIndex, long elapsed) {
        // Bronstein: time only consumed if elapsed > delay
        long consumption = Math.max(0, elapsed - delayMs);
        playerTimes[playerIndex] -= consumption;
    }
}
```

## Design Patterns Used

### 1. **Template Method Pattern**
- `Position`, `Timer`, `MoveHistory` define algorithms
- Subclasses override specific steps
- Example: `Timer.updateTime()` is abstract, implemented by subclasses

### 2. **Strategy Pattern**
- Different timer strategies (Fischer vs Byoyomi)
- Different engine protocols (UCI vs USI)
- Pluggable implementations

### 3. **Factory Pattern**
- Could extend to create game instances based on type
- Rating system acts as factory for calculating ratings

### 4. **Adapter Pattern**
- `UCIEngine` and `USIEngine` adapt different protocols to `GameEngine` interface
- Allows different engines to work with common code

### 5. **Singleton Pattern** (Optional)
- RatingSystem could be singleton per game
- Central registry for player ratings

## Performance Characteristics

### Time Complexity
| Operation | Complexity | Notes |
|-----------|-----------|-------|
| Position creation | O(1) | Simple field initialization |
| Timer update | O(1) | Single player time adjustment |
| Rating calculation | O(1) | Simple arithmetic |
| Engine move query | O(n) | Depends on engine (n = search depth) |
| Move history navigation | O(1) | Array access |

### Space Complexity
| Component | Space | Notes |
|-----------|-------|-------|
| Position | O(1) | Fixed fields |
| Timer | O(p) | p = number of players (typically 2) |
| RatingSystem | O(p) | p = number of registered players |
| MoveHistory | O(m) | m = number of moves in game |

## Testing Strategy

### Unit Testing
```java
// Test Position with algebraic notation
ChessPosition pos = new ChessPosition("e4");
assert pos.getCol() == 4;
assert pos.getRow() == 4;
assert pos.toAlgebraic().equals("e4");

// Test Timer
FischerTimer timer = new FischerTimer(2, 300000, 2000);
timer.start(0);
Thread.sleep(1000);
timer.stop();
long remaining = timer.getRemainingTime(0);
assert remaining < 299000; // Time consumed
assert remaining > 298000;  // But not too much

// Test RatingSystem
RatingSystem ratings = new RatingSystem();
ratings.registerPlayer("Alice", 1600);
ratings.registerPlayer("Bob", 1550);
ratings.recordGameResult("Alice", "Bob", 
    RatingSystem.GameResult.PLAYER1_WIN);
assert ratings.getPlayerRating("Alice") > 1600;
assert ratings.getPlayerRating("Bob") < 1550;
```

### Integration Testing
- Test game initialization with all components
- Verify timer works with game loop
- Confirm rating updates persist

### End-to-End Testing
- Play complete games
- Verify ratings update correctly
- Confirm move history maintains accuracy

## Security Considerations

### Engine Safety
- Validate engine executable path
- Set timeout on engine queries (prevent hanging)
- Isolate engine process (can't access system)

### Data Integrity
- Atomic writes to ratings file
- Validate moves before executing
- Checksums on persisted data

### Input Validation
- Bounds check on position coordinates
- Sanitize notation strings
- Verify player names before storage

## Future Enhancements

### Near-term (v2.0)
- Common Board abstraction
- Shared move validation interface
- Notation converters (PGN, KIFU, SGF to standard format)

### Medium-term (v3.0)
- Network play with synchronized timers
- Tournament management system
- Opening book database abstraction
- Analysis engine aggregator (run multiple engines)

### Long-term (v4.0)
- Cloud synchronization
- Mobile app using common package
- Distributed tournament system
- Machine learning integration

## Conclusion

The refactored architecture provides:
- ✅ **Clear hierarchy**: Abstractions → implementations
- ✅ **Maximum reuse**: Single code path for common features
- ✅ **Easy extension**: Add games without modifying core
- ✅ **Testability**: Mockable interfaces throughout
- ✅ **Maintainability**: Centralized logic reduces bugs

This design supports current games while scaling to future enhancements.
