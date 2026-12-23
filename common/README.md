# Shared game components

The common module contains the contracts and services used by the active games.

| Component          | Responsibility                                               |
| ------------------ | ------------------------------------------------------------ |
| GameSession        | Session action/snapshot contract                             |
| SessionOutcome     | Terminal result and reason                                   |
| MoveClock          | Clock contract implemented by Chess and Shogi                |
| EngineTransport    | Bounded subprocess I/O for UCI and USI                       |
| GameFiles          | Bounded, atomic text file operations                         |
| RatingSystem       | Local Elo, leaderboard and opt-in versioned text persistence |
| GameResultRecorder | At-most-once result publication per session                  |

Chess, Shogi and Go own their respective board models, coordinates, rules and
record codecs. Chess and Shogi implement their own time-control rules because
Fischer increments and byoyomi have different semantics. The common module
does not provide duplicate board models or protocol adapters.

Ratings are separated by game. Configure persistence with
`-Dgames.chess.ratings.path=/path/to/chess-ratings.v1` or
`-Dgames.shogi.ratings.path=/path/to/shogi-ratings.v1`.
Without these properties, ratings are in memory only.
