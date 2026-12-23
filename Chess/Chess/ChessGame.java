// ChessGame.java - Main game class
package Chess;

import java.util.Scanner;
import common.RatingSystem;
import java.io.IOException;
import Chess.pieces.Pawn;
import Chess.pieces.Piece;

public class ChessGame {
    private final ChessSession session;
    private Scanner scanner;
    private final GameTimer gameTimer;

    // New features for engine integration
    private ChessEngine engine;
    private GameAnalysis gameAnalysis;
    private OpeningBook openingBook;
    private final RatingSystem ratingSystem = RatingSystem.forGame("chess");
    private final common.GameResultRecorder resultRecorder = new common.GameResultRecorder();
    private String whiteName = "White";
    private String blackName = "Black";
    private boolean computerOpponent;
    private Board.Promotion enginePromotion;

    public ChessGame(boolean timedGame, long timePerPlayerMs) {
        gameTimer = timedGame ? new GameTimer(timePerPlayerMs > 0 ? timePerPlayerMs : 180_000, 2_000) : null;
        session = new ChessSession(gameTimer);
    }

    public void start(Scanner inputScanner) {
        scanner = inputScanner;

        System.out.println("Welcome to Java Chess!");
        System.out.println("Enter moves in format: e2 e4");
        System.out.println("Type 'quit' to exit, 'resign' to resign, 'draw' to offer draw");
        if (gameTimer != null) {
            System.out.println("Type 'time' to see remaining time");
        }

        if (gameTimer != null) {
            session.startClock();
        }

        while (!session.isFinished()) {
            Board board = session.snapshot();
            board.printBoard();

            // Display move history
            if (!session.history().isEmpty()) {
                System.out.println("Move history: " + session.pgn());
            }

            System.out.println("\n" + session.nextPlayer() + "'s turn");

            // Display timer if enabled
            if (gameTimer != null) {
                System.out.println("White: " + gameTimer.getFormattedRemainingTime(Color.WHITE) +
                        " | Black: " + gameTimer.getFormattedRemainingTime(Color.BLACK));

                // Check for timeout
                if (gameTimer.expired(session.nextPlayer())) {
                    timeout();
                    break;
                }
            }

            // Display draw conditions
            System.out.println(session.drawStatus());
            if (!session.history().isEmpty()) {
                var opening = getSuggestedOpening();
                if (opening != null)
                    System.out.println("Opening: " + opening.name + " (" + opening.ecoCode + ")");
            }

            System.out.print("Enter your move: ");
            String input;
            enginePromotion = null;
            if (computerOpponent && session.nextPlayer() == Color.BLACK) {
                String best = getEngineMove();
                if (best == null || !best.matches("[a-h][1-8][a-h][1-8][qrbn]?")) {
                    System.out.println("Engine could not provide a move; game aborted.");
                    break;
                }
                if (best.length() == 5)
                    enginePromotion = switch (best.charAt(4)) {
                        case 'r' -> Board.Promotion.ROOK;
                        case 'b' -> Board.Promotion.BISHOP;
                        case 'n' -> Board.Promotion.KNIGHT;
                        default -> Board.Promotion.QUEEN;
                    };
                input = best.substring(0, 2) + " " + best.substring(2, 4);
                System.out.println(input);
                if (!board.isLegalMove(new Position(input.substring(0, 2)), new Position(input.substring(3, 5)))
                        || board.getPiece(new Position(input.substring(0, 2))).getColor() != Color.BLACK) {
                    System.out.println("Engine returned an illegal move; game aborted.");
                    break;
                }
            } else {
                if (!scanner.hasNextLine())
                    break;
                input = scanner.nextLine().trim().toLowerCase(java.util.Locale.ROOT);
            }

            if (gameTimer != null && gameTimer.expired(session.nextPlayer())) {
                timeout();
                break;
            }
            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Game ended by player.");
                break;
            }

            if (input.equalsIgnoreCase("resign")) {
                System.out.println(session.nextPlayer() + " resigns! " +
                        (session.nextPlayer() == Color.WHITE ? Color.BLACK : Color.WHITE) + " wins!");
                session.finish(session.nextPlayer() == Color.WHITE ? Color.BLACK : Color.WHITE,
                        common.SessionOutcome.Reason.RESIGNATION);

                break;
            }

            if (input.equalsIgnoreCase("draw")) {
                if (session.canClaimDraw()) {
                    System.out.println("Draw claimed.");
                    session.finish(null, common.SessionOutcome.Reason.CLAIM);
                    break;
                }
                if (computerOpponent) {
                    System.out.println("Computer draw agreement unavailable.");
                    continue;
                }
                System.out.print("Opponent accepts draw? (y/n): ");
                if (scanner.hasNextLine() && scanner.nextLine().trim().equalsIgnoreCase("y")) {
                    if (gameTimer != null && gameTimer.expired(session.nextPlayer()))
                        timeout();
                    else {
                        System.out.println("Draw agreed.");
                        session.finish(null, common.SessionOutcome.Reason.AGREEMENT);
                    }
                    break;
                }
                continue;
            }

            if (input.equalsIgnoreCase("time") && gameTimer != null) {
                System.out.println("White: " + gameTimer.getFormattedRemainingTime(Color.WHITE) +
                        " | Black: " + gameTimer.getFormattedRemainingTime(Color.BLACK));
                continue;
            }

            if (input.equalsIgnoreCase("history")) {
                System.out.println(session.pgn());
                continue;
            }

            try {
                String[] parts = input.split("\\s+");
                if (parts.length != 2) {
                    System.out.println("Invalid format! Use: e2 e4");
                    continue;
                }

                Position from = new Position(parts[0]);
                Position to = new Position(parts[1]);

                if (makeMove(from, to) && session.isFinished()) {
                    session.snapshot().printBoard();
                    System.out.println("Game ended: " + session.outcome());
                }
            } catch (Exception e) {
                System.out.println("Invalid move: " + e.getMessage());
            }
        }

        if (gameTimer != null)
            gameTimer.endClock();
        if (!computerOpponent)
            resultRecorder.record(session.outcome(), Color.WHITE, ratingSystem, whiteName, blackName);
        String recordPath = System.getProperty("games.record.path");
        if (recordPath != null)
            try {
                ChessRecord.save(java.nio.file.Path.of(recordPath), session);
            } catch (java.io.IOException ex) {
                System.err.println("Cannot save game: " + ex.getMessage());
            }

    }

    private boolean makeMove(Position from, Position to) {
        Board board = session.snapshot();
        Piece piece = board.getPiece(from);

        if (piece == null) {
            System.out.println("No piece at " + from);
            return false;
        }

        if (piece.getColor() != session.nextPlayer()) {
            System.out.println("That's not your piece!");
            return false;
        }

        if (!board.isLegalMove(from, to))
            return false;
        Board.Promotion promotion = piece instanceof Pawn pawn && pawn.shouldPromote(to)
                ? (enginePromotion != null ? enginePromotion : choosePromotion())
                : Board.Promotion.QUEEN;
        var result = session.submit(new ChessSession.Action(session.nextPlayer(), from, to, promotion));
        if (result == ChessSession.Result.EXPIRED)
            timeout();
        return result == ChessSession.Result.ACCEPTED;
    }

    public java.util.List<Move> history() {
        return session.history();
    }

    private void timeout() {

        session.finish(session.nextPlayer() == Color.WHITE ? Color.BLACK : Color.WHITE,
                common.SessionOutcome.Reason.TIMEOUT);
        System.out.println(session.nextPlayer() + " ran out of time! " +
                (session.nextPlayer() == Color.WHITE ? Color.BLACK : Color.WHITE) + " wins!");
    }

    private Board.Promotion choosePromotion() {
        System.out.print("Promote pawn to (Q/R/B/N): ");
        if (!scanner.hasNextLine())
            return Board.Promotion.QUEEN;
        return switch (scanner.nextLine().trim().toUpperCase(java.util.Locale.ROOT)) {
            case "R" -> Board.Promotion.ROOK;
            case "B" -> Board.Promotion.BISHOP;
            case "N" -> Board.Promotion.KNIGHT;
            default -> Board.Promotion.QUEEN;
        };
    }

    /**
     * Get game statistics and information
     */
    private String getGameInfo() {
        StringBuilder info = new StringBuilder();
        info.append("=== Game Information ===\n");
        info.append("Total moves: ").append(session.history().size()).append("\n");
        info.append("Full move number: ").append(session.snapshot().fullmoveNumber()).append("\n");

        if (gameTimer != null) {
            info.append("White time: ").append(gameTimer.getFormattedRemainingTime(Color.WHITE)).append("\n");
            info.append("Black time: ").append(gameTimer.getFormattedRemainingTime(Color.BLACK)).append("\n");
        }

        info.append("50-move rule halfmoves: ").append(session.snapshot().halfmoveClock()).append("/100\n");
        info.append("Move history:\n").append(session.pgn());

        return info.toString();
    }

    /**
     * Initialize chess engine for analysis and computer play
     */
    private boolean initializeEngine() {
        try {
            if (engine == null) {
                engine = new ChessEngine();
                gameAnalysis = new GameAnalysis(engine);
                return true;
            }
            return true;
        } catch (IOException e) {
            System.err.println("Failed to initialize engine: " + e.getMessage());
            return false;
        }
    }

    /**
     * Initialize opening book
     */
    private boolean initializeOpeningBook() {
        try {
            if (openingBook == null) {
                OpeningBook book = new OpeningBook("./database");
                if (book.loadOpeningBook()) {
                    openingBook = book;
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            System.err.println("Failed to initialize opening book: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get computer move using engine
     */
    private String getEngineMove() {
        if (engine == null) {
            return null;
        }

        try {
            String fen = session.snapshot().getFEN();
            return engine.getBestMoveWithTime(fen);
        } catch (IOException e) {
            System.err.println("Error getting engine move: " + e.getMessage());
            return null;
        }
    }

    /**
     * Get opening suggestion
     */
    private OpeningBook.Opening getSuggestedOpening() {
        if (openingBook == null) {
            return null;
        }

        String moveSequence = session.pgn();
        return openingBook.findClosestOpening(moveSequence);
    }

    /**
     * Analyze current position
     */
    private GameAnalysis.PositionAnalysis analyzePosition(String fen) {
        if (gameAnalysis == null) {
            return null;
        }

        return gameAnalysis.analyzePosition(fen);
    }

    private void setPlayerNames(String whiteName, String blackName) {
        this.whiteName = whiteName;
        this.blackName = blackName;
        ratingSystem.registerPlayer(whiteName);
        ratingSystem.registerPlayer(blackName);
    }

    /**
     * Get leaderboard
     */
    private String getLeaderboard() {
        return ratingSystem.getLeaderboard();
    }

    /**
     * Shutdown engine
     */
    private void shutdown() {
        if (engine != null) {
            engine.shutdown();
        }
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            configureAndRun(scanner);
        } catch (java.util.NoSuchElementException e) {
            System.out.println("Input ended.");
        }
    }

    private static void configureAndRun(Scanner scanner) {
        System.out.println("╔════════════════════════════════════════╗");
        System.out.println("║          Java Chess Game v3.0          ║");
        System.out.println("║    With Engine Integration & Analysis   ║");
        System.out.println("╚════════════════════════════════════════╝");

        // Game mode selection
        System.out.print("\nGame Mode:\n");
        System.out.print("1. Human vs Human\n");
        System.out.print("2. Human vs Computer\n");
        System.out.print("3. Analyze Game\n");
        System.out.print("Select mode (1-3): ");
        int gameMode = 1;
        try {
            gameMode = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            gameMode = 1;
        }

        // Time control
        System.out.print("\nEnable timed game? (y/n): ");
        String timedChoice = scanner.nextLine().trim().toLowerCase();
        boolean timedGame = timedChoice.equals("y");
        long timePerPlayerMs = 0;

        if (timedGame) {
            System.out.print("Enter time per player in minutes (default 3): ");
            try {
                int minutes = Integer.parseInt(scanner.nextLine().trim());
                timePerPlayerMs = Math.max(1, minutes) * 60_000L;
            } catch (NumberFormatException e) {
                timePerPlayerMs = 3 * 60 * 1000;
            }
        }

        // Create game
        ChessGame game = new ChessGame(timedGame, timePerPlayerMs);

        // Setup features based on game mode
        if (gameMode == 2 || gameMode == 3) {
            System.out.print("\nInitializing Stockfish engine...");
            if (game.initializeEngine()) {
                System.out.println(" ✓");
            } else {
                System.out.println(" ✗ (engine not available)");
            }
        }

        if (gameMode != 3) {
            System.out.print("Load opening book? (y/n): ");
            if (scanner.nextLine().trim().toLowerCase().equals("y")) {
                System.out.print("Loading opening book...");
                if (game.initializeOpeningBook()) {
                    System.out.println(" ✓");
                } else {
                    System.out.println(" ✗");
                }
            }
        }

        // Player names
        System.out.print("Enter White player name (default: White): ");
        String whiteName = scanner.nextLine().trim();
        if (whiteName.isEmpty())
            whiteName = "White";

        System.out.print("Enter Black player name (default: Black): ");
        String blackName = scanner.nextLine().trim();
        if (blackName.isEmpty())
            blackName = "Black";

        game.setPlayerNames(whiteName, blackName);

        // Start game
        try {
            if (gameMode == 3) {
                if (game.engine == null) {
                    System.out.println("Analysis requires an available engine.");
                    return;
                }
                System.out.print("Enter FEN (blank for initial position): ");
                String fen = scanner.nextLine().trim();
                fen = fen.isEmpty() ? game.session.snapshot().getFEN() : Board.fromFEN(fen).getFEN();
                var analysis = game.analyzePosition(fen);
                if (analysis != null)
                    System.out.println("Evaluation: " + analysis.scoreCP + " Best move: " + analysis.bestMove);
            } else {
                if (gameMode == 2 && game.engine == null) {
                    System.out.println("Computer opponent requires an available engine.");
                    return;
                }
                game.computerOpponent = gameMode == 2;
                game.start(scanner);
            }
        } finally {
            game.shutdown();
        }

        // Print final game information
        System.out.println("\n" + game.getGameInfo());

        System.out.println("\n" + game.getLeaderboard());

    }
}
