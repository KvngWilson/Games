// ChessGame.java - Main game class
package Chess;

import java.util.Scanner;
import java.io.IOException;
import Chess.pieces.Bishop;
import Chess.pieces.Knight;
import Chess.pieces.Pawn;
import Chess.pieces.Piece;
import Chess.pieces.Queen;
import Chess.pieces.Rook;

public class ChessGame {
    private Board board;
    private Scanner scanner;
    private Player whitePlayer;
    private Player blackPlayer;
    private Player currentPlayer;
    private boolean gameOver;
    private MoveHistory moveHistory;
    private DrawChecker drawChecker;
    private GameTimer gameTimer;
    private boolean timedGame;
    private String previousBoardFEN;
    
    // New features for engine integration
    private ChessEngine engine;
    private GameAnalysis gameAnalysis;
    private OpeningBook openingBook;
    private RatingSystem ratingSystem;
    private PlayerProfile whiteProfile;
    private PlayerProfile blackProfile;
    private boolean enableEngine;
    private boolean enableAnalysis;
    private boolean useOpeningBook;
    private boolean computerOpponent;
    private Board.Promotion enginePromotion;

    public ChessGame() {
        this(false, 0);
    }

    /**
     * Create a new game with optional timer
     * @param timedGame True for timed game
     * @param timePerPlayerMs Time per player in milliseconds
     */
    public ChessGame(boolean timedGame, long timePerPlayerMs) {
        this.timedGame = timedGame;
        initializeGame(timedGame, timePerPlayerMs);
    }

    private void initializeGame(boolean timedGame, long timePerPlayerMs) {
        board = new Board();
        whitePlayer = new Player(Color.WHITE);
        blackPlayer = new Player(Color.BLACK);
        currentPlayer = whitePlayer;
        gameOver = false;
        moveHistory = new MoveHistory();
        drawChecker = new DrawChecker(moveHistory);
        
        // Initialize new features
        this.enableEngine = false;
        this.enableAnalysis = false;
        this.useOpeningBook = false;
        this.engine = null;
        this.gameAnalysis = null;
        this.openingBook = null;
        this.ratingSystem = new RatingSystem();
        this.whiteProfile = new PlayerProfile("White");
        this.blackProfile = new PlayerProfile("Black");
        
        if (timedGame) {
            // 3 minutes + 2 second increment
            long timeLimitMs = timePerPlayerMs > 0 ? timePerPlayerMs : 3 * 60 * 1000;
            gameTimer = new GameTimer(timeLimitMs, 2000); // 2 second increment
        } else {
            gameTimer = null;
        }
        
        previousBoardFEN = board.getFEN();
        drawChecker.recordInitialPosition(board.getRepetitionKey());
    }

    public void start() {
        start(new Scanner(System.in));
    }

    public void start(Scanner inputScanner) {
        scanner = inputScanner;

        System.out.println("Welcome to Java Chess!");
        System.out.println("Enter moves in format: e2 e4");
        System.out.println("Type 'quit' to exit, 'resign' to resign, 'draw' to offer draw");
        if (timedGame && gameTimer != null) {
            System.out.println("Type 'time' to see remaining time");
        }

        if (timedGame && gameTimer != null) {
            gameTimer.start(Color.WHITE);
        }

        while (!gameOver) {
            board.printBoard();
            
            // Display move history
            if (!moveHistory.getAllMoves().isEmpty()) {
                System.out.println("Move history: " + moveHistory.getPGNNotation());
            }
            
            System.out.println("\n" + currentPlayer.getColor() + "'s turn");
            
            // Display timer if enabled
            if (timedGame && gameTimer != null) {
                System.out.println("White: " + gameTimer.getFormattedRemainingTime(Color.WHITE) + 
                                 " | Black: " + gameTimer.getFormattedRemainingTime(Color.BLACK));
                
                // Check for timeout
                if (gameTimer.isTimeExpired(currentPlayer.getColor())) {
                    board.printBoard();
                    Color winner = currentPlayer.getColor() == Color.WHITE ? Color.BLACK : Color.WHITE;
                    System.out.println(currentPlayer.getColor() + " ran out of time! " + winner + " wins!");
                    gameOver = true;
                    break;
                }
            }
            
            // Display draw conditions
            System.out.println(drawChecker.getDrawStatus());

            System.out.print("Enter your move: ");
            String input;
            enginePromotion = null;
            if (computerOpponent && currentPlayer.getColor() == Color.BLACK) {
                String best = getEngineMove();
                if (best == null || !best.matches("[a-h][1-8][a-h][1-8][qrbn]?")) {
                    System.out.println("Engine could not provide a move; game aborted.");
                    break;
                }
                if (best.length() == 5) enginePromotion = switch (best.charAt(4)) {
                    case 'r' -> Board.Promotion.ROOK; case 'b' -> Board.Promotion.BISHOP;
                    case 'n' -> Board.Promotion.KNIGHT; default -> Board.Promotion.QUEEN;
                };
                input = best.substring(0,2) + " " + best.substring(2,4);
                System.out.println(input);
                if (!board.isLegalMove(new Position(input.substring(0,2)),new Position(input.substring(3,5)))
                    || board.getPiece(new Position(input.substring(0,2))).getColor() != Color.BLACK) {
                    System.out.println("Engine returned an illegal move; game aborted.");
                    break;
                }
            } else {
                if (!scanner.hasNextLine()) break;
                input = scanner.nextLine().trim().toLowerCase(java.util.Locale.ROOT);
            }

            if (gameTimer != null && gameTimer.isTimeExpired(currentPlayer.getColor())) {
                timeout();
                break;
            }
            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Game ended by player.");
                break;
            }

            if (input.equalsIgnoreCase("resign")) {
                if (gameTimer != null) {
                    gameTimer.pause();
                }
                System.out.println(currentPlayer.getColor() + " resigns! " + 
                                 (currentPlayer.getColor() == Color.WHITE ? Color.BLACK : Color.WHITE) + " wins!");
                gameOver = true;
                break;
            }

            if (input.equalsIgnoreCase("draw")) {
                if (drawChecker.isDrawByRule()) {
                    System.out.println("Draw claimed."); gameOver = true; break;
                }
                if (computerOpponent) { System.out.println("Computer draw agreement unavailable."); continue; }
                System.out.print("Opponent accepts draw? (y/n): ");
                if (scanner.hasNextLine() && scanner.nextLine().trim().equalsIgnoreCase("y")) {
                    if (gameTimer != null && gameTimer.isTimeExpired(currentPlayer.getColor())) timeout();
                    else { System.out.println("Draw agreed."); gameOver = true; }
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
                System.out.println(moveHistory.getPGNNotation());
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

                if (makeMove(from, to)) {

                    Color opponent = (currentPlayer.getColor() == Color.WHITE) ? Color.BLACK : Color.WHITE;

                    // Mate has priority over automatic draw conditions.
                    if (isCheckmate(opponent)) {
                        board.printBoard();
                        System.out.println("Checkmate! " + currentPlayer.getColor() + " wins!");
                        gameOver = true;
                    } else if (isStalemate(opponent) || drawChecker.isFivefoldRepetition() || drawChecker.isSeventyFiveMoveRuleDraw()) {
                        board.printBoard();
                        System.out.println("Automatic draw.");
                        gameOver = true;
                    } else {
                        switchPlayer();
                        // Start timer for next player
                        if (gameTimer != null) {
                            gameTimer.start(currentPlayer.getColor());
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("Invalid move: " + e.getMessage());
            }
        }

        if (gameTimer != null) gameTimer.pause();
    }

    private boolean makeMove(Position from, Position to) {
        Piece piece = board.getPiece(from);

        if (piece == null) {
            System.out.println("No piece at " + from);
            return false;
        }

        if (piece.getColor() != currentPlayer.getColor()) {
            System.out.println("That's not your piece!");
            return false;
        }

        // Capture opponent's piece if present
        Piece capturedPiece = board.getCapturedPiece(from, to);

        if (!board.isLegalMove(from, to)) return false;
        Board.Promotion promotion = piece instanceof Pawn pawn && pawn.shouldPromote(to) ? (enginePromotion != null ? enginePromotion : choosePromotion()) : Board.Promotion.QUEEN;
        if (gameTimer != null && !gameTimer.completeMove(currentPlayer.getColor())) {
            timeout();
            return false;
        }
        if (board.movePiece(from, to, promotion)) {
            // Create move record
            Move move = new Move(from, to, piece, capturedPiece);
            moveHistory.addMove(move);
            
            
            // Update draw checker with new position
            String currentBoardFEN = board.getFEN();
            drawChecker.updateAfterMove(move, board.getRepetitionKey());
            previousBoardFEN = currentBoardFEN;
            
            return true;
        }

        return false;
    }

    private void timeout() {
        gameOver = true;
        if (gameTimer != null) gameTimer.pause();
        System.out.println(currentPlayer.getColor() + " ran out of time! " +
            (currentPlayer.getColor() == Color.WHITE ? Color.BLACK : Color.WHITE) + " wins!");
    }

    private Board.Promotion choosePromotion() {
        System.out.print("Promote pawn to (Q/R/B/N): ");
        if (!scanner.hasNextLine()) return Board.Promotion.QUEEN;
        return switch (scanner.nextLine().trim().toUpperCase(java.util.Locale.ROOT)) {
            case "R" -> Board.Promotion.ROOK; case "B" -> Board.Promotion.BISHOP;
            case "N" -> Board.Promotion.KNIGHT; default -> Board.Promotion.QUEEN;
        };
    }

    private void switchPlayer() {
        currentPlayer = (currentPlayer == whitePlayer) ? blackPlayer : whitePlayer;
    }

    /**
     * Get the move history of the game
     */
    public MoveHistory getMoveHistory() {
        return moveHistory;
    }

    /**
     * Get the draw checker
     */
    public DrawChecker getDrawChecker() {
        return drawChecker;
    }

    /**
     * Get the game timer
     */
    public GameTimer getGameTimer() {
        return gameTimer;
    }

    /**
     * Get game statistics and information
     */
    public String getGameInfo() {
        StringBuilder info = new StringBuilder();
        info.append("=== Game Information ===\n");
        info.append("Total moves: ").append(moveHistory.getTotalMoves()).append("\n");
        info.append("Full move number: ").append(moveHistory.getFullMoveNumber()).append("\n");
        
        if (gameTimer != null) {
            info.append("White time: ").append(gameTimer.getFormattedRemainingTime(Color.WHITE)).append("\n");
            info.append("Black time: ").append(gameTimer.getFormattedRemainingTime(Color.BLACK)).append("\n");
        }
        
        info.append("50-move rule halfmoves: ").append(drawChecker.getHalfmovesSinceCaptureOrPawn()).append("/100\n");
        info.append("Move history:\n").append(moveHistory.getPGNNotation());
        
        return info.toString();
    }

    private boolean isCheckmate(Color color) {
        // Simplified checkmate detection
        return board.isInCheck(color) && !hasLegalMoves(color);
    }

    private boolean isStalemate(Color color) {
        return !board.isInCheck(color) && !hasLegalMoves(color);
    }

    private boolean hasLegalMoves(Color color) {
        return board.hasLegalMoves(color);
    }

    /**
     * Initialize chess engine for analysis and computer play
     */
    public boolean initializeEngine() {
        try {
            if (engine == null) {
                engine = new ChessEngine();
                gameAnalysis = new GameAnalysis(engine, moveHistory);
                enableEngine = true;
                return true;
            }
            return true;
        } catch (IOException e) {
            System.err.println("Failed to initialize engine: " + e.getMessage());
            enableEngine = false;
            return false;
        }
    }

    /**
     * Initialize opening book
     */
    public boolean initializeOpeningBook() {
        try {
            if (openingBook == null) {
                openingBook = new OpeningBook("./database");
                if (openingBook.loadOpeningBook()) {
                    useOpeningBook = true;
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
    public String getEngineMove() {
        if (!enableEngine || engine == null) {
            return null;
        }

        try {
            String fen = board.getFEN();
            return engine.getBestMoveWithTime(fen);
        } catch (IOException e) {
            System.err.println("Error getting engine move: " + e.getMessage());
            return null;
        }
    }

    /**
     * Get opening suggestion
     */
    public OpeningBook.Opening getSuggestedOpening() {
        if (!useOpeningBook || openingBook == null) {
            return null;
        }

        String moveSequence = moveHistory.getPGNNotation();
        return openingBook.findClosestOpening(moveSequence);
    }

    /**
     * Analyze current position
     */
    public GameAnalysis.PositionAnalysis analyzeCurrentPosition() {
        if (!enableEngine || gameAnalysis == null) {
            return null;
        }

        return gameAnalysis.analyzePosition(board.getFEN());
    }

    /**
     * Enable/disable engine analysis
     */
    public void setEngineAnalysisEnabled(boolean enabled) {
        this.enableAnalysis = enabled;
    }

    /**
     * Get player rating
     */
    public int getPlayerRating(String playerName) {
        return ratingSystem.getPlayerRating(playerName);
    }

    /**
     * Record game result for rating
     */
    public void recordGameResult(RatingSystem.GameResult result) {
        ratingSystem.recordGameResult(
            whiteProfile.getPlayerName(),
            blackProfile.getPlayerName(),
            result);
    }

    /**
     * Set player profiles
     */
    public void setPlayerNames(String whiteName, String blackName) {
        whiteProfile = new PlayerProfile(whiteName);
        blackProfile = new PlayerProfile(blackName);
        ratingSystem.registerPlayer(whiteName, whiteProfile.getEloRating());
        ratingSystem.registerPlayer(blackName, blackProfile.getEloRating());
    }

    /**
     * Get leaderboard
     */
    public String getLeaderboard() {
        return ratingSystem.getLeaderboard();
    }

    /**
     * Shutdown engine
     */
    public void shutdown() {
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
        if (whiteName.isEmpty()) whiteName = "White";
        
        System.out.print("Enter Black player name (default: Black): ");
        String blackName = scanner.nextLine().trim();
        if (blackName.isEmpty()) blackName = "Black";
        
        game.setPlayerNames(whiteName, blackName);
        
        // Start game
        try {
            if (gameMode == 3) {
                if (!game.enableEngine) { System.out.println("Analysis requires an available engine."); return; }
                System.out.print("Enter FEN (blank for initial position): ");
                String fen = scanner.nextLine().trim();
                if (!fen.isEmpty()) game.board = Board.fromFEN(fen);
                var analysis = game.analyzeCurrentPosition();
                if (analysis != null) System.out.println("Evaluation: " + analysis.scoreCP + " Best move: " + analysis.bestMove);
            } else {
                if (gameMode == 2 && !game.enableEngine) { System.out.println("Computer opponent requires an available engine."); return; }
                game.computerOpponent = gameMode == 2;
                game.start(scanner);
            }
        } finally { game.shutdown(); }
        
        // Print final game information
        System.out.println("\n" + game.getGameInfo());
        
        if (game.ratingSystem != null) {
            System.out.println("\n" + game.getLeaderboard());
        }
        
        // Cleanup
        game.shutdown();
    }
}