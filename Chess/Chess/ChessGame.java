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
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);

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
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Game ended by player.");
                break;
            }

            if (input.equalsIgnoreCase("resign")) {
                if (gameTimer != null) {
                    gameTimer.stop();
                }
                System.out.println(currentPlayer.getColor() + " resigns! " + 
                                 (currentPlayer.getColor() == Color.WHITE ? Color.BLACK : Color.WHITE) + " wins!");
                gameOver = true;
                break;
            }

            if (input.equalsIgnoreCase("draw")) {
                System.out.println("Draw offer (normally opponent would accept/decline, accepting for demo)");
                gameOver = true;
                break;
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
                String[] parts = input.split(" ");
                if (parts.length != 2) {
                    System.out.println("Invalid format! Use: e2 e4");
                    continue;
                }

                Position from = new Position(parts[0]);
                Position to = new Position(parts[1]);

                if (makeMove(from, to)) {
                    // Stop the timer for the current player and add increment
                    if (gameTimer != null) {
                        gameTimer.stop();
                    }

                    Color opponent = (currentPlayer.getColor() == Color.WHITE) ? Color.BLACK : Color.WHITE;

                    // Check for draws (50-move rule, threefold repetition)
                    if (drawChecker.isThreefoldRepetition()) {
                        board.printBoard();
                        System.out.println("Threefold repetition! Game drawn.");
                        gameOver = true;
                    } else if (drawChecker.isFiftyMoveRuleDraw()) {
                        board.printBoard();
                        System.out.println("50-move rule! Game drawn.");
                        gameOver = true;
                    } else if (isCheckmate(opponent)) {
                        board.printBoard();
                        System.out.println("Checkmate! " + currentPlayer.getColor() + " wins!");
                        gameOver = true;
                    } else if (isStalemate(opponent)) {
                        board.printBoard();
                        System.out.println("Stalemate! Game drawn.");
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

        scanner.close();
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
        Piece capturedPiece = board.getPiece(to);

        if (board.movePiece(from, to)) {
            // Create move record
            Move move = new Move(from, to, piece, capturedPiece);
            moveHistory.addMove(move);
            
            // Handle pawn promotion
            if (piece instanceof Pawn) {
                Pawn pawn = (Pawn) piece;
                if (pawn.shouldPromote(to)) {
                    promotePawn(to);
                }
            }
            
            // Update draw checker with new position
            String currentBoardFEN = board.getFEN();
            drawChecker.updateAfterMove(move, currentBoardFEN);
            previousBoardFEN = currentBoardFEN;
            
            return true;
        }

        return false;
    }

    private void promotePawn(Position position) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Promote pawn to (Q/R/B/N): ");
            String choice = scanner.nextLine().toUpperCase();

            Piece newPiece = null;
            switch (choice) {
                case "Q":
                    newPiece = new Queen(currentPlayer.getColor());
                    break;
                case "R":
                    newPiece = new Rook(currentPlayer.getColor());
                    break;
                case "B":
                    newPiece = new Bishop(currentPlayer.getColor());
                    break;
                case "N":
                    newPiece = new Knight(currentPlayer.getColor());
                    break;
                default:
                    System.out.println("Invalid choice, promoting to Queen by default");
                    newPiece = new Queen(currentPlayer.getColor());
            }

            board.setPieceAt(position, newPiece);
        }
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
        // Check if any piece of given color has legal moves
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(new Position(row, col));
                if (piece != null && piece.getColor() == color) {
                    Position from = new Position(row, col);

                    // Check all possible destination squares
                    for (int destRow = 0; destRow < 8; destRow++) {
                        for (int destCol = 0; destCol < 8; destCol++) {
                            Position to = new Position(destRow, destCol);

                            // Skip same square
                            if (from.equals(to)) {
                                continue;
                            }

                            // Test if move is valid and doesn't leave king in check
                            if (piece.isValidMove(from, to, board)) {
                                Board testBoard = board.clone();
                                testBoard.setPieceAt(to, piece);
                                testBoard.setPieceAt(from, null);

                                if (!testBoard.isInCheck(color)) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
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
        Scanner scanner = new Scanner(System.in);
        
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
                timePerPlayerMs = minutes * 60 * 1000;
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
        
        scanner.close();
        
        // Start game
        if (gameMode == 3) {
            System.out.println("\nAnalysis mode - load a game from move history");
            // This would load a saved game for analysis
        } else {
            game.start();
        }
        
        // Print final game information
        System.out.println("\n" + game.getGameInfo());
        
        if (game.ratingSystem != null) {
            System.out.println("\n" + game.getLeaderboard());
        }
        
        // Cleanup
        game.shutdown();
    }
}