# Architecture

## Module ownership

| Module   | Responsibility                                                                                                   |
| -------- | ---------------------------------------------------------------------------------------------------------------- |
| common   | Session and clock contracts, result recorder, local rating implementation, engine transport, game files          |
| Chess    | Chess board, legal moves, session, FEN, native records, UCI adapter, analysis, CLI/Swing                         |
| Shogi    | Shogi board, captured hands, drops, promotion, repetition, session, SFEN, records, USI adapter, CLI/Swing        |
| Go       | Board, ko, captures, territory/area scoring, session, SGF subset, records, CLI/Swing                             |
| launcher | Unified GUI/CLI entry point and read-only record replay                                                          |

```
GUI / CLI
      |
      v
game-specific session ---- clock, terminal outcome
      |
      v
board and rule checks ----- move history / record
      |
      +---- immutable or isolated snapshots -> analysis/presentation
```

Sessions serialize Chess and Shogi move submission, own turn order and terminal result, and invoke the clock before committing a validated action. Go separates play and negotiated scoring. Board APIs remain available for analysis and fixtures; direct board mutation is not a game command. Controllers access isolated board/hand snapshots and read-only history queries. Sessions own mutable game state; turn order and terminal decisions are never duplicated in controllers.

The shared game result recorder is idempotent per session and publishes to a single local rating service. Player ratings and statistics have one source of truth, with an independent store per game. The active Chess and Shogi clocks implement the MoveClock contract while preserving their game-specific semantics.

Chess/Shogi engine startup and GUI evaluation use Swing workers; closing/canceling terminates or invalidates engine processes. Chess analysis caches the successfully searched history prefix; positions and move history are supplied to the worker rather than read live. External engines use bounded reads/writes and daemon I/O threads.

## Persistence

Native records are textual, versioned and bounded by GameFiles. Decoders replay legal actions; a terminal record is checked against derived results where possible. External adjudications (e.g. timeout) are recorded facts that cannot be authenticated from move history alone. Native records are not a complete database or full tournament record. FEN and SFEN are position codecs. The SGF subset does not preserve negotiated scoring or resume operations; use the native Go format for these games.

## Future platform work

Online game infrastructure, authenticated players, authoritative remote sessions, database persistence, Glicko-2, matchmaking and distributed analysis are separate Phase II+ projects. The present release remains a local application.
